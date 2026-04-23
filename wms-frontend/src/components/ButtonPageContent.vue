<template>
  <div class="button-page-content" :class="{ 'is-fullscreen': props.isFullscreen }">
    <!-- 查询区域 -->
    <el-card v-if="hasSearchableColumns" shadow="never" class="search-card">
      <div class="search-form-wrapper">
        <el-form :inline="true" :model="searchForm" class="search-form">
          <!-- 普通查询条件（自动换行） -->
          <template v-for="col in normalSearchColumns" :key="col.field">
            <el-form-item
              :label="getColumnLabelForForm(col)"
              :class="col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime' ? 'date-range-item' : ''"
            >
              <!-- 日期范围选择器 -->
              <el-date-picker
                v-if="col.controlTypeCode === 'ControlType_Date'"
                v-model="searchForm[col.field]"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                clearable
                value-format="YYYY-MM-DD"
                style="width: 220px"
              />
              <!-- 日期时间范围选择器 -->
              <el-date-picker
                v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
                v-model="searchForm[col.field]"
                type="datetimerange"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                clearable
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 360px"
              />
              <!-- 下拉框（仅当配置了数据源时才显示选项） -->
              <el-select
                v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="`请选择${getColumnLabelForForm(col)}`"
                clearable
                style="width: 190px"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id || item.value"
                  :label="item.text || item.label"
                  :value="item.id || item.value"
                />
              </el-select>
              <!-- 多选下拉框 -->
              <el-select
                v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="`请选择${getColumnLabelForForm(col)}`"
                clearable
                multiple
                collapse-tags
                collapse-tags-tooltip
                style="width: 190px"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id || item.value"
                  :label="item.text || item.label"
                  :value="item.id || item.value"
                />
              </el-select>
              <!-- 数字输入框 -->
              <el-input-number
                v-else-if="col.controlTypeCode === 'ControlType_Number'"
                v-model="searchForm[col.field]"
                :placeholder="`请输入${getColumnLabelForForm(col)}`"
                clearable
              />
              <!-- 文本框（兜底） -->
              <el-input
                v-else
                v-model="searchForm[col.field]"
                :placeholder="`请输入${getColumnLabelForForm(col)}`"
                clearable
              />
            </el-form-item>
          </template>
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <el-button @click="handleReset">
            刷新
          </el-button>
          <el-button type="primary" @click="handleSearch">
            查询
          </el-button>
        </div>
      </div>
    </el-card>

      <!-- 工具栏按钮 -->
    <div v-if="toolbarButtons.length > 0" class="toolbar-actions">
      <el-button
        v-for="btn in toolbarButtons"
        :key="btn.buttonCode"
        :icon="btn.icon"
        :type="getButtonType(btn.typeCode)"
        @click="handleButtonClick(btn)"
      >
        {{ getButtonLabel(btn) }}
      </el-button>
    </div>

    <!-- 简单页面布局 -->
    <template v-if="pageType === 'simple'">
      <el-table
        :data="tableData"
        :border="true"
        :stripe="true"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <!-- 复选框列 -->
        <el-table-column
          v-if="pageConfig.enableCheckbox === 1"
          type="selection"
          width="55"
        />

        <!-- 动态列（过滤隐藏列） -->
        <el-table-column
          v-for="col in visibleColumns"
          :key="col.field"
          :prop="col.field"
          :label="getColumnLabel(col)"
          :width="col.width || undefined"
          align="center"
          :show-overflow-tooltip="true"
        >
          <template #default="{ row }">
            <span>{{ formatCellValue(row, col) }}</span>
          </template>
        </el-table-column>

        <!-- 操作列 -->
        <el-table-column
          v-if="rowButtons.length > 0"
          label="操作"
          :width="rowButtons.length * 80"
          fixed="right"
        >
          <template #default="{ row }">
            <el-button
              v-for="btn in rowButtons"
              :key="btn.buttonCode"
              :icon="btn.icon"
              size="small"
              link
              @click="handleRowButtonClick(btn, row)"
            >
              {{ getButtonLabel(btn) }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div v-show="pageConfig.enablePagination === 1" class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </template>

    <!-- 主从表页面布局 -->
    <template v-if="pageType === 'master_detail' && detailTablesConfig.length > 0">
      <!-- 主表区域 -->
      <el-table
        :data="tableData"
        :border="true"
        :stripe="true"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        @row-click="handleMasterRowClick"
        highlight-current-row
      >
        <!-- 复选框列 -->
        <el-table-column
          v-if="pageConfig.enableCheckbox === 1"
          type="selection"
          width="55"
        />

        <!-- 动态列（过滤隐藏列） -->
        <el-table-column
          v-for="col in visibleColumns"
          :key="col.field"
          :prop="col.field"
          :label="getColumnLabel(col)"
          :width="col.width || undefined"
          align="center"
          :show-overflow-tooltip="true"
        >
          <template #default="{ row }">
            <span>{{ formatCellValue(row, col) }}</span>
          </template>
        </el-table-column>

        <!-- 操作列 -->
        <el-table-column
          v-if="rowButtons.length > 0"
          label="操作"
          :width="rowButtons.length * 80"
          fixed="right"
        >
          <template #default="{ row }">
            <el-button
              v-for="btn in rowButtons"
              :key="btn.buttonCode"
              :icon="btn.icon"
              size="small"
              link
              @click="handleRowButtonClick(btn, row)"
            >
              {{ getButtonLabel(btn) }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 主表分页 -->
      <el-pagination
        v-show="pageConfig.enablePagination === 1"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="sizes, prev, pager, next, total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        background
        style="margin-top: 12px; justify-content: flex-end;"
      />

      <!-- 从表Tabs -->
      <el-tabs v-if="detailTablesConfig.length > 0" v-model="activeDetailTabIndex" type="border-card" class="detail-tables-tabs" style="margin-top: 16px;">
        <el-tab-pane
          v-for="(detailTable, dtIndex) in detailTablesConfig"
          :key="dtIndex"
          :label="getDetailTableLabel(detailTable, Number(dtIndex))"
          :name="String(dtIndex)"
        >
          <template #label>
            <span style="display: flex; align-items: center; gap: 6px;">
              <el-icon><Grid /></el-icon>
              {{ getDetailTableLabel(detailTable, Number(dtIndex)) }}
              <el-tag size="small" type="info" v-if="getDetailTableData(detailTable).length > 0">
                {{ getDetailTableData(detailTable).length }}
              </el-tag>
            </span>
          </template>

          <!-- 从表按钮栏 -->
          <div class="detail-table-button-bar" v-if="getDetailTableButtonBarButtons(detailTable).length > 0">
            <el-button
              v-for="btn in getDetailTableButtonBarButtons(detailTable)"
              :key="btn.buttonCode"
              :type="getButtonType(btn.typeCode)"
              :icon="btn.icon"
              size="small"
              :disabled="!hasMasterRowSelection"
              @click="handleDetailTableButtonClick(detailTable, btn, Number(dtIndex))"
            >
              {{ getDetailTableButtonLabel(btn, Number(dtIndex)) }}
            </el-button>
          </div>

          <!-- 从表数据 -->
          <el-table
            :data="getDetailTableData(detailTable)"
            v-loading="detailTableLoadingMap[Number(dtIndex)]"
            border
            stripe
            class="detail-table"
            @selection-change="(rows: any[]) => handleDetailTableSelectionChange(Number(dtIndex), rows)"
          >
            <el-table-column type="selection" width="55" v-if="detailTable.enableCheckbox === 1" />
            <el-table-column
              v-for="col in getDetailTableDisplayColumns(detailTable)"
              :key="col.field"
              :prop="col.field"
              :label="getDetailTableColumnLabel(col, Number(dtIndex))"
              :width="col.width"
              align="center"
            >
              <template #default="{ row }">
                <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
                  <el-tag :type="row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? 'success' : 'info'">
                    {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? '是' : '否' }}
                  </el-tag>
                </span>
                <span v-else>{{ formatDetailTableCellValue(row, col, Number(dtIndex)) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" fixed="right" align="center" v-if="getDetailTableRowButtons(detailTable).length > 0">
              <template #default="{ row }">
                <el-button
                  v-for="btn in getDetailTableRowButtons(detailTable)"
                  :key="btn.buttonCode"
                  :type="getButtonType(btn.typeCode)"
                  link
                  size="small"
                  @click="handleDetailTableRowButtonClick(detailTable, btn, row, Number(dtIndex))"
                >
                  <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
                  {{ getDetailTableButtonLabel(btn, Number(dtIndex)) }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 从表分页 -->
          <el-pagination
            v-if="isDetailTablePaginationEnabled(Number(dtIndex)) && detailTablePagination[Number(dtIndex)]"
            v-model:current-page="detailTablePagination[Number(dtIndex)].current"
            v-model:page-size="detailTablePagination[Number(dtIndex)].size"
            :total="detailTablePagination[Number(dtIndex)].total || 0"
            :page-sizes="[10, 20, 50, 100]"
            layout="sizes, prev, pager, next, total"
            @size-change="(size: number) => handleDetailSizeChange(Number(dtIndex), size)"
            @current-change="(page: number) => handleDetailPageChange(Number(dtIndex), page)"
            background
            style="margin-top: 12px; justify-content: flex-end;"
          />
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- 树表关联页面布局 -->
    <el-row v-if="pageType === 'tree_table'" :gutter="16" class="tree-table-layout">
      <!-- 左侧树 -->
      <el-col :span="4">
        <el-card shadow="never" class="tree-card">
          <template #header>
            <div class="card-header">
              <span>{{ (treeConfig as any)?.tableLabel || '树形数据' }}</span>
            </div>
          </template>
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            :node-key="treeNodeKey"
            :default-expand-all="isTreeExpandAll"
            highlight-current
            @node-click="handleTreeNodeClick"
            v-loading="treeLoading"
          >
            <template #default="{ node }">
              <span class="custom-tree-node">
                <span>{{ node.label }}</span>
              </span>
            </template>
          </el-tree>
        </el-card>
      </el-col>

      <!-- 右侧列表（从表） -->
      <el-col :span="20">
        <el-card shadow="never" class="table-card">
          <!-- 右侧按钮栏 -->
          <div class="detail-table-button-bar" v-if="getDetailTableButtonBarButtons(detailTablesConfig[0]).length > 0">
            <el-button
              v-for="btn in getDetailTableButtonBarButtons(detailTablesConfig[0])"
              :key="btn.buttonCode"
              :type="getButtonType(btn.typeCode)"
              :icon="btn.icon"
              size="small"
              @click="handleDetailTableButtonClick(detailTablesConfig[0], btn, 0)"
            >
              {{ getDetailTableButtonLabel(btn, 0) }}
            </el-button>
          </div>

          <!-- 右侧数据表格 -->
          <el-table
            :data="getDetailTableData(detailTablesConfig[0])"
            v-loading="detailTableLoading[0]"
            border
            stripe
            class="detail-table"
            @selection-change="(rows: any[]) => handleDetailTableSelectionChange(0, rows)"
          >
            <el-table-column type="selection" width="55" v-if="detailTablesConfig[0]?.enableCheckbox === 1" />
            <el-table-column
              v-for="col in getDetailTableDisplayColumns(detailTablesConfig[0])"
              :key="col.field"
              :prop="col.field"
              :label="getDetailTableColumnLabel(col, 0)"
              :width="col.width"
              align="center"
            >
              <template #default="{ row }">
                <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
                  <el-tag :type="row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? 'success' : 'info'">
                    {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? '是' : '否' }}
                  </el-tag>
                </span>
                <span v-else>{{ formatDetailTableCellValue(row, col, 0) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" fixed="right" align="center" v-if="getDetailTableRowButtons(detailTablesConfig[0]).length > 0">
              <template #default="{ row }">
                <el-button
                  v-for="btn in getDetailTableRowButtons(detailTablesConfig[0])"
                  :key="btn.buttonCode"
                  :type="getButtonType(btn.typeCode)"
                  link
                  size="small"
                  @click="handleDetailTableRowButtonClick(detailTablesConfig[0], btn, row, 0)"
                >
                  <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
                  {{ getDetailTableButtonLabel(btn, 0) }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 右侧分页 -->
          <el-pagination
            v-if="isDetailTablePaginationEnabled(0) && detailTablePagination[0]"
            v-model:current-page="detailTablePagination[0].current"
            v-model:page-size="detailTablePagination[0].size"
            :total="detailTablePagination[0].total || 0"
            :page-sizes="[10, 20, 50, 100]"
            layout="sizes, prev, pager, next, total"
            @size-change="(size: number) => handleDetailSizeChange(0, size)"
            @current-change="(page: number) => handleDetailPageChange(0, page)"
            background
            style="margin-top: 12px; justify-content: flex-end;"
          />
        </el-card>
      </el-col>
    </el-row>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :title="dialogTitle"
      :close-on-click-modal="false"
      :width="isFullscreen ? '100%' : '600px'"
      :fullscreen="isFullscreen"
      destroy-on-close
      class="edit-dialog"
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        :rules="editFormRules"
        label-width="100px"
      >
        <template v-for="col in formColumns" :key="col.field">
          <el-form-item
            v-if="!shouldHideFormField(col) && shouldShowFormFieldInMode(col, dialogMode)"
            :label="getColumnLabelForForm(col)"
            :prop="col.field"
          >
            <!-- 日期选择器 -->
            <el-date-picker
              v-if="col.controlTypeCode === 'ControlType_Date'"
              v-model="editForm[col.field]"
              type="date"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 日期时间选择器 -->
            <el-date-picker
              v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
              v-model="editForm[col.field]"
              type="datetime"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_Select' && col.dataSource"
              v-model="editForm[col.field]"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            >
              <el-option
                v-for="item in getDictionaryData(col.field)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 多选下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
              v-model="editForm[col.field]"
              :placeholder="`请选择${getColumnLabelForForm(col)}`"
              clearable
              multiple
              style="width: 100%"
              :disabled="col.isReadonly || dialogMode === 'view'"
            >
              <el-option
                v-for="item in getDictionaryData(col.field)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 数字输入框 -->
            <el-input-number
              v-else-if="col.controlTypeCode === 'ControlType_Number'"
              v-model="editForm[col.field]"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
              style="width: 100%"
            />
            <!-- 布尔值 -->
            <el-switch
              v-else-if="col.controlTypeCode === 'ControlType_Boolean' "
              v-model="editForm[col.field]"
              :active-value="1"
              :inactive-value="0"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 密码框 -->
            <el-input
              v-else-if="col.controlTypeCode === 'ControlType_Password'"
              v-model="editForm[col.field]"
              type="password"
              show-password
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 文本域 -->
            <el-input
              v-else-if="col.controlTypeCode === 'ControlType_MultiLineText'"
              v-model="editForm[col.field]"
              type="textarea"
              :rows="3"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isReadonly || dialogMode === 'view'"
            />
            <!-- 默认文本框 -->
            <el-input
              v-else
              v-model="editForm[col.field]"
              :placeholder="`请输入${getColumnLabelForForm(col)}`"
              :disabled="col.isPrimaryKey || col.isReadonly || dialogMode === 'view'"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="handleCancelEditDialog">取消</el-button>
        <el-button v-if="dialogMode !== 'view'" type="primary" @click="handleSaveEdit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 从表编辑对话框 -->
    <el-dialog
      v-model="showDetailEditDialog"
      :title="detailDialogTitle"
      :close-on-click-modal="false"
      width="600px"
      destroy-on-close
      class="edit-dialog"
    >
      <el-form
        v-if="currentDetailTableIndex >= 0"
        ref="detailEditFormRef"
        :model="detailEditForm"
        :rules="detailEditFormRules"
        label-width="100px"
      >
        <template v-for="col in getDetailTableFormColumns(detailTablesConfig[currentDetailTableIndex])" :key="col.field">
          <el-form-item
            v-if="!shouldHideFormField(col) && shouldShowFormFieldInMode(col, detailDialogMode)"
            :label="getDetailTableColumnLabel(col, currentDetailTableIndex)"
            :prop="col.field"
          >
            <!-- 日期选择器 -->
            <el-date-picker
              v-if="col.controlTypeCode === 'ControlType_Date'"
              v-model="detailEditForm[col.field]"
              type="date"
              :placeholder="`请选择${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              clearable
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            />
            <!-- 日期时间选择器 -->
            <el-date-picker
              v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
              v-model="detailEditForm[col.field]"
              type="datetime"
              :placeholder="`请选择${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              clearable
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            />
            <!-- 下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_Select' && col.dataSource"
              v-model="detailEditForm[col.field]"
              :placeholder="`请选择${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              clearable
              style="width: 100%"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            >
              <el-option
                v-for="item in getDetailTableDictionaryData(col.field, currentDetailTableIndex)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 多选下拉框 -->
            <el-select
              v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
              v-model="detailEditForm[col.field]"
              :placeholder="`请选择${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              clearable
              multiple
              style="width: 100%"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            >
              <el-option
                v-for="item in getDetailTableDictionaryData(col.field, currentDetailTableIndex)"
                :key="item.id || item.value"
                :label="item.text || item.label"
                :value="item.id || item.value"
              />
            </el-select>
            <!-- 数字输入框 -->
            <el-input-number
              v-else-if="col.controlTypeCode === 'ControlType_Number'"
              v-model="detailEditForm[col.field]"
              :placeholder="`请输入${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
              style="width: 100%"
            />
            <!-- 布尔值 -->
            <el-switch
              v-else-if="col.controlTypeCode === 'ControlType_Boolean' "
              v-model="detailEditForm[col.field]"
              :active-value="1"
              :inactive-value="0"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            />
            <!-- 密码框 -->
            <el-input
              v-else-if="col.controlTypeCode === 'ControlType_Password'"
              v-model="detailEditForm[col.field]"
              type="password"
              show-password
              :placeholder="`请输入${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            />
            <!-- 文本域 -->
            <el-input
              v-else-if="col.controlTypeCode === 'ControlType_MultiLineText'"
              v-model="detailEditForm[col.field]"
              type="textarea"
              :rows="3"
              :placeholder="`请输入${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              :disabled="col.isReadonly || detailDialogMode === 'view'"
            />
            <!-- 默认文本框 -->
            <el-input
              v-else
              v-model="detailEditForm[col.field]"
              :placeholder="`请输入${getDetailTableColumnLabel(col, currentDetailTableIndex)}`"
              :disabled="col.isPrimaryKey || col.isReadonly || detailDialogMode === 'view'"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="showDetailEditDialog = false">取消</el-button>
        <el-button v-if="detailDialogMode !== 'view'" type="primary" @click="handleDetailSaveEdit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 自定义弹窗 -->
    <el-dialog
      v-if="customDialogConfig"
      v-model="showCustomDialog"
      :title="customDialogConfig.pageTitle || '自定义弹窗'"
      :width="customDialogConfig.pageWidth || '60%'"
      :fullscreen="customDialogConfig.fullscreen || false"
      :destroy-on-close="true"
      :close-on-click-modal="false"
      append-to-body
    >
      <ButtonPageContent
        v-if="showCustomDialog"
        :page-config="customDialogConfig"
        :parent-data="customDialogData"
        :is-fullscreen="customDialogConfig.fullscreen || false"
        @close="showCustomDialog = false"
      />
    </el-dialog>

    <!-- 按钮表单对话框（主表） -->
    <ButtonFormDialog
      v-model="buttonFormDialogVisible"
      :config="buttonFormDialogConfig"
      :form-data="buttonFormData"
      @submit="handleButtonFormSubmit"
    />

    <!-- 按钮表单对话框（从表） -->
    <ButtonFormDialog
      v-model="detailButtonFormDialogVisible"
      :config="detailButtonFormDialogConfig"
      :form-data="detailButtonFormData"
      @submit="handleDetailButtonFormSubmit"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'
import type { ButtonPageConfig, ButtonConfig } from '@/modules/system/api/menu'
import { useLocaleStore } from '@/store/modules/locale'
import request from '@/utils/request'
import ButtonFormDialog from './ButtonFormDialog.vue'

interface Props {
  pageConfig: ButtonPageConfig
  parentData: any
  /** 多语言配置 */
  i18nConfig?: Record<string, any>
  /** 按钮代码（用于查找对应的翻译） */
  buttonCode?: string
  /** 是否全屏 */
  isFullscreen?: boolean
  /** 菜单ID（用于API请求获取页面数据） */
  menuId?: string
}

const props = defineProps<Props>()
const emit = defineEmits(['close'])
const route = useRoute()

// 引入 locale store
const localeStore = useLocaleStore()
const { getI18nText } = localeStore

// 响应式数据
const loading = ref(false)
const tableData = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(props.pageConfig.defaultPageSize || 20)
const total = ref(0)
const selectedRows = ref<any[]>([])

// 查询表单
const searchForm = ref<Record<string, any>>({})

// 编辑对话框相关状态
const showEditDialog = ref(false)
const dialogMode = ref<'add' | 'edit' | 'view'>('add')
const dialogTitle = ref('')
const editForm = ref<Record<string, any>>({})
const editFormRef = ref()
// 当前操作的按钮（用于获取表单字段配置）
const currentButton = ref<any>(null)

// 从表编辑对话框相关状态
const showDetailEditDialog = ref(false)
const detailDialogMode = ref<'add' | 'edit' | 'view'>('add')
const detailDialogTitle = ref('')
const detailEditForm = ref<Record<string, any>>({})
const detailEditFormRef = ref()
const detailEditFormRules = ref<Record<string, any>>({})
const currentDetailTableIndex = ref(-1)
const currentDetailTableRow = ref<any>(null)
// 从表当前操作的按钮（用于获取表单字段配置）
const currentDetailButton = ref<any>(null)

// 自定义弹窗相关状态
const showCustomDialog = ref(false)
const customDialogConfig = ref<any>(null)
const customDialogData = ref<Record<string, any>>({})

// 文件上传列表缓存
const uploadFileLists = ref<Record<string, any[]>>({})

// ==================== 主从表/树表关联支持 ====================
// 当前页面类型（默认简单页面）
const currentPageType = computed(() => props.pageConfig.pageType || 'simple')

// 从表数据缓存
const detailTableDataMap = ref<Record<string, any[]>>({})
const detailTableLoadingMap = ref<Record<string, boolean>>({})
const detailTableTotalMap = ref<Record<string, number>>({})

// 当前选中的主表行
const selectedMasterRow = ref<any>(null)

// 树表关联相关
const treeData = ref<any[]>([])
const selectedTreeNode = ref<any>(null)
const treeLoading = ref(false)
const treeRef = ref()

// 从表激活Tab索引
const activeDetailTabIndex = ref('0')

// 从表分页数据
const detailTablePagination = ref<Record<string, { current: number; size: number; total: number }>>({})

// 从表加载状态
const detailTableLoading = ref<Record<string, boolean>>({})

// 从表选中行数据
const detailTableSelection = ref<Record<string, any[]>>({})

// 页面配置（用于模板中访问）
const pageConfig = computed(() => props.pageConfig)

// 页面类型
const pageType = computed(() => props.pageConfig.pageType || 'simple')

// 列配置（用于表格显示）
const columns = computed(() => {
  return props.pageConfig.columnList || []
})

// 表单字段配置（只使用按钮的 formFields）
const formColumns = computed(() => {
  // 必须有当前按钮且配置了表单字段
  if (currentButton.value?.formFields && currentButton.value.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(currentButton.value.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        return buttonFormFields
      }
    } catch (e) {
      console.error('[ButtonPageContent] 解析按钮表单字段配置失败:', e)
    }
  }
  // 未配置表单字段时返回空数组
  return []
})

// 构建编辑表单验证规则
const editFormRules = computed(() => {
  const rules: Record<string, any> = {}
  formColumns.value.forEach((col: any) => {
    if (col.validationRules && typeof col.validationRules === 'object') {
      const fieldRules: any[] = []
      const vRules = col.validationRules

      // 必填验证
      if (vRules.required) {
        fieldRules.push({
          required: true,
          message: vRules.requiredMessage || `${col.columnName || col.field}不能为空`,
          trigger: 'blur'
        })
      }

      // 字符串长度验证
      if (vRules.maxLength !== undefined) {
        fieldRules.push({
          max: vRules.maxLength,
          message: vRules.maxLengthMessage || `${col.columnName || col.field}长度不能超过${vRules.maxLength}个字符`,
          trigger: 'blur'
        })
      }

      if (vRules.minLength !== undefined) {
        fieldRules.push({
          min: vRules.minLength,
          message: vRules.minLengthMessage || `${col.columnName || col.field}长度不能少于${vRules.minLength}个字符`,
          trigger: 'blur'
        })
      }

      if (vRules.exactLength !== undefined) {
        fieldRules.push({
          len: vRules.exactLength,
          message: vRules.exactLengthMessage || `${col.columnName || col.field}长度必须为${vRules.exactLength}个字符`,
          trigger: 'blur'
        })
      }

      // 数值范围验证
      if (vRules.maxValue !== undefined || vRules.minValue !== undefined) {
        const validator = (_rule: any, value: any, callback: any) => {
          if (value === '' || value === null || value === undefined) {
            callback()
            return
          }
          const numValue = Number(value)
          if (isNaN(numValue)) {
            callback(new Error(vRules.minValueMessage || vRules.maxValueMessage || '请输入有效的数字'))
            return
          }
          if (vRules.minValue !== undefined && numValue < vRules.minValue) {
            callback(new Error(vRules.minValueMessage || `${col.columnName || col.field}不能小于${vRules.minValue}`))
            return
          }
          if (vRules.maxValue !== undefined && numValue > vRules.maxValue) {
            callback(new Error(vRules.maxValueMessage || `${col.columnName || col.field}不能大于${vRules.maxValue}`))
            return
          }
          callback()
        }
        fieldRules.push({ validator, trigger: 'blur' })
      }

      // 正则表达式验证
      if (vRules.pattern) {
        fieldRules.push({
          pattern: new RegExp(vRules.pattern),
          message: vRules.patternMessage || `${col.columnName || col.field}格式不正确`,
          trigger: 'blur'
        })
      }

      if (fieldRules.length > 0) {
        rules[col.field] = fieldRules
      }
    }
  })
  return rules
})

// 可见列（过滤隐藏列）
const visibleColumns = computed(() => {
  return columns.value.filter((col: any) => !col.isHidden)
})

// 按钮配置
const allButtons = computed(() => {
  return props.pageConfig.buttonList || []
})

const toolbarButtons = computed(() => {
  return allButtons.value.filter(btn => btn.menuPositionCode === 'MenuPosition_ButtonBar')
})

const rowButtons = computed(() => {
  return allButtons.value.filter(btn =>
    btn.menuPositionCode === 'MenuPosition_Row' ||
    btn.menuPositionCode === 'MenuPosition_ContextMenu'
  )
})

// 是否有可查询列
const hasSearchableColumns = computed(() => {
  return normalSearchColumns.value.length > 0
})

// 普通查询列（非高级查询）
const normalSearchColumns = computed(() => {
  return columns.value.filter((col: any) => col.isSearchable && !col.isAdvancedSearch)
})

// 获取列标签（支持多语言）
const getColumnLabel = (col: any) => {
  // 如果有 i18n 配置，尝试获取翻译
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const columnI18n = buttonI18n?.dialogConfig?.columns?.[col.field]
    const translatedLabel = getI18nText(columnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  // 回退到原始列名
  return col.columnName || col.field
}

// 获取按钮标签（支持多语言）
const getButtonLabel = (btn: ButtonConfig) => {
  // 如果有 i18n 配置，尝试获取翻译
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const btnI18n = buttonI18n?.dialogConfig?.buttons?.[btn.buttonCode]
    const translatedLabel = getI18nText(btnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  // 回退到原始按钮名
  return btn.buttonName || ''
}

// 判断表单字段是否应该隐藏
const shouldHideFormField = (col: any) => {
  // 只检查isHidden属性
  return col.isHidden === true
}

// 判断表单字段是否应该在当前模式下显示
const shouldShowFormFieldInMode = (col: any, mode: 'add' | 'edit' | 'view') => {
  // 直接根据isHidden判断
  return !shouldHideFormField(col)
}

// 获取列标签（用于表单，支持多语言）
const getColumnLabelForForm = (col: any) => {
  const label = getColumnLabel(col)
  // 如果标签为空，返回字段名作为备选
  if (!label || label.trim() === '') {
    return col.field || '未命名'
  }
  return label
}

// 获取字典数据
const getDictionaryData = (field: string) => {
  // 从数据源缓存中获取
  const column = columns.value.find((col: any) => col.field === field)
  if (column?.dataSource) {
    const dataSourceKey = `${field}_${column.dataSource}`
    return dataSourceCache.value[dataSourceKey] || []
  }
  return []
}

// 获取从表字典数据
const getDetailTableDictionaryData = (field: string, dtIndex: number) => {
  const detailTable = detailTablesConfig.value[dtIndex]
  if (!detailTable) return []

  const column = detailTable.columnList?.find((col: any) => col.field === field)
  if (column?.dataSource) {
    // 使用 detail_${dtIndex}_ 前缀的缓存键
    const dataSourceKey = `detail_${dtIndex}_${field}_${column.dataSource}`
    const cachedData = dataSourceCache.value[dataSourceKey]
    console.log('[ButtonPageContent] 获取从表字典数据:', { field, dtIndex, dataSourceKey, cachedData, dataSource: column.dataSource })
    if (cachedData && cachedData.length > 0) {
      console.log('[ButtonPageContent] 数据源第一条数据:', cachedData[0])
      console.log('[ButtonPageContent] 数据源所有选项的值:', cachedData.map((item: any) => item.value))
      // 检查当前表单值是否在数据源中
      const currentValue = detailEditForm.value[field]
      console.log('[ButtonPageContent] 当前表单值:', currentValue, '类型:', typeof currentValue)
      const matchedItem = cachedData.find((item: any) => String(item.value) === String(currentValue))
      console.log('[ButtonPageContent] 匹配结果:', matchedItem ? '找到匹配' : '未找到匹配')
    }
    return cachedData || []
  }
  console.log('[ButtonPageContent] 从表列无数据源或找不到列:', { field, dtIndex, column })
  return []
}

// ==================== 主从表/树表关联计算属性 ====================

// 从表配置列表
const detailTablesConfig = computed(() => {
  return props.pageConfig.detailTables || []
})

// 是否有从表配置
const hasDetailTables = computed(() => {
  return detailTablesConfig.value.length > 0
})

// 是否已选择主表行（用于控制从表按钮的启用状态）
const hasMasterRowSelection = computed(() => {
  if (currentPageType.value === 'tree_table') {
    return selectedTreeNode.value !== null
  }
  return selectedMasterRow.value !== null
})

// 当前激活的从表
// const currentDetailTable = computed(() => {
//   if (!hasDetailTables.value) return null
//   return detailTablesConfig.value[activeDetailTabIndex.value]
// })

// 树配置
const treeConfig = computed(() => {
  return props.pageConfig.treeConfig || {}
})

// 树节点属性配置
const treeProps = computed(() => ({
  children: 'children',
  label: (treeConfig.value as any)?.labelField || 'name',
  value: (treeConfig.value as any)?.valueField || 'id'
}))

// 树节点唯一标识
const treeNodeKey = computed(() => (treeConfig.value as any)?.valueField || 'id')

// 是否默认展开树
const isTreeExpandAll = computed(() => (treeConfig.value as any)?.defaultExpandAll !== false)

// 查询
const handleSearch = () => {
  currentPage.value = 1
  refreshData()
}

// 重置查询
const handleReset = () => {
  searchForm.value = {}
  currentPage.value = 1
  refreshData()
}

// 获取当前页面的 menuId
const getCurrentMenuId = (): string => {
  // 优先使用 prop 传递的 menuId
  if (props.menuId) {
    return props.menuId
  }

  // 回退到路由参数获取
  const paramsMenuId = route.params.menuId
  if (paramsMenuId) {
    return Array.isArray(paramsMenuId) ? paramsMenuId[0] : paramsMenuId
  }

  const queryMenuId = route.query.menuId
  if (queryMenuId) {
    if (Array.isArray(queryMenuId)) {
      return queryMenuId[0] || ''
    }
    return queryMenuId || ''
  }

  return ''
}

// 构建查询参数
const buildQueryParams = () => {
  const params: Record<string, any> = {}

  // 数据映射（支持多字段映射）
  if (props.pageConfig.dataMapping) {
    let mappings: any[] = []
    try {
      // 尝试解析 JSON 字符串
      mappings = typeof props.pageConfig.dataMapping === 'string'
        ? JSON.parse(props.pageConfig.dataMapping)
        : props.pageConfig.dataMapping
    } catch {
      mappings = []
    }

    if (Array.isArray(mappings) && mappings.length > 0) {
      mappings.forEach((mapping: any) => {
        if (mapping.sourceField && mapping.targetField) {
          // 尝试直接匹配（区分大小写）
          let sourceValue = props.parentData?.[mapping.sourceField]

          // 如果没找到，尝试不区分大小写匹配
          if (sourceValue === undefined && props.parentData) {
            const keyLower = mapping.sourceField.toLowerCase()
            const matchedKey = Object.keys(props.parentData).find(
              k => k.toLowerCase() === keyLower
            )
            if (matchedKey) {
              sourceValue = props.parentData[matchedKey]
            }
          }

          if (sourceValue !== undefined && sourceValue !== null) {
            params[mapping.targetField] = sourceValue
          }
        }
      })
    }
  }

  // 添加查询表单的参数（排除空值）
  Object.entries(searchForm.value).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params[key] = value
    }
  })

  return params
}

// SQL占位符替换
const replaceSqlPlaceholders = (sql: string, params: Record<string, any>) => {
  let result = sql
  Object.entries(params).forEach(([key, value]) => {
    // 替换 #{key} 格式的占位符，值需要加单引号（字符串类型）
    const regex1 = new RegExp(`#\\{${key}\\}`, 'g')
    result = result.replace(regex1, `'${String(value).replace(/'/g, "''")}'`)
    // 替换 {{key}} 和 {key} 格式的占位符，值也需要加单引号
    const regex2 = new RegExp(`\\{\\{?${key}\\}?\\}`, 'g')
    result = result.replace(regex2, `'${String(value).replace(/'/g, "''")}'`)
  })
  return result
}

// 构建带WHERE条件的SQL
const buildSqlWithWhere = (baseSql: string, params: Record<string, any>) => {
  if (!baseSql || Object.keys(params).length === 0) {
    return baseSql
  }

  const trimmedSql = baseSql.trim()

  // 检查SQL是否已包含WHERE子句
  const hasWhere = /\bWHERE\b/i.test(trimmedSql)

  if (!hasWhere) {
    // 没有WHERE，添加WHERE子句（使用 #{key} 格式的占位符）
    const conditions = Object.keys(params).map(key => `${key} = #{${key}}`)
    const whereClause = conditions.join(' AND ')
    return `${trimmedSql} WHERE ${whereClause}`
  }

  return trimmedSql
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = buildQueryParams()

    let sql = props.pageConfig.sqlText || ''

    // 如果有数据映射参数，自动添加WHERE条件
    if (sql && Object.keys(params).length > 0) {
      sql = buildSqlWithWhere(sql, params)
      // 然后替换占位符为实际值
      sql = replaceSqlPlaceholders(sql, params)
    }

    const response = await menuApi.queryDynamicData({
      menuId: getCurrentMenuId(), // 使用当前页面的menuId
      sql: sql,
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      params: params, // 使用数据映射构建的参数
      sortField: props.pageConfig.sortField,
      sortOrder: (props.pageConfig.sortOrder || 'asc').toUpperCase() as any,
      locale: localeStore.locale, // 传递当前语言
      i18nConfig: props.i18nConfig && props.buttonCode ? JSON.stringify({
        buttons: {
          [props.buttonCode]: props.i18nConfig.buttons?.[props.buttonCode]
        }
      }) : undefined // 传递弹窗按钮的 i18n 配置（转换为 JSON 字符串）
    })

    const responseData = (response as any).data || response
    tableData.value = responseData.records || []
    total.value = Number(responseData.total || 0)

    // 主从表页面：打开弹窗时默认不加载从表数据
    // 从表数据仅在用户单击主表行时加载（由 handleMasterRowClick 处理）
  } catch (error: any) {
    ElMessage.error(error.message || '加载数据失败')
  } finally {
    loading.value = false
  }
}

// ==================== 主从表/树表关联数据加载方法 ====================

// 加载从表数据
const loadDetailTableData = async (detailIndex: number) => {
  if (!hasDetailTables.value) return

  const detailTable = detailTablesConfig.value[detailIndex]
  if (!detailTable || !detailTable.sqlText) return

  detailTableLoadingMap.value[detailIndex] = true
  try {
    const params: Record<string, any> = {}

    // 构建数据映射参数
    const sourceData = currentPageType.value === 'tree_table'
      ? selectedTreeNode.value  // 树表：使用选中的树节点
      : selectedMasterRow.value // 主从表：使用选中的主表行

    if (sourceData && detailTable.dataMapping) {
      detailTable.dataMapping.forEach((mapping: any) => {
        if (mapping.sourceField && mapping.targetField) {
          const sourceValue = sourceData[mapping.sourceField]
          if (sourceValue !== undefined && sourceValue !== null) {
            params[mapping.targetField] = sourceValue
          }
        }
      })
    }

    let sql = detailTable.sqlText

    // 如果有数据映射参数，自动添加WHERE条件
    if (sql && Object.keys(params).length > 0) {
      sql = buildSqlWithWhere(sql, params)
      sql = replaceSqlPlaceholders(sql, params)
    }

    // 获取当前分页状态
    const currentPageNum = detailTablePagination.value[detailIndex]?.current || 1
    const currentPageSize = detailTablePagination.value[detailIndex]?.size || (detailTable.defaultPageSize || 20)

    const response = await menuApi.queryDynamicData({
      menuId: getCurrentMenuId(),
      sql: sql,
      pageNum: currentPageNum,
      pageSize: currentPageSize,
      params: params,
      sortField: detailTable.sortField,
      sortOrder: (detailTable.sortOrder || 'ASC').toUpperCase() as any,
      locale: localeStore.locale
    })

    const responseData = (response as any).data || response
    const rawRecords = responseData.records || []

    console.log('[loadDetailTableData] 从表索引:', detailIndex)
    console.log('[loadDetailTableData] 原始返回数据第一条:', rawRecords[0])
    console.log('[loadDetailTableData] 原始数据第一条的所有键:', rawRecords[0] ? Object.keys(rawRecords[0]) : [])
    console.log('[loadDetailTableData] 从表列配置字段:', detailTable.columnList?.map((col: any) => col.field))

    // 过滤数据，只保留从表列配置中定义的字段（避免混入主表字段）
    const detailTableFields = new Set(detailTable.columnList?.map((col: any) => col.field) || [])
    const filteredRecords = rawRecords.map((row: any) => {
      const filtered: any = {}
      Object.keys(row).forEach(key => {
        // 只保留从表列配置中定义的字段
        if (detailTableFields.has(key)) {
          filtered[key] = row[key]
        }
      })
      return filtered
    })

    console.log('[loadDetailTableData] 过滤后数据第一条:', filteredRecords[0])
    console.log('[loadDetailTableData] 过滤后数据第一条的所有键:', filteredRecords[0] ? Object.keys(filteredRecords[0]) : [])
    console.log('[loadDetailTableData] 过滤后 SEQUENCENUMBER 值:', filteredRecords[0]?.SEQUENCENUMBER)
    console.log('[loadDetailTableData] 过滤后 RULEID 值:', filteredRecords[0]?.RULEID)

    detailTableDataMap.value[detailIndex] = filteredRecords
    detailTableTotalMap.value[detailIndex] = Number(responseData.total || 0)

    // 更新从表分页数据
    detailTablePagination.value[detailIndex] = {
      current: currentPageNum,
      size: currentPageSize,
      total: Number(responseData.total || 0)
    }
  } catch (error: any) {
    ElMessage.error(error.message || '加载数据失败')
  } finally {
    detailTableLoadingMap.value[detailIndex] = false
  }
}

// 加载树表数据（左侧树）
const loadTreeData = async () => {
  if (currentPageType.value !== 'tree_table') return
  if (!props.pageConfig.sqlText) return

  treeLoading.value = true
  try {
    // 树表查询不分页，获取全部数据
    const response = await menuApi.queryDynamicData({
      menuId: getCurrentMenuId(),
      sql: props.pageConfig.sqlText,
      locale: localeStore.locale
    })

    const responseData = (response as any).data || response
    const records = responseData.records || responseData || []

    // 构建树形结构
    treeData.value = buildTreeStructure(records)
  } catch (error: any) {
    console.error('[ButtonPageContent] 加载树数据失败:', error)
    ElMessage.error(error.message || '加载树数据失败')
  } finally {
    treeLoading.value = false
  }
}

// 构建树形结构
const buildTreeStructure = (flatData: any[]) => {
  if (!flatData || flatData.length === 0) return []

  const parentField = (treeConfig.value as any)?.parentField || 'parent_id'
  const valueField = (treeConfig.value as any)?.valueField || 'id'

  // 分组模式：按指定字段分组
  if ((treeConfig.value as any)?.groupField) {
    const groupField = (treeConfig.value as any).groupField
    const groupLabelsMap = tryParseJson((treeConfig.value as any)?.groupLabels || '{}')

    const groups: Record<string, any[]> = {}
    flatData.forEach(item => {
      const groupKey = String(item[groupField] || 'default')
      if (!groups[groupKey]) {
        groups[groupKey] = []
      }
      groups[groupKey].push(item)
    })

    // 构建树形结构：分组节点 + 数据节点
    const treeNodes: any[] = []
    Object.keys(groups).forEach(groupKey => {
      const groupLabel = groupLabelsMap[groupKey] || groupKey
      const children = groups[groupKey].map(item => ({
        ...item,
        [valueField]: item[valueField],
        isLeaf: true
      }))

      treeNodes.push({
        [valueField]: `group_${groupKey}`,
        [(treeConfig.value as any)?.labelField || 'name']: groupLabel,
        children: children,
        isGroup: true
      })
    })

    return treeNodes
  }

  // 父子关系模式：使用 parentField 构建树
  const idMap = new Map()
  const rootNodes: any[] = []

  // 第一遍：创建所有节点的映射
  flatData.forEach(item => {
    const nodeId = item[valueField]
    idMap.set(nodeId, {
      ...item,
      children: []
    })
  })

  // 第二遍：构建父子关系
  flatData.forEach(item => {
    const nodeId = item[valueField]
    const parentNodeId = item[parentField]
    const node = idMap.get(nodeId)

    if (parentNodeId && idMap.has(parentNodeId)) {
      const parent = idMap.get(parentNodeId)
      parent.children.push(node)
    } else {
      rootNodes.push(node)
    }
  })

  return rootNodes
}

// 尝试解析JSON
const tryParseJson = (jsonStr: any) => {
  if (typeof jsonStr === 'object') return jsonStr
  try {
    return JSON.parse(jsonStr)
  } catch {
    return {}
  }
}

// 处理树节点点击
const handleTreeNodeClick = (node: any) => {
  selectedTreeNode.value = node
  // 加载从表数据（右侧列表）
  if (hasDetailTables.value) {
    loadDetailTableData(0)
  }
}

// 处理主表行点击（主从表页面）
const handleMasterRowClick = (row: any) => {
  selectedMasterRow.value = row
  // 加载所有从表数据
  if (hasDetailTables.value) {
    detailTablesConfig.value.forEach((_, index) => {
      loadDetailTableData(index)
    })
  }
}

// 数据源缓存（避免重复查询）
const dataSourceCache = ref<Record<string, any[]>>({})
const dataSourceLoading = ref<Record<string, boolean>>({})

// 预加载所有列的数据源（包括主表和从表）
const preloadDataSources = async () => {
  const promises: Promise<void>[] = []

  // 加载主表列的数据源
  const mainColumns = props.pageConfig.columnList || []
  mainColumns.forEach((col: any) => {
    if (col.dataSource) {
      promises.push(loadDataSourceForColumn(col, null))
    }
  })

  // 加载从表列的数据源
  const detailTables = props.pageConfig.detailTables || []
  detailTables.forEach((detailTable: any, dtIndex: number) => {
    const detailColumns = detailTable.columnList || []
    detailColumns.forEach((col: any) => {
      if (col.dataSource) {
        promises.push(loadDataSourceForColumn(col, dtIndex))
      }
    })
  })

  await Promise.allSettled(promises)
}

// 为单个列加载数据源
const loadDataSourceForColumn = async (col: any, detailIndex: number | null) => {
  // 从表使用 detail_${dtIndex}_ 前缀避免缓存键冲突
  const prefix = detailIndex !== null ? `detail_${detailIndex}_` : ''
  const dataSourceKey = `${prefix}${col.field}_${col.dataSource}`

  // 如果已经在加载中，跳过
  if (dataSourceLoading.value[dataSourceKey]) return

  // 如果已经加载过，跳过
  if (dataSourceCache.value[dataSourceKey]) return

  dataSourceLoading.value[dataSourceKey] = true

  try {
    const data = await loadDataSource(col.dataSource)
    if (data) {
      dataSourceCache.value[dataSourceKey] = data
    }
  } catch (error) {
    console.error(`[ButtonPageContent] 加载列 ${col.field} 的数据源失败:`, error)
  } finally {
    dataSourceLoading.value[dataSourceKey] = false
  }
}

// 加载数据源
const loadDataSource = async (dataSourceConfig: string): Promise<any[] | null> => {
  if (!dataSourceConfig) return null

  try {
    // SQL 数据源
    if (dataSourceConfig.startsWith('SQL:')) {
      const sql = dataSourceConfig.substring(4).trim()
      const response = await menuApi.queryDataSource(sql)
      const data = (response as any).data || response || []
      console.log('[ButtonPageContent] SQL数据源响应:', { sql, response, data, firstItem: Array.isArray(data) && data[0] })
      return data
    }

    // 字典数据源
    if (dataSourceConfig.startsWith('DIC:')) {
      // const dictCode = dataSourceConfig.substring(4).trim()
      // TODO: 从字典服务加载
      return null
    }

    // JSON 数组数据源
    if (dataSourceConfig.startsWith('[') || dataSourceConfig.startsWith('{')) {
      return JSON.parse(dataSourceConfig)
    }

    return null
  } catch (error) {
    console.error('[ButtonPageContent] 解析数据源配置失败:', error)
    return null
  }
}

// 格式化单元格值
const formatCellValue = (row: any, col: any) => {
  const value = row[col.field]
  if (value === null || value === undefined) return ''

  // 处理布尔类型
  if (col.controlTypeCode === 'ControlType_Boolean' ) {
    return value === 1 || value === '1' || value === true ? '是' : '否'
  }

  // 处理下拉框等数据源
  if (col.dataSource) {
    const dataSourceKey = `${col.field}_${col.dataSource}`
    const dataSource = dataSourceCache.value[dataSourceKey]

    if (dataSource && Array.isArray(dataSource)) {
      const found = dataSource.find((item: any) =>
        String(item.value) === String(value) ||
        String(item.id) === String(value) ||
        String(item.code) === String(value)
      )
      return found ? (found.label || found.text || found.name || found.description) : value
    }
  }

  return value
}

// 格式化从表单元格值（支持数据源转换）
const formatDetailTableCellValue = (row: any, col: any, dtIndex: number) => {
  const value = row[col.field]
  if (value === null || value === undefined) return ''

  // 处理布尔类型
  if (col.controlTypeCode === 'ControlType_Boolean' ) {
    return value === 1 || value === '1' || value === true ? '是' : '否'
  }

  // 处理下拉框等数据源
  if (col.dataSource) {
    const dataSourceKey = `detail_${dtIndex}_${col.field}_${col.dataSource}`
    const dataSource = dataSourceCache.value[dataSourceKey]

    if (dataSource && Array.isArray(dataSource)) {
      const found = dataSource.find((item: any) =>
        String(item.value) === String(value) ||
        String(item.id) === String(value) ||
        String(item.code) === String(value)
      )
      return found ? (found.label || found.text || found.name || found.description) : value
    }
  }

  return value
}

// 获取按钮类型
const getButtonType = (typeCode: string) => {
  const typeMap: Record<string, any> = {
    'ButtonType_AddButton': 'primary',
    'ButtonType_EditButton': 'primary',
    'ButtonType_DeleteButton': 'danger',
    'ButtonType_ExportButton': 'success'
  }
  return typeMap[typeCode] || 'default'
}

// ==================== 从表相关方法 ====================

// 获取从表标签
const getDetailTableLabel = (detailTable: any, dtIndex: number) => {
  return detailTable.tableLabel || `从表${dtIndex + 1}`
}

// 获取从表数据
const getDetailTableData = (detailTable: any) => {
  const index = detailTablesConfig.value.indexOf(detailTable)
  return detailTableDataMap.value[index] ?? []
}

// 获取从表显示列
const getDetailTableDisplayColumns = (detailTable: any) => {
  return (detailTable.columnList || []).filter((col: any) => !col.isHidden)
}

// 获取从表表单字段配置（只使用按钮的 formFields）
const getDetailTableFormColumns = (_detailTable: any) => {
  // 必须有当前从表按钮且配置了表单字段
  if (currentDetailButton.value?.formFields && currentDetailButton.value.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(currentDetailButton.value.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        return buttonFormFields
      }
    } catch (e) {
      console.error('[ButtonPageContent] 解析从表按钮表单字段配置失败:', e)
    }
  }
  // 未配置表单字段时返回空数组
  return []
}

// 获取从表列标签
const getDetailTableColumnLabel = (col: any, dtIndex: number) => {
  // 支持多语言
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const detailTableKey = `detail_${dtIndex}`
    const columnI18n = buttonI18n?.dialogConfig?.detailTables?.[detailTableKey]?.columns?.[col.field]
    const translatedLabel = getI18nText(columnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  return col.columnName || col.field
}

// 获取从表按钮标签
const getDetailTableButtonLabel = (btn: any, dtIndex: number) => {
  // 支持多语言
  if (props.i18nConfig && props.buttonCode) {
    const buttonI18n = props.i18nConfig.buttons?.[props.buttonCode]
    const detailTableKey = `detail_${dtIndex}`
    const btnI18n = buttonI18n?.dialogConfig?.detailTables?.[detailTableKey]?.buttons?.[btn.buttonCode]
    const translatedLabel = getI18nText(btnI18n?.label)
    if (translatedLabel) return translatedLabel
  }
  return btn.buttonName || ''
}

// 获取从表按钮栏按钮
const getDetailTableButtonBarButtons = (detailTable: any) => {
  return (detailTable.buttonList || []).filter((btn: any) => btn.menuPositionCode === 'MenuPosition_ButtonBar')
}

// 获取从表行按钮
const getDetailTableRowButtons = (detailTable: any) => {
  return (detailTable.buttonList || []).filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_Row' ||
    btn.menuPositionCode === 'MenuPosition_ContextMenu'
  )
}

// 判断从表是否启用分页
const isDetailTablePaginationEnabled = (dtIndex: number) => {
  const detailTable = detailTablesConfig.value[dtIndex]
  return detailTable?.enablePagination === 1
}

// 处理从表选择变化
const handleDetailTableSelectionChange = (dtIndex: number, rows: any[]) => {
  detailTableSelection.value[dtIndex] = rows
}

// 处理从表大小变化
const handleDetailSizeChange = (dtIndex: number, size: number) => {
  if (!detailTablePagination.value[dtIndex]) {
    detailTablePagination.value[dtIndex] = { current: 1, size: 10, total: 0 }
  }
  detailTablePagination.value[dtIndex].size = size
  loadDetailTableData(dtIndex)
}

// 处理从表页码变化
const handleDetailPageChange = (dtIndex: number, page: number) => {
  if (!detailTablePagination.value[dtIndex]) {
    detailTablePagination.value[dtIndex] = { current: 1, size: 10, total: 0 }
  }
  detailTablePagination.value[dtIndex].current = page
  loadDetailTableData(dtIndex)
}

// 处理从表按钮栏按钮点击
const handleDetailTableButtonClick = (detailTable: any, btn: any, dtIndex: number) => {
  console.log('[ButtonPageContent] ========== 从表按钮点击 ==========')
  console.log('[ButtonPageContent] 从表配置:', detailTable)
  console.log('[ButtonPageContent] 按钮配置:', JSON.stringify(btn, null, 2))
  console.log('[ButtonPageContent] 按钮类型:', btn.typeCode)
  console.log('[ButtonPageContent] 按钮 pageConfig:', btn.pageConfig)
  console.log('[ButtonPageContent] 从表索引:', dtIndex)
  console.log('[ButtonPageContent] 当前主表选中行:', selectedMasterRow.value)

  // 检查是否已选择主表行
  const hasMasterRowSelection = currentPageType.value === 'tree_table'
    ? (selectedTreeNode.value !== null)
    : (selectedMasterRow.value !== null)

  if (!hasMasterRowSelection) {
    ElMessage.warning('请先选择主表的一行数据')
    return
  }

  // 处理新增按钮
  if (btn.typeCode === 'ButtonType_AddButton') {
    openDetailEditDialog(detailTable, dtIndex, 'add', undefined, btn)
    return
  }

  // 处理导出按钮
  if (btn.typeCode === 'ButtonType_ExportButton') {
    handleDetailTableExport(detailTable, dtIndex)
    return
  }

  // 处理批量编辑按钮
  if (btn.typeCode === 'ButtonType_BatchEditButton') {
    const selectedRows = detailTableSelection.value[dtIndex] || []
    if (selectedRows.length === 0) {
      ElMessage.warning('请先选择要批量操作的数据')
      return
    }
    ElMessage.info(`批量操作功能待实现，已选择 ${selectedRows.length} 条数据`)
    return
  }

  // 处理自定义操作按钮
  if (btn.typeCode === 'ButtonType_OperationButton') {
    handleDetailTableOperationButtonClick(detailTable, btn, dtIndex)
    return
  }

  // 处理自定义弹窗按钮
  if (btn.typeCode === 'ButtonType_CustomDialog' && btn.pageConfig) {
    console.log('[ButtonPageContent] 这是自定义弹窗按钮，准备打开弹窗')
    // 获取当前主表行数据用于数据映射
    const parentRow = selectedMasterRow.value || (selectedRows.value.length > 0 ? selectedRows.value[0] : null)
    console.log('[ButtonPageContent] 用于映射的父行数据:', parentRow)
    openCustomDialog(btn.pageConfig, parentRow)
    return
  }

  console.log('[ButtonPageContent] 不是自定义弹窗按钮，显示提示消息')
  ElMessage.info(`从表按钮操作：${btn.buttonName || btn.buttonCode}`)
}

// 处理从表自定义操作按钮点击
const handleDetailTableOperationButtonClick = async (_detailTable: any, btn: any, dtIndex: number) => {
  const menuId = getCurrentMenuId()

  // 验证配置
  if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
    ElMessage.error('未配置操作API或SQL或存储过程')
    return
  }

  // 获取配置（默认值：showForm=false, selectionMode='multiple'）
  const showForm = btn.showForm ?? false
  const selectionMode = btn.selectionMode ?? 'multiple'

  // 获取从表选中的数据
  const selectedRows = detailTableSelection.value[dtIndex] || []

  // 检查选择要求（只有当 selectionMode 不是 'none' 时才需要选择数据）
  if (selectionMode !== 'none') {
    if (selectedRows.length === 0) {
      ElMessage.warning('请先选择数据')
      return
    }
    if (selectionMode === 'single' && selectedRows.length > 1) {
      ElMessage.warning('此操作只能选择一条数据')
      return
    }
  }

  // 根据是否显示表单执行不同流程
  if (showForm) {
    // 显示表单模式
    await openDetailButtonFormDialog(btn, selectedRows, dtIndex, menuId)
  } else {
    // 直接执行模式
    await executeDetailDirectOperation(btn, selectedRows, dtIndex, menuId)
  }
}

// 直接执行从表操作
const executeDetailDirectOperation = async (btn: any, selectedData: any[], dtIndex: number, menuId: string) => {
  try {
    // 如果有选中数据，传递选中数据；否则传递空对象
    const dataToPass = selectedData.length > 0 ? selectedData : {}

    const result = await executeButtonAction(btn, dataToPass, menuId)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    // 刷新从表数据
    loadDetailTableData(dtIndex)
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

// 打开从表按钮表单对话框
const openDetailButtonFormDialog = async (
  btn: any,
  selectedData: any[],
  dtIndex: number,
  menuId: string
) => {
  // 检查是否配置了表单字段
  if (!btn.formFields || btn.formFields.trim() === '') {
    ElMessage.error('按钮未配置表单字段，请先配置')
    return
  }

  detailButtonFormDialogConfig.value = {
    button: btn,
    menuId,
    selectedData,
    dtIndex,
    title: btn.formDialogTitle || `操作 - ${getButtonLabel(btn)}`,
    submitText: btn.formSubmitText || '确定'
  }

  // 解析表单字段
  let formFields: any[] = []
  try {
    formFields = JSON.parse(btn.formFields)
    if (!Array.isArray(formFields) || formFields.length === 0) {
      ElMessage.error('按钮表单字段配置为空，请先配置')
      return
    }
  } catch (e) {
    console.error('解析按钮表单字段失败:', e)
    ElMessage.error('按钮表单字段配置格式错误')
    return
  }

  // 初始化表单数据
  detailButtonFormData.value = {}
  formFields.forEach((field: any) => {
    if (field.controlTypeCode === 'ControlType_Boolean' ) {
      detailButtonFormData.value[field.field] = 0
    } else if (field.controlTypeCode === 'ControlType_MultiSelect') {
      detailButtonFormData.value[field.field] = []
    } else {
      detailButtonFormData.value[field.field] = ''
    }
  })

  detailButtonFormSelectedRows.value = selectedData
  detailButtonFormDialogVisible.value = true
}

// 处理从表按钮表单提交
const handleDetailButtonFormSubmit = async (formData: Record<string, any>) => {
  const config = detailButtonFormDialogConfig.value
  const { button, menuId, selectedData, dtIndex } = config

  console.log('[handleDetailButtonFormSubmit] ========== 从表按钮表单提交 ==========')
  console.log('[handleDetailButtonFormSubmit] button:', button)
  console.log('[handleDetailButtonFormSubmit] formData:', formData)
  console.log('[handleDetailButtonFormSubmit] selectedData:', selectedData)
  console.log('[handleDetailButtonFormSubmit] dtIndex:', dtIndex)

  try {
    // 构建执行参数：合并选中数据和表单数据
    const executeParams = buildExecuteParams(button, selectedData, formData)
    console.log('[handleDetailButtonFormSubmit] executeParams:', executeParams)

    // 获取从表配置中的 dataMapping，用于字段映射
    const detailTable = detailTablesConfig.value[dtIndex]
    console.log('[handleDetailButtonFormSubmit] detailTable:', detailTable)
    console.log('[handleDetailButtonFormSubmit] detailTable.dataMapping:', detailTable?.dataMapping)

    const detailParams = {
      detailTableIndex: dtIndex,
      dataMapping: detailTable?.dataMapping || []
    }
    console.log('[handleDetailButtonFormSubmit] detailParams:', detailParams)

    // 执行操作
    const result = await executeButtonAction(button, executeParams, menuId, detailParams)

    // 显示结果
    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    detailButtonFormDialogVisible.value = false
    // 刷新从表数据
    loadDetailTableData(dtIndex)
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

// 处理从表行按钮点击
const handleDetailTableRowButtonClick = (detailTable: any, btn: any, row: any, dtIndex: number) => {
  console.log('[ButtonPageContent] 从表行按钮点击:', { detailTable, btn, row, dtIndex })

  // 处理自定义弹窗按钮
  if (btn.typeCode === 'ButtonType_CustomDialog' && btn.pageConfig) {
    // 传递从表行数据用于数据映射
    openCustomDialog(btn.pageConfig, row)
    return
  }

  // 处理查看按钮
  if (btn.typeCode === 'ButtonType_ViewButton') {
    openDetailEditDialog(detailTable, dtIndex, 'view', row, btn)
    return
  }

  // 处理编辑按钮
  if (btn.typeCode === 'ButtonType_EditButton') {
    openDetailEditDialog(detailTable, dtIndex, 'edit', row, btn)
    return
  }

  // 处理删除按钮
  if (btn.typeCode === 'ButtonType_DeleteButton') {
    handleDetailTableDelete(detailTable, dtIndex, row)
    return
  }

  // 处理软删除按钮
  if (btn.typeCode === 'ButtonType_SoftDeleteButton') {
    handleDetailTableSoftDelete(detailTable, dtIndex, row)
    return
  }

  ElMessage.info(`从表行按钮操作：${btn.buttonName || btn.buttonCode}`)
}

/**
 * 打开从表编辑对话框
 * @param detailTable 从表配置
 * @param dtIndex 从表索引
 * @param mode 对话框模式
 * @param row 行数据（编辑/查看模式）
 * @param btn 按钮（用于获取表单字段配置）
 */
const openDetailEditDialog = (detailTable: any, dtIndex: number, mode: 'add' | 'edit' | 'view', row?: any, btn?: any) => {
  console.log('[ButtonPageContent] 打开从表编辑对话框:', { detailTable, dtIndex, mode, row })
  console.log('[ButtonPageContent] 从表列配置:', detailTable.columnList)
  console.log('[ButtonPageContent] 当前数据源缓存:', dataSourceCache.value)
  console.log('[ButtonPageContent] 行数据中 RULEID 字段值:', row?.RULEID)

  // 新增和编辑模式需要检查按钮是否配置了表单字段
  if ((mode === 'add' || mode === 'edit') && btn) {
    if (!btn.formFields || btn.formFields.trim() === '') {
      const modeText = mode === 'add' ? '新增' : '编辑'
      ElMessage.error(`${modeText}按钮未配置表单字段，请先配置`)
      return
    }
  }

  currentDetailTableIndex.value = dtIndex
  detailDialogMode.value = mode
  currentDetailTableRow.value = row || null
  // 设置当前操作的从表按钮
  currentDetailButton.value = btn || null

  // 设置对话框标题
  const tableLabel = getDetailTableLabel(detailTable, dtIndex)
  if (mode === 'add') {
    detailDialogTitle.value = `新增${tableLabel}`
    // 初始化表单数据：先初始化所有字段的默认值
    detailEditForm.value = {}
    const addFormColumns = getDetailTableFormColumns(detailTable)
    addFormColumns.forEach((col: any) => {
      if (col.controlTypeCode === 'ControlType_Boolean') {
        detailEditForm.value[col.field] = 0
      } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
        detailEditForm.value[col.field] = []
      } else {
        detailEditForm.value[col.field] = ''
      }
    })
    // 然后用 dataMapping 配置的父数据覆盖映射字段
    const parentData = selectedMasterRow.value || (selectedRows.value.length > 0 ? selectedRows.value[0] : null)
    if (parentData && detailTable.dataMapping && Array.isArray(detailTable.dataMapping)) {
      detailTable.dataMapping.forEach((mapping: any) => {
        if (mapping.sourceField && mapping.targetField && parentData[mapping.sourceField] !== undefined) {
          detailEditForm.value[mapping.targetField] = parentData[mapping.sourceField]
        }
      })
    }
  } else if (mode === 'edit') {
    detailDialogTitle.value = `编辑${tableLabel}`
    // 使用从表专用的数据转换函数
    detailEditForm.value = convertDetailRowDataForEdit(row || {}, dtIndex)
  } else {
    detailDialogTitle.value = `查看${tableLabel}`
    // 使用从表专用的数据转换函数
    detailEditForm.value = convertDetailRowDataForEdit(row || {}, dtIndex)
  }

  // 生成验证规则
  generateDetailFormRules(detailTable, dtIndex)

  showDetailEditDialog.value = true
}

/**
 * 生成从表表单验证规则
 */
const generateDetailFormRules = (detailTable: any, _dtIndex: number) => {
  const rules: Record<string, any> = {}

  const formColumns = getDetailTableFormColumns(detailTable)
  formColumns.forEach((col: any) => {
    if (!col.field) return

    const fieldRules: any[] = []
    const validationRules = col.validationRules || {}

    // 必填验证
    if (validationRules.required) {
      fieldRules.push({
        required: true,
        message: validationRules.requiredMessage || `${col.columnName || col.field}不能为空`,
        trigger: 'blur'
      })
    }

    // 字符串长度验证
    if (validationRules.maxLength !== undefined) {
      fieldRules.push({
        max: validationRules.maxLength,
        message: validationRules.maxLengthMessage || `${col.columnName || col.field}长度不能超过${validationRules.maxLength}个字符`,
        trigger: 'blur'
      })
    }

    if (validationRules.minLength !== undefined) {
      fieldRules.push({
        min: validationRules.minLength,
        message: validationRules.minLengthMessage || `${col.columnName || col.field}长度不能少于${validationRules.minLength}个字符`,
        trigger: 'blur'
      })
    }

    if (validationRules.exactLength !== undefined) {
      fieldRules.push({
        len: validationRules.exactLength,
        message: validationRules.exactLengthMessage || `${col.columnName || col.field}长度必须为${validationRules.exactLength}个字符`,
        trigger: 'blur'
      })
    }

    // 数值范围验证
    if (validationRules.maxValue !== undefined || validationRules.minValue !== undefined) {
      const validator = (_rule: any, value: any, callback: any) => {
        if (value === '' || value === null || value === undefined) {
          callback()
          return
        }
        const numValue = Number(value)
        if (isNaN(numValue)) {
          callback(new Error(validationRules.minValueMessage || validationRules.maxValueMessage || '请输入有效的数字'))
          return
        }
        if (validationRules.minValue !== undefined && numValue < validationRules.minValue) {
          callback(new Error(validationRules.minValueMessage || `${col.columnName || col.field}不能小于${validationRules.minValue}`))
          return
        }
        if (validationRules.maxValue !== undefined && numValue > validationRules.maxValue) {
          callback(new Error(validationRules.maxValueMessage || `${col.columnName || col.field}不能大于${validationRules.maxValue}`))
          return
        }
        callback()
      }
      fieldRules.push({ validator, trigger: 'blur' })
    }

    // 正则表达式验证
    if (validationRules.pattern) {
      fieldRules.push({
        pattern: new RegExp(validationRules.pattern),
        message: validationRules.patternMessage || `${col.columnName || col.field}格式不正确`,
        trigger: 'blur'
      })
    }

    if (fieldRules.length > 0) {
      rules[col.field] = fieldRules
    }
  })

  detailEditFormRules.value = rules
}

/**
 * 处理从表删除
 */
const handleDetailTableDelete = async (detailTable: any, dtIndex: number, row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除这条${detailTable.tableLabel || '数据'}吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 执行删除操作
    await executeDetailTableOperation(detailTable, dtIndex, 'delete', row)
    ElMessage.success('删除成功')

    // 刷新从表数据
    await loadDetailTableData(dtIndex)
  } catch (error) {
    if (error !== 'cancel') {
      console.error('[ButtonPageContent] 从表删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

/**
 * 处理从表软删除
 */
const handleDetailTableSoftDelete = async (detailTable: any, dtIndex: number, row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要软删除这条${detailTable.tableLabel || '数据'}吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 执行软删除操作
    await executeDetailTableOperation(detailTable, dtIndex, 'softDelete', row)
    ElMessage.success('软删除成功')

    // 刷新从表数据
    await loadDetailTableData(dtIndex)
  } catch (error) {
    if (error !== 'cancel') {
      console.error('[ButtonPageContent] 从表软删除失败:', error)
      ElMessage.error('软删除失败')
    }
  }
}

/**
 * 处理从表导出
 */
const handleDetailTableExport = (detailTable: any, _dtIndex: number) => {
  ElMessage.info(`${detailTable.tableLabel || '从表'}导出功能待实现`)
}

/**
 * 执行从表操作
 */
const executeDetailTableOperation = async (detailTable: any, dtIndex: number, operation: string, rowData?: any) => {
  // 查找对应的按钮配置
  const button = detailTable.buttonList?.find((btn: any) => {
    if (operation === 'delete') return btn.typeCode === 'ButtonType_DeleteButton'
    if (operation === 'softDelete') return btn.typeCode === 'ButtonType_SoftDeleteButton'
    return false
  })

  if (!button) {
    throw new Error(`未找到${operation}操作的按钮配置`)
  }

  // 构建请求参数
  const params = buildDetailTableQueryParams(detailTable, dtIndex, button, rowData)

  // 执行操作
  const response = await request.post(button.apiUrl || '/sys/menu/execute', params)
  return response
}

/**
 * 构建从表查询参数
 */
const buildDetailTableQueryParams = (_detailTable: any, dtIndex: number, button: any, rowData?: any) => {
  const params: Record<string, any> = {
    menuId: getCurrentMenuId(),
    detailTableIndex: dtIndex,
    buttonCode: button.buttonCode
  }

  // 添加主表行数据作为父数据
  if (selectedMasterRow.value) {
    params.parentData = selectedMasterRow.value
  } else if (selectedRows.value.length > 0) {
    params.parentData = selectedRows.value[0]
  }

  // 添加当前行数据（编辑/删除操作）
  if (rowData) {
    params.rowData = rowData
  }

  return params
}

/**
 * 打开自定义弹窗
 * @param pageConfig 弹窗页面配置
 * @param rowData 父页面行数据（用于数据映射）
 */
const openCustomDialog = (pageConfig: any, rowData: any = null) => {
  console.log('[ButtonPageContent] ========== 打开自定义弹窗 ==========')
  console.log('[ButtonPageContent] 原始 pageConfig:', JSON.stringify(pageConfig, null, 2))
  console.log('[ButtonPageContent] pageConfig.pageType:', pageConfig.pageType)
  console.log('[ButtonPageContent] pageConfig.detailTables:', pageConfig.detailTables)
  console.log('[ButtonPageContent] pageConfig.columnList 长度:', pageConfig.columnList?.length)
  console.log('[ButtonPageContent] pageConfig.buttonList 长度:', pageConfig.buttonList?.length)
  console.log('[ButtonPageContent] 父页面行数据 rowData:', rowData)

  // 应用数据映射
  if (pageConfig.dataMapping && rowData) {
    const mappedData: Record<string, any> = {}
    let mappings: any[] = []
    try {
      // 尝试解析 JSON 字符串
      mappings = typeof pageConfig.dataMapping === 'string'
        ? JSON.parse(pageConfig.dataMapping)
        : pageConfig.dataMapping
      console.log('[ButtonPageContent] 解析后的 dataMapping:', mappings)
    } catch (e) {
      console.error('[ButtonPageContent] dataMapping 解析失败:', e)
      mappings = []
    }

    mappings.forEach((mapping: any) => {
      const { sourceField, targetField } = mapping
      console.log('[ButtonPageContent] 处理映射:', { sourceField, targetField })
      // 从父页面数据中获取源字段值（支持不区分大小写匹配）
      let sourceValue = rowData?.[sourceField]

      // 如果没找到，尝试不区分大小写匹配
      if (sourceValue === undefined && rowData) {
        const keyLower = sourceField.toLowerCase()
        const matchedKey = Object.keys(rowData).find(
          k => k.toLowerCase() === keyLower
        )
        if (matchedKey) {
          sourceValue = rowData[matchedKey]
        }
      }

      console.log('[ButtonPageContent] 映射结果:', { sourceField, sourceValue, targetField })
      if (sourceValue !== undefined && sourceValue !== null) {
        mappedData[targetField] = sourceValue
      }
    })
    customDialogData.value = mappedData
    console.log('[ButtonPageContent] 最终映射数据:', mappedData)
  } else {
    console.log('[ButtonPageContent] 没有数据映射或没有行数据')
    customDialogData.value = {}
  }

  // 设置弹窗配置
  // 确保 pageConfig 有 pageType，如果没有则默认为 simple
  const finalPageConfig = {
    ...pageConfig,
    pageType: pageConfig.pageType || 'simple'
  }

  console.log('[ButtonPageContent] 最终 pageConfig.pageType:', finalPageConfig.pageType)
  console.log('[ButtonPageContent] 最终 pageConfig.detailTables:', finalPageConfig.detailTables)

  customDialogConfig.value = finalPageConfig
  showCustomDialog.value = true
  console.log('[ButtonPageContent] 弹窗配置已设置，showCustomDialog = true')
  console.log('[ButtonPageContent] ========== 自定义弹窗配置结束 ==========')
}

// ==================== 按钮操作辅助函数 ====================

/**
 * 判断按钮是否配置了API
 */
const hasButtonApi = (btn: any): boolean => {
  return !!(btn.apiUrl && btn.apiUrl.trim())
}

/**
 * 判断按钮是否配置了SQL
 */
const hasButtonSql = (btn: any): boolean => {
  return !!(btn.sqlText && btn.sqlText.trim() || (btn.url && btn.url.trim() && !btn.url.includes('字段1')))
}

/**
 * 判断按钮是否配置了存储过程
 */
const hasButtonStoredProcedure = (btn: any): boolean => {
  return !!(btn.procedureName && btn.procedureName.trim())
}

/**
 * 判断按钮是否支持批量操作（使用 IN 子句）
 * 统一使用 IN 子句，不管是单选还是多选，简化逻辑
 * @param btn 按钮配置
 * @returns 是否支持批量操作
 */
const supportsBatchOperation = (btn: any): boolean => {
  // 只有SQL配置的删除/软删除按钮支持批量
  // 使用 IN 子句统一处理，单条和多条性能一样
  if (!hasButtonSql(btn)) return false
  if (btn.buttonConfigType === 'api') return false
  if (btn.buttonConfigType === 'procedure') return false

  // 删除和软删除按钮支持批量
  return btn.typeCode === 'ButtonType_DeleteButton' ||
         btn.typeCode === 'ButtonType_SoftDeleteButton'
}

/**
 * 获取主键字段名
 * @returns 主键字段名
 */
const getPrimaryKeyFieldName = (): string => {
  if (!props.pageConfig?.columnList) return 'id'

  const primaryKeyColumn = props.pageConfig.columnList.find((col: any) => col.isPrimaryKey === true)
  return primaryKeyColumn?.field || 'id'
}

/**
 * 执行批量操作（使用 IN 子句）
 * @param btn 按钮配置
 * @param rows 选中的行数据
 * @param menuId 菜单ID
 */
const executeBatchOperation = async (btn: any, rows: any[], menuId: string) => {
  const primaryKeyField = getPrimaryKeyFieldName()

  // 提取所有主键值
  const ids = rows
    .map(row => row[primaryKeyField])
    .filter(id => id != null)

  if (ids.length === 0) {
    throw new Error('未找到有效的主键值')
  }

  // 构建批量操作参数
  const batchData = {
    [primaryKeyField]: ids,
    _batch: true // 标记为批量操作
  }

  return await executeButtonAction(btn, batchData, menuId)
}

/**
 * 确保主键字段为字符串类型（避免JavaScript大整数精度丢失）
 */
const ensurePrimaryKeyAsString = (row: any) => {
  if (!props.pageConfig?.columnList) return row

  const result = { ...row }
  props.pageConfig.columnList.forEach((col: any) => {
    if (col.isPrimaryKey === true && row[col.field] != null) {
      result[col.field] = String(row[col.field])
    }
  })
  return result
}

/**
 * 转换行数据为编辑表单数据格式（处理布尔值转换和类型匹配）
 */
const convertRowDataForEdit = (row: any) => {
  const converted: any = {}

  // 使用表单字段配置（优先使用按钮的 formFields）
  const formCols = formColumns.value
  if (!formCols || formCols.length === 0) return row

  formCols.forEach((col: any) => {
    const value = row[col.field]

    // 主键字段：确保作为字符串处理
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }

    // 密码框类型：在编辑模式下清空密码值
    if (col.controlTypeCode === 'ControlType_Password') {
      converted[col.field] = ''
      return
    }

    // 布尔值类型：将 true/false 转换为 1/0
    if (col.controlTypeCode === 'ControlType_Boolean' ) {
      if (value === true || value === 'true') {
        converted[col.field] = 1
      } else if (value === false || value === 'false') {
        converted[col.field] = 0
      } else {
        converted[col.field] = value
      }
    }
    // 下拉框类型：将值转换为字符串，如果是对象则提取 value 字段
    else if ((col.controlTypeCode === 'ControlType_Select' ) && col.dataSource) {
      if (value != null) {
        // 如果值是对象（来自数据源的选中项），提取 value 字段
        if (typeof value === 'object' && value !== null && !Array.isArray(value) && 'value' in value) {
          converted[col.field] = String(value.value)
        } else {
          converted[col.field] = String(value)
        }
      } else {
        converted[col.field] = value
      }
    }
    // 多选下拉框类型：将值转换为数组
    else if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        converted[col.field] = value.split(',').map((v: string) => v.trim()).filter((v: string) => v !== '')
      } else if (Array.isArray(value)) {
        // 如果已经是数组，确保每个元素都是字符串
        converted[col.field] = value.map((v: any) => {
          if (typeof v === 'object' && v !== null && 'value' in v) {
            return String(v.value)
          }
          return String(v)
        })
      } else {
        converted[col.field] = []
      }
    }
    else {
      converted[col.field] = value
    }
  })

  // 复制其他字段
  Object.keys(row).forEach(key => {
    if (!(key in converted)) {
      converted[key] = row[key]
    }
  })

  return converted
}

/**
 * 转换从表行数据为编辑表单数据格式（处理布尔值转换和类型匹配）
 */
const convertDetailRowDataForEdit = (row: any, dtIndex: number) => {
  console.log('[convertDetailRowDataForEdit] 输入的 row 数据:', row)
  console.log('[convertDetailRowDataForEdit] row 的所有键:', Object.keys(row))

  const converted: any = {}
  const detailTable = detailTablesConfig.value[dtIndex]
  if (!detailTable) return row

  // 使用表单字段配置（优先使用按钮的 formFields）
  const formCols = getDetailTableFormColumns(detailTable)
  if (!formCols || formCols.length === 0) return row

  console.log('[convertDetailRowDataForEdit] 从表表单字段:', formCols.map((col: any) => col.field))

  formCols.forEach((col: any) => {
    const value = row[col.field]

    // 主键字段：确保作为字符串处理
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }

    // 密码框类型：在编辑模式下清空密码值
    if (col.controlTypeCode === 'ControlType_Password') {
      converted[col.field] = ''
      return
    }

    // 布尔值类型：将 true/false 转换为 1/0
    if (col.controlTypeCode === 'ControlType_Boolean' ) {
      if (value === true || value === 'true') {
        converted[col.field] = 1
      } else if (value === false || value === 'false') {
        converted[col.field] = 0
      } else {
        converted[col.field] = value
      }
    }
    // 下拉框类型：将值转换为字符串，如果是对象则提取 value 字段
    else if ((col.controlTypeCode === 'ControlType_Select' ) && col.dataSource) {
      if (value != null) {
        // 如果值是对象（来自数据源的选中项），提取 value 字段
        if (typeof value === 'object' && value !== null && !Array.isArray(value) && 'value' in value) {
          converted[col.field] = String(value.value)
          console.log('[convertDetailRowDataForEdit] 下拉框对象值转换:', { field: col.field, originalValue: value, convertedValue: converted[col.field] })
        } else {
          converted[col.field] = String(value)
          console.log('[convertDetailRowDataForEdit] 下拉框字符串值:', { field: col.field, originalValue: value, convertedValue: converted[col.field], valueType: typeof value })
        }
      } else {
        converted[col.field] = value
      }
    }
    // 多选下拉框类型：将值转换为数组
    else if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        converted[col.field] = value.split(',').map((v: string) => v.trim()).filter((v: string) => v !== '')
      } else if (Array.isArray(value)) {
        // 如果已经是数组，确保每个元素都是字符串
        converted[col.field] = value.map((v: any) => {
          if (typeof v === 'object' && v !== null && 'value' in v) {
            return String(v.value)
          }
          return String(v)
        })
      } else {
        converted[col.field] = []
      }
    }
    else {
      converted[col.field] = value
    }
  })

  // 只返回从表列配置中定义的字段，不复制其他字段（避免混入主表字段）
  return converted
}

/**
 * 替换API参数中的模板变量
 * 支持格式: #{field} 单行字段值, #{fields} 多行字段值数组
 */
const replaceApiTemplateParams = (templateParams: string, data: any): any => {
  if (!templateParams || !templateParams.trim()) {
    return {}
  }

  try {
    let templateStr = templateParams
    const isArray = Array.isArray(data) && data.length > 0
    const rowData = isArray ? data[0] : data

    if (rowData && typeof rowData === 'object') {
      // 先处理多选占位符 #{fields}
      templateStr = templateStr.replace(/\#\{(\w+)s\}/g, (match, field) => {
        let values: any[]
        if (isArray) {
          values = data.map((item: any) => item[field]).filter((v: any) => v !== undefined && v !== null)
        } else {
          const value = rowData[field]
          values = (value !== undefined && value !== null) ? [value] : []
        }
        if (values.length > 0) {
          return JSON.stringify(values)
        }
        return match
      })

      // 再处理单选占位符 #{field}
      templateStr = templateStr.replace(/\#\{(\w+)\}/g, (match, field) => {
        const value = rowData[field]
        if (value !== undefined && value !== null) {
          return String(value)
        }
        return match
      })
    }

    return JSON.parse(templateStr)
  } catch (error) {
    console.error('[ButtonPageContent] replaceApiTemplateParams error:', error)
    return {}
  }
}

/**
 * 执行按钮API调用
 */
const executeButtonApi = async (btn: any, data: any | any[] | null) => {
  if (!btn.apiUrl) {
    throw new Error('未配置API地址')
  }

  let requestParams: any = {}

  if (btn.apiParams && btn.apiParams.trim()) {
    requestParams = replaceApiTemplateParams(btn.apiParams, data)
  } else if (data) {
    if (Array.isArray(data)) {
      requestParams = { items: data }
    } else {
      requestParams = data
    }
  }

  const method = (btn.apiMethod || 'POST').toUpperCase()
  let response: any

  switch (method) {
    case 'GET':
      response = await request.get(btn.apiUrl, { params: requestParams })
      break
    case 'POST':
      response = await request.post(btn.apiUrl, requestParams)
      break
    case 'PUT':
      response = await request.put(btn.apiUrl, requestParams)
      break
    case 'DELETE':
      if (Object.keys(requestParams).length > 0) {
        response = await request.delete(btn.apiUrl, { data: requestParams })
      } else {
        response = await request.delete(btn.apiUrl)
      }
      break
    default:
      throw new Error(`不支持的请求方式: ${method}`)
  }

  return response
}

/**
 * 构建按钮SQL参数（合并表单数据 + 字段映射 + 固定常量）
 * 用于按钮SQL执行时，将父页面字段值或固定常量传递到SQL占位符中
 * @param formData 表单数据
 * @param detailParams 从表参数（可选），包含 dataMapping 配置
 */
const buildButtonSqlParams = (formData: any, detailParams?: any) => {
  console.log('[buildButtonSqlParams] ========== 开始构建SQL参数 ==========')
  console.log('[buildButtonSqlParams] formData:', formData)
  console.log('[buildButtonSqlParams] detailParams:', detailParams)

  let params: Record<string, any> = {}

  // 如果 formData 包含 formData 字段（来自按钮表单），则展开它
  if (formData && formData.formData && typeof formData.formData === 'object') {
    // 表单模式：将 formData 字段展开到 params 中
    params = { ...formData.formData }
    // 同时保留其他字段（如 selectedIds, selectedData）
    if (formData.selectedIds) params.selectedIds = formData.selectedIds
    if (formData.selectedData) params.selectedData = formData.selectedData
  } else {
    // 非表单模式：直接使用 formData
    params = { ...formData }
  }

  console.log('[buildButtonSqlParams] 展开后的 params:', params)

  // 获取父数据：优先使用 props.parentData，否则使用树节点或主表行数据
  let parentData = props.parentData
  if (!parentData) {
    // 如果没有 props.parentData，尝试从树节点或主表行获取
    if (currentPageType.value === 'tree_table') {
      parentData = selectedTreeNode.value
      console.log('[buildButtonSqlParams] 使用树节点作为父数据:', parentData)
    } else {
      parentData = selectedMasterRow.value
      console.log('[buildButtonSqlParams] 使用主表行作为父数据:', parentData)
    }
  } else {
    console.log('[buildButtonSqlParams] 使用 props.parentData:', parentData)
  }

  // 处理字段映射配置
  let mappings: any[] = []

  // 优先使用从表的 dataMapping 配置
  if (detailParams?.dataMapping && Array.isArray(detailParams.dataMapping)) {
    // 从表的 dataMapping 配置格式：{ sourceField, targetField }
    console.log('[buildButtonSqlParams] 使用从表 dataMapping 配置:', detailParams.dataMapping)
    mappings = detailParams.dataMapping.map((m: any) => ({
      valueType: 'field',
      sourceField: m.sourceField,
      targetParam: m.targetField
    }))
  } else if ((props.pageConfig as any)?.buttonFieldMapping) {
    // 页面级的按钮字段映射配置
    try {
      mappings = typeof (props.pageConfig as any).buttonFieldMapping === 'string'
        ? JSON.parse((props.pageConfig as any).buttonFieldMapping)
        : (props.pageConfig as any).buttonFieldMapping
      console.log('[buildButtonSqlParams] 使用页面级 buttonFieldMapping 配置:', mappings)
    } catch {
      mappings = []
    }
  } else {
    console.log('[buildButtonSqlParams] 没有找到字段映射配置')
  }

  console.log('[buildButtonSqlParams] 最终使用的 mappings:', mappings)

  // 应用字段映射
  mappings.forEach((mapping: any) => {
    if (mapping.valueType === 'constant' && mapping.constantValue) {
      // 固定常量值
      params[mapping.targetParam] = mapping.constantValue
    } else if (mapping.valueType === 'field' && mapping.sourceField) {
      // 从父页面获取字段值（映射字段始终使用父数据的值，会覆盖表单中的值）
      let sourceValue = parentData?.[mapping.sourceField]
      // 不区分大小写匹配
      if (sourceValue === undefined && parentData) {
        const keyLower = mapping.sourceField.toLowerCase()
        const matchedKey = Object.keys(parentData).find(
          k => k.toLowerCase() === keyLower
        )
        if (matchedKey) {
          sourceValue = parentData[matchedKey]
        }
      }
      if (sourceValue !== undefined && sourceValue !== null) {
        console.log(`[buildButtonSqlParams] 映射字段: ${mapping.sourceField} -> ${mapping.targetParam} = ${sourceValue}`)
        params[mapping.targetParam] = sourceValue
      } else {
        console.log(`[buildButtonSqlParams] 映射字段失败: ${mapping.sourceField} -> ${mapping.targetParam}, 源值不存在`)
      }
    }
  })

  console.log('[buildButtonSqlParams] 最终 params:', params)
  console.log('[buildButtonSqlParams] ========== 构建SQL参数结束 ==========')

  // 传递弹窗页面的列配置，用于后端识别密码字段和主键字段
  if (props.pageConfig?.columnList && props.pageConfig.columnList.length > 0) {
    params._pageColumnConfig = JSON.stringify(props.pageConfig.columnList)
  }

  return params
}

/**
 * 构建存储过程调用SQL语句
 * @param btn 按钮配置
 * @param data 数据
 * @returns CALL SQL语句
 */
const buildProcedureCallSql = (btn: any, data: any | any[] | null): string => {
  if (!btn.procedureName) {
    throw new Error('未配置存储过程名称')
  }

  // 处理存储过程参数
  let procedureParams: any[] = []
  if (btn.procedureParams) {
    try {
      procedureParams = typeof btn.procedureParams === 'string'
        ? JSON.parse(btn.procedureParams)
        : btn.procedureParams
    } catch (error) {
      console.error('[ButtonPageContent] 解析存储过程参数失败:', error)
      procedureParams = []
    }
  }

  // 构建参数值列表
  const paramValues: any[] = []
  for (const param of procedureParams) {
    if (param.valueType === 'field' && param.sourceField) {
      let value: any
      if (Array.isArray(data) && data.length > 0) {
        // 批量操作：使用第一个选中行的字段值
        value = data[0][param.sourceField]
      } else if (data && typeof data === 'object') {
        value = data[param.sourceField]
      }
      // 字符串类型需要加引号
      if (typeof value === 'string') {
        paramValues.push(`'${value.replace(/'/g, "''")}'`)
      } else if (value === null || value === undefined) {
        paramValues.push('NULL')
      } else {
        paramValues.push(value)
      }
    } else if (param.valueType === 'constant') {
      const constValue = param.constantValue
      if (typeof constValue === 'string') {
        paramValues.push(`'${constValue.replace(/'/g, "''")}'`)
      } else if (constValue === null || constValue === undefined) {
        paramValues.push('NULL')
      } else {
        paramValues.push(constValue)
      }
    }
  }

  return `CALL ${btn.procedureName}(${paramValues.join(', ')})`
}

/**
 * 执行按钮操作 (优先API,其次SQL/存储过程)
 * @param btn 按钮配置
 * @param data 表单数据
 * @param menuId 菜单ID
 * @param action 操作类型 或 从表参数对象 {menuId, detailTableIndex, buttonCode}
 */
const executeButtonAction = async (btn: any, data: any | any[] | null, menuId?: string, action?: string | any) => {
  if (hasButtonApi(btn)) {
    return await executeButtonApi(btn, data)
  } else if (hasButtonSql(btn) || hasButtonStoredProcedure(btn)) {
    // 如果是存储过程配置类型（buttonConfigType='procedure'），使用空的SQL，让后端处理
    let sql = btn.sqlText || btn.url
    // 只有在没有配置 buttonConfigType='procedure' 且有 procedureName 时才构建 CALL 语句
    if (!btn.buttonConfigType || btn.buttonConfigType !== 'procedure') {
      if (hasButtonStoredProcedure(btn)) {
        sql = buildProcedureCallSql(btn, data)
      }
    } else {
      // buttonConfigType='procedure' 时，SQL留空，由后端根据 procedureName 和 procedureParams 处理
      sql = ''
    }

    // 如果 action 是对象（从表参数），先提取出来，使用默认 'custom' 来推导 sqlAction
    let detailParams: any = null
    let actionType = action

    if (action && typeof action === 'object') {
      detailParams = action
      actionType = 'custom'
    }

    let sqlAction = actionType || 'custom'
    if (sqlAction === 'custom') {
      if (btn.typeCode === 'ButtonType_AddButton') {
        sqlAction = 'add'
      } else if (btn.typeCode === 'ButtonType_EditButton') {
        sqlAction = 'edit'
      } else if (btn.typeCode === 'ButtonType_DeleteButton') {
        sqlAction = 'delete'
      }
    }

    // 构建包含字段映射的完整参数（传递从表参数以便使用 dataMapping）
    const finalParams = buildButtonSqlParams(data || {}, detailParams)

    console.log('[ButtonPageContent executeButtonAction] sqlAction:', sqlAction)
    console.log('[ButtonPageContent executeButtonAction] 原始 SQL:', sql)
    console.log('[ButtonPageContent executeButtonAction] data:', data)
    console.log('[ButtonPageContent executeButtonAction] data 类型:', Array.isArray(data) ? 'array' : typeof data)

    // 替换 SQL 中的 ${ids} 占位符
    let processedSql = sql
    if (sql && sql.includes('${ids}')) {
      let ids: any[] = []

      if (data && typeof data === 'object' && data._batch && data.ids) {
        // ButtonPageContent 格式的批量操作: { id: ['id1', 'id2'], _batch: true }
        console.log('[ButtonPageContent executeButtonAction] 检测到批量操作格式 (ButtonPageContent)')
        ids = Array.isArray(data.ids) ? data.ids : [data.ids]
      } else if (Array.isArray(data)) {
        // 批量操作：data 是数组，提取所有行的主键
        console.log('[ButtonPageContent executeButtonAction] 批量操作：从数组中提取主键')
        const primaryKeyField = Object.keys(data[0]).find(key => {
          // 尝试找到主键字段（通常以 'ID' 或 'id' 结尾）
          return key.toUpperCase().endsWith('ID') || key === 'id'
        })
        if (primaryKeyField) {
          ids = data.map(row => row[primaryKeyField])
          console.log(`[ButtonPageContent executeButtonAction] 找到主键字段: ${primaryKeyField}, 提取 ${ids.length} 个ID`)
        } else {
          console.warn('[ButtonPageContent executeButtonAction] 警告: 无法找到主键字段')
        }
      } else if (data && typeof data === 'object') {
        // 单行操作：尝试从 data 中获取 id 或 ids 字段
        if (data.ids) {
          ids = Array.isArray(data.ids) ? data.ids : [data.ids]
        } else if (data.id) {
          ids = [data.id]
        } else if (finalParams.ids) {
          ids = Array.isArray(finalParams.ids) ? finalParams.ids : [finalParams.ids]
        }
      }

      // 将 ids 数组转换为 SQL IN 子句格式
      if (ids.length > 0) {
        const idsString = ids.map(id => `'${id}'`).join(',')
        processedSql = sql.replace('${ids}', idsString)
        console.log('[ButtonPageContent executeButtonAction] 替换 ${ids} 为:', idsString)
      } else {
        console.warn('[ButtonPageContent executeButtonAction] 警告: SQL 中包含 ${ids} 占位符，但没有找到 ids 数据')
      }
    }

    console.log('[ButtonPageContent executeButtonAction] 处理后的 SQL:', processedSql)

    // 构建请求参数
    const requestParams: Record<string, any> = {
      menuId: menuId || getCurrentMenuId(),
      pageNum: 1,
      pageSize: 1,
      params: {
        ...finalParams,
        _action: sqlAction,
        _sql: processedSql
      }
    }

    // 如果是存储过程配置类型，添加存储过程相关参数
    if (btn.buttonConfigType === 'procedure') {
      requestParams.params._buttonConfigType = 'procedure'
      requestParams.params._procedureName = btn.procedureName
      requestParams.params._procedureParams = btn.procedureParams || '[]'
      requestParams.params._procedureReturnType = btn.procedureReturnType || 'resultSet'

      // 如果有表单数据（formData字段），将表单数据直接作为存储过程参数
      if (data && typeof data === 'object' && data.formData) {
        // 将表单数据合并到 params 中，后端会将其作为存储过程参数使用
        Object.assign(requestParams.params, data.formData)
      }
    }

    // 如果有从表参数，合并到 params 中
    if (detailParams) {
      Object.assign(requestParams.params, detailParams)
    }

    return await menuApi.queryDynamicData(requestParams as any)
  } else {
    throw new Error('按钮未配置SQL或API或存储过程')
  }
}

/**
 * 重置上传文件列表
 */
const resetUploadFileLists = () => {
  uploadFileLists.value = {}
}

/**
 * 从URL提取文件名
 */
// const getFileNameFromUrl = (url: string) => {
//   if (!url) return ''
//   const parts = url.split('/')
//   return parts[parts.length - 1]
// }

// 选择变化
const handleSelectionChange = (selection: any[]) => {
  selectedRows.value = selection

  // 主从表页面：当主表选中行变化时，加载从表数据
  if (currentPageType.value === 'master_detail' && selection.length > 0) {
    handleMasterRowClick(selection[0])
  }
}

// 排序变化
// const handleSortChange = (sortData: { column: any; prop: string; order: string | null }) => {
//   // 更新排序参数并重新加载数据
//   if (sortData.prop) {
//     props.pageConfig.sortField = sortData.prop
//     props.pageConfig.sortOrder = sortData.order === 'descending' ? 'desc' : 'asc'
//     refreshData()
//   }
// }

// 分页变化
const handleSizeChange = (size: number) => {
  pageSize.value = size
  refreshData()
}

const handleCurrentChange = (page: number) => {
  currentPage.value = page
  refreshData()
}

// ==================== 自定义操作按钮相关 ====================

// 按钮表单对话框相关状态（主表）
const buttonFormDialogVisible = ref(false)
const buttonFormDialogConfig = ref<any>(null)
const buttonFormData = ref<Record<string, any>>({})
const buttonFormSelectedRows = ref<any[]>([])

// 按钮表单对话框相关状态（从表）
const detailButtonFormDialogVisible = ref(false)
const detailButtonFormDialogConfig = ref<any>(null)
const detailButtonFormData = ref<Record<string, any>>({})
const detailButtonFormSelectedRows = ref<any[]>([])

/**
 * 处理自定义操作按钮点击
 */
const handleOperationButtonClick = async (btn: ButtonConfig) => {
  const menuId = getCurrentMenuId()

  // 验证配置
  if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
    ElMessage.error('未配置操作API或SQL或存储过程')
    return
  }

  // 获取配置（默认值：showForm=false, selectionMode='multiple'）
  const showForm = btn.showForm ?? false
  const selectionMode = btn.selectionMode ?? 'multiple'

  // 检查选择要求（只有当 selectionMode 不是 'none' 时才需要选择数据）
  if (selectionMode !== 'none') {
    if (selectedRows.value.length === 0) {
      ElMessage.warning('请先选择数据')
      return
    }
    if (selectionMode === 'single' && selectedRows.value.length > 1) {
      ElMessage.warning('此操作只能选择一条数据')
      return
    }
  }

  // 根据是否显示表单执行不同流程
  if (showForm) {
    // 显示表单模式
    await openButtonFormDialog(btn, selectedRows.value, menuId)
  } else {
    // 直接执行模式
    await executeDirectOperation(btn, selectedRows.value, menuId)
  }
}

/**
 * 直接执行操作
 */
const executeDirectOperation = async (btn: ButtonConfig, selectedData: any[], menuId: string) => {
  try {
    // 如果有选中数据，传递选中数据；否则传递空对象
    const dataToPass = selectedData.length > 0 ? selectedData : {}

    const result = await executeButtonAction(btn, dataToPass, menuId)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    refreshData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

/**
 * 打开按钮表单对话框
 */
const openButtonFormDialog = async (
  btn: ButtonConfig,
  selectedData: any[],
  menuId: string
) => {
  buttonFormDialogConfig.value = {
    button: btn,
    menuId,
    selectedData,
    title: btn.formDialogTitle || `操作 - ${getButtonLabel(btn)}`,
    submitText: btn.formSubmitText || '确定'
  }

  // 解析表单字段
  const formFields = btn.formFields ? JSON.parse(btn.formFields) : []

  // 初始化表单数据
  buttonFormData.value = {}
  formFields.forEach((field: any) => {
    if (field.controlTypeCode === 'ControlType_Boolean' ) {
      buttonFormData.value[field.field] = 0
    } else if (field.controlTypeCode === 'ControlType_MultiSelect') {
      buttonFormData.value[field.field] = []
    } else {
      buttonFormData.value[field.field] = ''
    }
  })

  buttonFormSelectedRows.value = selectedData
  buttonFormDialogVisible.value = true
}

/**
 * 处理按钮表单提交
 */
const handleButtonFormSubmit = async (formData: Record<string, any>) => {
  const config = buttonFormDialogConfig.value
  const { button, menuId, selectedData } = config

  try {
    // 构建执行参数：合并选中数据和表单数据
    const executeParams = buildExecuteParams(button, selectedData, formData)

    // 执行操作
    const result = await executeButtonAction(button, executeParams, menuId)

    // 显示结果
    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    buttonFormDialogVisible.value = false
    refreshData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

/**
 * 构建执行参数（合并选中数据和表单数据）
 */
const buildExecuteParams = (
  _btn: ButtonConfig,
  selectedData: any[],
  formData: Record<string, any>
): any => {
  // 如果有选中数据，将选中数据和表单数据合并
  if (selectedData && selectedData.length > 0) {
    const pkField = getPrimaryKeyFieldName()
    return {
      // 选中数据的 ID 列表
      selectedIds: selectedData.map(row => row[pkField]),
      // 完整的选中数据
      selectedData: selectedData,
      // 表单数据
      formData: formData
    }
  }

  // 如果没有选中数据，只传递表单数据
  return formData
}

// ==================== 工具栏按钮点击
const handleButtonClick = async (btn: ButtonConfig) => {
  // 设置当前操作的按钮
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      dialogMode.value = 'add'
      dialogTitle.value = `新增 - ${getButtonLabel(btn)}`
      // 清空表单
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('新增按钮未配置表单字段，请先配置')
        return
      }
      // 初始化所有字段的默认值（使用按钮的表单字段配置，包括隐藏字段）
      const addFormColumns = formColumns.value
      if (addFormColumns.length === 0) {
        ElMessage.error('新增按钮表单字段配置为空，请先配置')
        return
      }
      addFormColumns.forEach((col: any) => {
        // 初始化所有字段（包括隐藏字段）
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm.value[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm.value[col.field] = []
        } else {
          editForm.value[col.field] = ''
        }
      })
      showEditDialog.value = true
      break

    case 'ButtonType_EditButton':
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择一行数据')
        return
      }
      if (selectedRows.value.length > 1) {
        ElMessage.warning('编辑操作只能选择一行数据')
        return
      }
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('编辑按钮未配置表单字段，请先配置')
        return
      }
      dialogMode.value = 'edit'
      dialogTitle.value = `编辑 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      // 先初始化所有字段的默认值
      const editFormColumns = formColumns.value
      if (editFormColumns.length === 0) {
        ElMessage.error('编辑按钮表单字段配置为空，请先配置')
        return
      }
      editFormColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm.value[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm.value[col.field] = []
        } else {
          editForm.value[col.field] = ''
        }
      })
      // 再用实际数据覆盖
      Object.assign(editForm.value, convertRowDataForEdit(selectedRows.value[0]))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${selectedRows.value.length} 条数据吗？`, '操作确认', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })

        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        // 混合方案：根据配置类型选择执行方式
        if (supportsBatchOperation(btn)) {
          // SQL配置：使用批量操作（IN子句）
          await executeBatchOperation(btn, selectedRows.value, menuId)
        } else if (hasButtonApi(btn)) {
          // API配置：传递整个数组，由后端API自行处理
          await executeButtonAction(btn, selectedRows.value, menuId)
        } else {
          // 其他情况：保持原有循环调用
          for (const row of selectedRows.value) {
            await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)
          }
        }

        ElMessage.success('删除成功')
        refreshData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || '操作失败')
        }
      }
      break

    case 'ButtonType_SoftDeleteButton':
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要软删除选中的 ${selectedRows.value.length} 条数据吗？`, '操作确认', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })

        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置软删除API或SQL或存储过程')
          return
        }

        // 混合方案：根据配置类型选择执行方式
        if (supportsBatchOperation(btn)) {
          // SQL配置：使用批量操作（IN子句）
          await executeBatchOperation(btn, selectedRows.value, menuId)
        } else if (hasButtonApi(btn)) {
          // API配置：传递整个数组，由后端API自行处理
          await executeButtonAction(btn, selectedRows.value, menuId)
        } else {
          // 其他情况：保持原有循环调用
          for (const row of selectedRows.value) {
            await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)
          }
        }

        ElMessage.success('软删除成功')
        refreshData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || '操作失败')
        }
      }
      break

    case 'ButtonType_OperationButton':
      await handleOperationButtonClick(btn)
      break

    case 'ButtonType_CustomDialog':
      // 打开自定义弹窗
      if (btn.pageConfig) {
        openCustomDialog(btn.pageConfig, selectedRows.value.length > 0 ? selectedRows.value[0] : null)
      } else {
        ElMessage.error('未配置弹窗页面')
      }
      break

    default:
      ElMessage.info(`点击按钮: ${btn.buttonName}`)
      break
  }
}

// 行按钮点击
const handleRowButtonClick = async (btn: ButtonConfig, row: any) => {
  // 设置当前操作的按钮
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('编辑按钮未配置表单字段，请先配置')
        return
      }
      dialogMode.value = 'edit'
      dialogTitle.value = `编辑 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      // 先初始化所有字段的默认值
      const rowEditFormColumns = formColumns.value
      if (rowEditFormColumns.length === 0) {
        ElMessage.error('编辑按钮表单字段配置为空，请先配置')
        return
      }
      rowEditFormColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm.value[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm.value[col.field] = []
        } else {
          editForm.value[col.field] = ''
        }
      })
      // 再用实际数据覆盖
      Object.assign(editForm.value, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_ViewButton':
      dialogMode.value = 'view'
      dialogTitle.value = `查看 - ${getButtonLabel(btn)}`
      Object.keys(editForm.value).forEach(key => delete editForm.value[key])
      resetUploadFileLists()
      Object.assign(editForm.value, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      // 行操作中的删除按钮：使用选中行进行批量删除
      const rowsToDelete = selectedRows.value.length > 0 ? selectedRows.value : [row]

      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${rowsToDelete.length} 条数据吗？`, '操作确认', {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getCurrentMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[ButtonPageContent handleRowButtonClick Delete] 准备批量删除，选中行数:', rowsToDelete.length)

        // 批量删除：一次性传递所有要删除的行数据
        await executeButtonAction(btn, rowsToDelete, menuId)

        ElMessage.success(`成功删除 ${rowsToDelete.length} 条数据`)
        refreshData()
      } catch (error: any) {
        ElMessage.error(error.message || '删除失败')
      }
      break

    case 'ButtonType_OperationButton':
      try {
        const menuId = getCurrentMenuId()
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置操作API或SQL或存储过程')
          return
        }

        const result = await executeButtonAction(btn, ensurePrimaryKeyAsString(row), menuId)

        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }

        refreshData()
      } catch (error: any) {
        ElMessage.error(error.message || '操作失败')
      }
      break

    case 'ButtonType_CustomDialog':
      // 打开自定义弹窗
      if (btn.pageConfig) {
        openCustomDialog(btn.pageConfig, row)
      } else {
        ElMessage.error('未配置弹窗页面')
      }
      break

    default:
      ElMessage.info(`点击按钮: ${btn.buttonName}`)
      break
  }
}

// 初始化
onMounted(async () => {
  // 预加载数据源（包括主表和从表）
  await preloadDataSources()

  // 根据页面类型执行不同的初始化逻辑
  const pageType = currentPageType.value

  if (pageType === 'tree_table') {
    // 树表关联页面：加载树数据
    await loadTreeData()
    // 如果有从表配置，加载第一个从表的数据（但不带过滤，显示全部）
    if (hasDetailTables.value) {
      // 树表默认不选中任何节点，不加载从表数据
    }
  } else if (pageType === 'master_detail') {
    // 主从表页面：加载主表数据
    await loadData()
  } else {
    // 简单页面：加载数据
    await loadData()
  }
})

// 刷新数据（根据页面类型执行不同的刷新逻辑）
const refreshData = async () => {
  const pageType = currentPageType.value

  if (pageType === 'tree_table') {
    // 树表关联页面：刷新树数据
    await loadTreeData()
    // 如果有选中的树节点，刷新从表数据
    if (selectedTreeNode.value && hasDetailTables.value) {
      await loadDetailTableData(0)
    }
  } else if (pageType === 'master_detail') {
    // 主从表页面：刷新主表数据
    await loadData()
    // 如果有选中的主表行，刷新从表数据
    if (selectedMasterRow.value && hasDetailTables.value) {
      detailTablesConfig.value.forEach((_, index) => {
        loadDetailTableData(index)
      })
    }
  } else {
    // 简单页面：刷新数据
    await loadData()
  }
}

// 取消编辑对话框
const handleCancelEditDialog = () => {
  showEditDialog.value = false
  Object.keys(editForm.value).forEach(key => delete editForm.value[key])
  resetUploadFileLists()
}

// 保存编辑
const handleSaveEdit = async () => {
  if (!editFormRef.value) return

  try {
    await editFormRef.value.validate()

    const menuId = getCurrentMenuId()

    let currentBtn: any = null
    if (dialogMode.value === 'add') {
      currentBtn = toolbarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
    } else if (dialogMode.value === 'edit') {
      currentBtn = rowButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
    }

    if (!currentBtn) {
      ElMessage.error('未找到对应的按钮配置')
      return
    }

    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error('未配置保存API或SQL')
      return
    }

    // 转换 MultiSelect 数值为逗号分隔的字符串
    const submitData = { ...editForm.value }
    formColumns.value.forEach((col: any) => {
      if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
        if (Array.isArray(submitData[col.field])) {
          submitData[col.field] = submitData[col.field].join(',')
        }
      }
    })

    await executeButtonAction(currentBtn, submitData, menuId)

    ElMessage.success('保存成功')
    showEditDialog.value = false
    Object.keys(editForm.value).forEach(key => delete editForm.value[key])
    resetUploadFileLists()
    refreshData()
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

// 保存从表编辑
const handleDetailSaveEdit = async () => {
  if (!detailEditFormRef.value) return

  try {
    await detailEditFormRef.value.validate()

    const dtIndex = currentDetailTableIndex.value
    if (dtIndex < 0) return

    const detailTable = detailTablesConfig.value[dtIndex]
    if (!detailTable) return

    let currentBtn: any = null
    if (detailDialogMode.value === 'add') {
      currentBtn = getDetailTableButtonBarButtons(detailTable).find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
    } else if (detailDialogMode.value === 'edit') {
      currentBtn = getDetailTableRowButtons(detailTable).find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
    }

    if (!currentBtn) {
      ElMessage.error('未找到对应的按钮配置')
      return
    }

    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error('未配置保存API或SQL')
      return
    }

    // 转换 MultiSelect 数值为逗号分隔的字符串
    const submitData = { ...detailEditForm.value }
    const formCols = getDetailTableFormColumns(detailTable)
    formCols.forEach((col: any) => {
      if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
        if (Array.isArray(submitData[col.field])) {
          submitData[col.field] = submitData[col.field].join(',')
        }
      }
    })

    // 构建表单数据（只包含从表字段）
    const finalFormData = { ...submitData }

    // 处理数据映射：用父数据填充映射字段（会覆盖表单中的空值）
    const parentData = selectedMasterRow.value || (selectedRows.value.length > 0 ? selectedRows.value[0] : null)
    if (parentData && detailTable.dataMapping && Array.isArray(detailTable.dataMapping)) {
      detailTable.dataMapping.forEach((mapping: any) => {
        if (mapping.sourceField && mapping.targetField && parentData[mapping.sourceField] !== undefined) {
          // 直接设置父数据到映射字段（会覆盖表单中的值，包括空字符串）
          finalFormData[mapping.targetField] = parentData[mapping.sourceField]
        }
      })
    }

    // 构建请求参数（包含从表索引和按钮代码）
    const menuId = getCurrentMenuId()
    const detailParams = {
      menuId,
      detailTableIndex: dtIndex,
      buttonCode: currentBtn.buttonCode
    }

    // 执行操作（像主表一样传递表单数据）
    await executeButtonAction(currentBtn, finalFormData, menuId, detailParams)

    ElMessage.success('保存成功')
    showDetailEditDialog.value = false
    Object.keys(detailEditForm.value).forEach(key => delete detailEditForm.value[key])
    currentDetailTableRow.value = null

    // 刷新从表数据
    await loadDetailTableData(dtIndex)
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

// 暴露刷新方法
defineExpose({
  refresh: loadData
})
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.scss' as *;

.button-page-content {
  min-height: 200px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.search-card {
  margin-bottom: 16px;

  :deep(.el-card__body) {
    padding: 8px 12px;
  }

  .search-form-wrapper {
    display: flex;
    align-items: flex-start;
    gap: 8px;

    .search-form {
      flex: 1;
      min-width: 0;

      :deep(.el-form) {
        display: flex !important;
        flex-wrap: wrap !important;
        align-items: flex-start;
      }

      :deep(.el-form-item) {
        display: inline-flex !important;
        margin-bottom: 10px;
        margin-right: 10px;

        .el-form-item__content {
          width: 190px;
        }

        /* 日期范围选择器需要更宽的空间 */
        &.date-range-item .el-form-item__content {
          width: auto;
        }
      }
    }

    .search-actions {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-shrink: 0;
      align-self: flex-start;
      margin-top: 2px;
    }
  }
}

/* 确保所有表格单元格居中对齐 */
.button-page-content :deep(.el-table__body-wrapper .el-table__cell) {
  text-align: center !important;
}

.button-page-content :deep(.el-table__header-wrapper .el-table__cell) {
  text-align: center !important;
}

/* ==================== 主从表/树表关联样式 ==================== */
/* 从表Tabs */
.detail-tables-tabs {
  margin-top: 16px;

  :deep(.el-tabs__header) {
    margin-bottom: 12px;
  }
}

/* 从表按钮栏 */
.detail-table-button-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  padding: 8px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

/* 从表表格 */
.detail-table {
  width: 100%;

  :deep(.el-table__body-wrapper) {
    max-height: 400px;
    overflow-y: auto;
  }
}

/* 树表关联布局 */
.tree-table-layout {
  margin-top: 16px;
  height: calc(100vh - 300px);
  min-height: 500px;
}

.tree-card {
  height: 100%;

  :deep(.el-card__body) {
    height: calc(100% - 60px);
    overflow-y: auto;
  }

  .custom-tree-node {
    display: flex;
    align-items: center;
    gap: 6px;
  }
}

.table-card {
  height: 100%;

  :deep(.el-card__body) {
    height: calc(100% - 60px);
    overflow-y: auto;
  }
}

/* 全屏模式样式 */
.is-fullscreen {
  :deep(.el-dialog__body) {
    height: calc(100vh - 120px);
    overflow-y: auto;
  }
}

/* ==================== 对话框表单居中样式 ==================== */
/* 仅针对编辑对话框（.edit-dialog）应用居中样式，不影响其他对话框 */
:deep(.el-dialog.edit-dialog) {
  .el-form {
    max-width: #{$form-dialog-max-width};
    margin: 0 auto;

    .el-form-item {
      display: flex;
      justify-content: center;
      margin-bottom: #{$form-item-margin-bottom};

      .el-form-item__label {
        width: #{$form-label-width};
        text-align: right;
        flex-shrink: 0;
      }

      .el-form-item__content {
        width: #{$form-item-content-width};
        max-width: #{$form-item-content-width};
        flex-shrink: 0;

        .el-input,
        .el-select,
        .el-input-number,
        .el-cascader,
        .el-date-picker {
          width: 100%;
        }
      }
    }
  }
}
</style>
