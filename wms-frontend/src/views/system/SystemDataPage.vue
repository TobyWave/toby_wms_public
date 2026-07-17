<template>
  <div class="system-data-page">
    <!-- 骨架屏加载状态 -->
    <div v-if="!menuConfig" class="loading-skeleton">
      <!-- 按钮栏骨架 -->
      <div class="skeleton-button-bar">
        <el-skeleton-item variant="button" style="width: 80px; height: 32px;" />
        <el-skeleton-item variant="button" style="width: 80px; height: 32px;" />
        <el-skeleton-item variant="button" style="width: 80px; height: 32px;" />
      </div>

      <!-- 搜索区域骨架 -->
      <el-card shadow="never" class="skeleton-search">
        <div class="skeleton-search-items">
          <el-skeleton-item variant="input" style="width: 200px; height: 32px;" />
          <el-skeleton-item variant="input" style="width: 200px; height: 32px;" />
          <el-skeleton-item variant="button" style="width: 80px; height: 32px;" />
          <el-skeleton-item variant="button" style="width: 80px; height: 32px;" />
        </div>
      </el-card>

      <!-- 表格骨架 -->
      <el-card shadow="never" class="skeleton-table">
        <el-skeleton :rows="8" animated />
        <div class="skeleton-pagination">
          <el-skeleton-item variant="text" style="width: 120px; height: 32px;" />
          <el-skeleton-item variant="text" style="width: 120px; height: 32px;" />
          <el-skeleton-item variant="text" style="width: 100px; height: 32px;" />
        </div>
      </el-card>
    </div>

    <!-- 实际内容 -->
    <div v-else class="page-content">
      <!-- 查询和按钮区域（树表关联页面不显示） -->
      <el-card v-if="menuConfig?.pageType !== 'tree_table' && (hasAnySearchColumns || buttonBarButtons.length > 0)" shadow="never" class="search-card">
        <div class="search-form-wrapper" ref="searchFormContainerRef">
          <el-form :inline="true" :model="searchForm" class="search-form" ref="searchFormRef">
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
                  :start-placeholder="t('common.startDate')"
                  :end-placeholder="t('common.endDate')"
                  clearable
                  value-format="YYYY-MM-DD"
                  style="width: 220px"
                />
                <!-- 日期时间范围选择器 -->
                <el-date-picker
                  v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
                  v-model="searchForm[col.field]"
                  type="datetimerange"
                  :start-placeholder="t('common.startDate')"
                  :end-placeholder="t('common.endDate')"
                  clearable
                  value-format="YYYY-MM-DD HH:mm:ss"
                  style="width: 360px"
                />
                <!-- 下拉框（仅当配置了数据源时才显示选项） -->
                <el-select
                  v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
                  v-model="searchForm[col.field]"
                  :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                  clearable
                  style="width: 190px"
                >
                  <el-option
                    v-for="item in getDictionaryData(col.field)"
                    :key="item.id"
                    :label="item.text"
                    :value="item.id"
                  />
                </el-select>
                <!-- 多选下拉框 -->
                <el-select
                  v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
                  v-model="searchForm[col.field]"
                  :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                  clearable
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  style="width: 190px"
                >
                  <el-option
                    v-for="item in getDictionaryData(col.field)"
                    :key="item.id"
                    :label="item.text"
                    :value="item.id"
                  />
                </el-select>
                <!-- 数字输入框 -->
                <el-input-number
                  v-else-if="col.controlTypeCode === 'ControlType_Number'"
                  v-model="searchForm[col.field]"
                  :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                  clearable
                />
                <!-- 文本框（兜底） -->
                <el-input
                  v-else
                  v-model="searchForm[col.field]"
                  :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                  clearable
                />
              </el-form-item>
            </template>
          </el-form>

          <!-- 右侧按钮组 -->
          <div class="search-actions">
            <!-- 查询和重置按钮 -->
            <el-button @click="handleReset">
              <el-icon><Refresh /></el-icon>
              {{ t('common.refresh') }}
            </el-button>
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              {{ t('common.search') }}
            </el-button>
            <!-- 高级查询按钮 -->
            <el-button
              v-if="hasAdvancedSearch"
              :type="showAdvancedSearch ? 'warning' : 'default'"
              @click="toggleAdvancedSearch"
            >
              <el-icon><Operation /></el-icon>
              {{ t('common.advancedSearch') || '高级查询' }}
              <el-badge v-if="hasFilledAdvancedConditions" :value="filledAdvancedCount" class="advanced-badge" />
            </el-button>
          </div>
        </div>

        <!-- 按钮栏（显示在查询条件下方） -->
        <div class="button-bar" v-if="buttonBarButtons.length > 0">
          <el-button
            v-for="btn in buttonBarButtons"
            :key="btn.id || btn.buttonCode"
            :type="getButtonType(btn.typeCode, btn.colorType)"
            :icon="btn.icon"
            @click="handleButtonClick(btn)"
          >
            {{ getButtonLabel(btn) }}
          </el-button>
        </div>
      </el-card>

      <!-- 高级查询抽屉 -->
      <el-drawer
        v-model="showAdvancedSearch"
        :title="t('common.advancedSearch') || '高级查询'"
        direction="rtl"
        :size="400"
      >
        <el-form :model="searchForm" label-width="100px" ref="advancedSearchFormRef">
          <template v-for="col in advancedSearchColumns" :key="col.field">
            <el-form-item
              :label="getColumnLabelForForm(col)"
              :class="col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime' ? 'date-range-item' : ''"
            >
              <!-- 日期范围选择器 -->
              <el-date-picker
                v-if="col.controlTypeCode === 'ControlType_Date'"
                v-model="searchForm[col.field]"
                type="daterange"
                :start-placeholder="t('common.startDate')"
                :end-placeholder="t('common.endDate')"
                clearable
                value-format="YYYY-MM-DD"
                style="width: 320px"
              />
              <!-- 日期时间范围选择器 -->
              <el-date-picker
                v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
                v-model="searchForm[col.field]"
                type="datetimerange"
                :start-placeholder="t('common.startDate')"
                :end-placeholder="t('common.endDate')"
                clearable
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 420px"
              />
              <!-- 下拉框（仅当配置了数据源时才显示选项） -->
              <el-select
                v-else-if="(col.controlTypeCode === 'ControlType_Select' ) && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                clearable
                style="width: 100%"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id"
                  :label="item.text"
                  :value="item.id"
                />
              </el-select>
              <!-- 多选下拉框 -->
              <el-select
                v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
                v-model="searchForm[col.field]"
                :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                clearable
                multiple
                collapse-tags
                collapse-tags-tooltip
                style="width: 190px"
              >
                <el-option
                  v-for="item in getDictionaryData(col.field)"
                  :key="item.id"
                  :label="item.text"
                  :value="item.id"
                />
              </el-select>
              <!-- 数字输入框 -->
              <el-input-number
                v-else-if="col.controlTypeCode === 'ControlType_Number'"
                v-model="searchForm[col.field]"
                :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                clearable
                style="width: 100%"
              />
              <!-- 文本框（兜底） -->
              <el-input
                v-else
                v-model="searchForm[col.field]"
                :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                clearable
              />
            </el-form-item>
          </template>
        </el-form>
        <template #footer>
          <el-button @click="showAdvancedSearch = false">{{ t('common.cancel') || '取消' }}</el-button>
          <el-button type="primary" @click="handleAdvancedSearchConfirm">{{ t('common.confirm') || '确定' }}</el-button>
        </template>
      </el-drawer>

    <!-- 数据表格（树表关联页面不显示） -->
    <el-card v-if="menuConfig?.pageType !== 'tree_table'" shadow="never" class="table-card">
      <el-table
        :data="tableData"
        v-loading="loading"
        border
        stripe
        highlight-current-row
        @row-click="handleRowClick"
        @row-dblclick="handleRowDblClick"
        @selection-change="handleSelectionChange"
        @row-contextmenu="handleTableContextMenu"
      >
        <el-table-column type="selection" width="55" v-if="hasBatchOperation" />
        <el-table-column
          v-for="col in displayColumns"
          :key="col.field"
          :prop="col.field"
          :label="getColumnLabel(col)"
          :width="col.width"
          :align="'center'"
          :show-overflow-tooltip="true"
        >
          <template #default="{ row }">
            <!-- 布尔值类型显示为是/否 -->
            <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
              {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? t('common.yes') : t('common.no') }}
            </span>
            <!-- 下拉框类型且配置了数据源，使用字典映射显示 -->
            <span v-else-if="(col.controlTypeCode === 'ControlType_Select' ) && col.dataSource">
              {{ getDictionaryLabel(col.field, row[col.field]) }}
            </span>
            <!-- 多选下拉框类型，显示为逗号分隔的文本 -->
            <span v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource">
              {{ row[col.field] ? String(row[col.field]).split(',').map((val: string) => getDictionaryLabel(col.field, val.trim())).join(', ') : row[col.field] }}
            </span>
            <!-- 文件上传类型，显示下载链接 -->
            <div v-else-if="col.controlTypeCode === 'ControlType_FileUpload' && row[col.field]" class="file-link">
              <el-button type="primary" link size="small" @click="downloadFile(row[col.field])">
                <el-icon><Download /></el-icon>
                {{ getFileNameFromUrl(row[col.field]) }}
              </el-button>
            </div>
            <!-- 图片上传类型，显示预览 -->
            <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload' && row[col.field]" class="image-preview">
              <el-image
                :src="row[col.field]"
                :preview-src-list="[row[col.field]]"
                fit="cover"
                style="width: 60px; height: 60px; border-radius: 4px;"
                preview-teleported
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
            </div>
            <!-- 文本类型，使用show-overflow-tooltip -->
            <span v-else class="table-cell-text">{{ row[col.field] }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="240" fixed="right" align="center" v-if="rowButtons.length > 0">
          <template #default="{ row }">
            <el-button
              v-for="btn in rowButtons"
              :key="btn.id"
              :type="getButtonType(btn.typeCode, btn.colorType)"
              :link="!btn.colorType"
              size="small"
              @click="handleRowButtonClick(btn, row)"
              class="operation-button"
            >
              <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
              {{ getButtonLabel(btn) }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-if="isMasterTablePaginationEnabled"
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="sizes, prev, pager, next, total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        background
      />
    </el-card>

    <!-- 从表区域 (主从表页面) - 使用Tab控件 -->
    <el-tabs v-if="menuConfig?.pageType === 'master_detail' && detailTablesConfig.length > 0" v-model="activeDetailTabIndex" type="border-card" class="detail-tables-tabs">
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
            :type="getButtonType(btn.typeCode, btn.colorType)"
            :icon="btn.icon"
            size="small"
            @click="handleDetailTableButtonClick(detailTable, btn, Number(dtIndex))"
          >
            {{ getDetailTableButtonLabel(btn, Number(dtIndex)) }}
          </el-button>
        </div>

        <!-- 从表数据 -->
        <el-table
          :data="getDetailTableData(detailTable)"
          v-loading="detailTableLoading[Number(dtIndex)]"
          border
          stripe
          class="detail-table"
          @selection-change="(rows: any[]) => handleDetailTableSelectionChange(Number(dtIndex), rows)"
          @row-contextmenu="(row: any, column: any, event: MouseEvent) => handleDetailTableContextMenu(detailTable, Number(dtIndex), row, column, event)"
          @row-dblclick="(row: any) => handleDetailTableRowDblClick(detailTable, row, Number(dtIndex))"
        >
          <el-table-column type="selection" width="55" v-if="detailTable.enableCheckbox === 1" />
          <el-table-column
            v-for="col in getDetailTableDisplayColumns(detailTable)"
            :key="col.field"
            :prop="col.field"
            :label="getDetailTableColumnLabel(col, Number(dtIndex))"
            :width="col.width"
            :align="'center'"
          >
            <template #default="{ row }">
              <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
                {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? t('common.yes') : t('common.no') }}
              </span>
              <span v-else>{{ row[col.field] }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('common.operation')" width="240" fixed="right" align="center" v-if="getDetailTableRowButtons(detailTable).length > 0">
            <template #default="{ row }">
              <el-button
                v-for="btn in getDetailTableRowButtons(detailTable)"
                :key="btn.buttonCode"
                :type="getButtonType(btn.typeCode, btn.colorType)"
                :link="!btn.colorType"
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

    <!-- 树表关联页面布局 -->
    <el-row v-if="menuConfig?.pageType === 'tree_table'" :gutter="16" class="tree-table-layout">
      <!-- 左侧树 -->
      <el-col :span="4">
        <el-card shadow="never" class="tree-card">
          <template #header>
            <div class="card-header">
              <span>{{ leftTreeConfig?.tableLabel || '树形数据' }}</span>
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
            @node-contextmenu="handleTreeNodeContextMenu"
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

      <!-- 右侧列表 -->
      <el-col :span="20">
        <el-card shadow="never" class="table-card">
          <!-- 查询和按钮区域 -->
          <div class="search-form-wrapper" ref="rightSearchFormContainerRef" v-if="rightHasAnySearchColumns || rightButtonBarButtons.length > 0">
            <el-form :inline="true" :model="rightSearchForm" class="search-form" ref="rightSearchFormRef">
              <!-- 普通查询条件（自动换行） -->
              <template v-for="col in rightNormalSearchColumns" :key="col.field">
                <el-form-item
                  :label="getColumnLabelForForm(col)"
                  :class="col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime' ? 'date-range-item' : ''"
                >
                  <!-- 日期范围选择器 -->
                  <el-date-picker
                    v-if="col.controlTypeCode === 'ControlType_Date'"
                    v-model="rightSearchForm[col.field]"
                    type="daterange"
                    :start-placeholder="t('common.startDate')"
                    :end-placeholder="t('common.endDate')"
                    clearable
                    value-format="YYYY-MM-DD"
                    style="width: 220px"
                  />
                  <!-- 日期时间范围选择器 -->
                  <el-date-picker
                    v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
                    v-model="rightSearchForm[col.field]"
                    type="datetimerange"
                    :start-placeholder="t('common.startDate')"
                    :end-placeholder="t('common.endDate')"
                    clearable
                    value-format="YYYY-MM-DD HH:mm:ss"
                    style="width: 360px"
                  />
                  <!-- 下拉框（仅当配置了数据源时才显示选项） -->
                  <el-select
                    v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
                    v-model="rightSearchForm[col.field]"
                    :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                    clearable
                    style="width: 190px"
                  >
                    <el-option
                      v-for="item in getDictionaryData(col.field)"
                      :key="item.id"
                      :label="item.text"
                      :value="item.id"
                    />
                  </el-select>
                  <!-- 多选下拉框 -->
                  <el-select
                    v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
                    v-model="rightSearchForm[col.field]"
                    :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
                    clearable
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                    style="width: 190px"
                  >
                    <el-option
                      v-for="item in getDictionaryData(col.field)"
                      :key="item.id"
                      :label="item.text"
                      :value="item.id"
                    />
                  </el-select>
                  <!-- 数字输入框 -->
                  <el-input-number
                    v-else-if="col.controlTypeCode === 'ControlType_Number'"
                    v-model="rightSearchForm[col.field]"
                    :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                    clearable
                  />
                  <!-- 文本框（兜底） -->
                  <el-input
                    v-else
                    v-model="rightSearchForm[col.field]"
                    :placeholder="t('message.inputPlaceholder', { field: getColumnLabelForForm(col) })"
                    clearable
                  />
                </el-form-item>
              </template>
            </el-form>

            <!-- 右侧按钮组 -->
            <div class="search-actions">
              <!-- 查询和重置按钮 -->
              <el-button @click="handleRightReset">
                <el-icon><Refresh /></el-icon>
                {{ t('common.refresh') }}
              </el-button>
              <el-button type="primary" @click="handleRightSearch">
                <el-icon><Search /></el-icon>
                {{ t('common.search') }}
              </el-button>
            </div>
          </div>

          <!-- 按钮栏（显示在查询条件下方） -->
          <div class="button-bar" v-if="rightButtonBarButtons.length > 0">
            <el-button
              v-for="btn in rightButtonBarButtons"
              :key="btn.id || btn.buttonCode"
              :type="getButtonType(btn.typeCode, btn.colorType)"
              :icon="btn.icon"
              @click="handleRightButtonClick(btn)"
            >
              {{ getButtonLabel(btn) }}
            </el-button>
          </div>

          <!-- 数据表格 -->
          <el-table
            :data="rightTableData"
            v-loading="rightTableLoading"
            border
            stripe
            highlight-current-row
            @row-click="handleRightRowClick"
            @row-dblclick="handleRightTableRowDblClick"
            @selection-change="handleRightSelectionChange"
          >
            <el-table-column type="selection" width="55" v-if="hasRightBatchOperation" />
            <el-table-column
              v-for="col in rightDisplayColumns"
              :key="col.field"
              :prop="col.field"
              :label="getColumnLabel(col)"
              :width="col.width"
              :align="'center'"
              :show-overflow-tooltip="true"
            >
              <template #default="{ row }">
                <!-- 布尔值类型显示为是/否 -->
                <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
                  {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? t('common.yes') : t('common.no') }}
                </span>
                <!-- 下拉框类型且配置了数据源，使用字典映射显示 -->
                <span v-else-if="(col.controlTypeCode === 'ControlType_Select' ) && col.dataSource">
                  {{ getDictionaryLabel(col.field, row[col.field]) }}
                </span>
                <!-- 多选下拉框类型，显示为逗号分隔的文本 -->
                <span v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource">
                  {{ row[col.field] ? String(row[col.field]).split(',').map((val: string) => getDictionaryLabel(col.field, val.trim())).join(', ') : row[col.field] }}
                </span>
                <!-- 文本类型，使用show-overflow-tooltip -->
                <span v-else class="table-cell-text">{{ row[col.field] }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('common.operation')" width="240" fixed="right" align="center" v-if="rightRowButtons.length > 0">
              <template #default="{ row }">
                <el-button
                  v-for="btn in rightRowButtons"
                  :key="btn.id"
                  :type="getButtonType(btn.typeCode, btn.colorType)"
                  :link="!btn.colorType"
                  size="small"
                  @click="handleRightRowButtonClick(btn, row)"
                  class="operation-button"
                >
                  <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
                  {{ getButtonLabel(btn) }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <el-pagination
            v-if="isRightTablePaginationEnabled"
            v-model:current-page="rightPagination.current"
            v-model:page-size="rightPagination.size"
            :total="rightPagination.total"
            :page-sizes="[10, 20, 50, 100]"
            layout="sizes, prev, pager, next, total"
            @size-change="handleRightSizeChange"
            @current-change="handleRightCurrentChange"
            background
          />
        </el-card>
      </el-col>
    </el-row>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :title="dialogTitle"
      width="800px"
      :close-on-click-modal="false"
      class="edit-dialog"
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        :rules="editFormRules"
         label-width="auto"
      >
        <el-form-item
          v-for="col in editColumns"
          :key="col.field"
          :label="(col.isHidden || col.hiddenInForm) ? '' : getColumnLabelForForm(col)"
          :prop="col.field"
          v-show="!(col.isHidden || col.hiddenInForm)"
        >
          <!-- 密码框 -->
          <el-input
            v-if="col.controlTypeCode === 'ControlType_Password'"
            v-model="editForm[col.field]"
            type="password"
            :placeholder="dialogMode === 'edit' ? '不修改请留空' : '请输入密码'"
            :disabled="col.isReadonly || dialogMode === 'view'"
            show-password
          />
          <!-- 文本框 -->
          <el-input
            v-else-if="col.controlTypeCode === 'ControlType_String'"
            v-model="editForm[col.field]"
            :disabled="col.isReadonly || dialogMode === 'view'"
          />
          <!-- 数字框 -->
          <el-input-number
            v-else-if="col.controlTypeCode === 'ControlType_Number'"
            v-model="editForm[col.field]"
            :disabled="col.isReadonly || dialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 下拉框（仅当控件类型是下拉框且配置了数据源时） -->
          <el-select
            v-else-if="col.controlTypeCode === 'ControlType_Select' && col.dataSource"
            v-model="editForm[col.field]"
            :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
            :disabled="col.isReadonly || dialogMode === 'view'"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="item in getDictionaryData(col.field)"
              :key="item.id"
              :label="item.text"
              :value="item.id"
            />
          </el-select>
          <!-- 多选下拉框 -->
          <el-select
            v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
            v-model="editForm[col.field]"
            :placeholder="t('message.selectPlaceholder', { field: getColumnLabelForForm(col) })"
            :disabled="col.isReadonly || dialogMode === 'view'"
            clearable
            multiple
            collapse-tags
            collapse-tags-tooltip
            style="width: 100%"
          >
            <el-option
              v-for="item in getDictionaryData(col.field)"
              :key="item.id"
              :label="item.text"
              :value="item.id"
            />
          </el-select>
          <!-- 布尔值使用 switch -->
          <el-switch
            v-else-if="col.controlTypeCode === 'ControlType_Boolean' "
            v-model="editForm[col.field]"
            :active-value="getBooleanValue(true, editForm[col.field])"
            :inactive-value="getBooleanValue(false, editForm[col.field])"
            :disabled="col.isReadonly || dialogMode === 'view'"
          />
          <!-- 日期 -->
          <el-date-picker
            v-else-if="col.controlTypeCode === 'ControlType_Date'"
            v-model="editForm[col.field]"
            type="date"
            value-format="YYYY-MM-DD"
            :disabled="col.isReadonly || dialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 日期时间 -->
          <el-date-picker
            v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
            v-model="editForm[col.field]"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            :disabled="col.isReadonly || dialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 文件上传控件 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_FileUpload'" class="file-upload-wrapper">
            <el-upload
              :disabled="col.isReadonly || dialogMode === 'view'"
              :show-file-list="true"
              :on-remove="(file: any) => handleFileRemove(col.field, file)"
              :on-change="(file: any) => handleFileChange(col.field, file)"
              :file-list="getFileList(col.field)"
              :auto-upload="false"
              class="file-upload-control"
            >
              <el-button type="primary" size="small">
                <el-icon><Upload /></el-icon>
                选择文件
              </el-button>
              <template #tip>
                <div class="el-upload__tip">
                  支持 PDF、Word、Excel、TXT 等格式，不超过 10MB
                </div>
              </template>
            </el-upload>
          </div>
          <!-- 图片上传控件 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload'" class="image-upload-wrapper">
            <el-upload
              :disabled="col.isReadonly || dialogMode === 'view'"
              :show-file-list="true"
              :on-remove="(file: any) => handleImageRemove(col.field, file)"
              :on-change="(file: any) => handleImageChange(col.field, file)"
              :file-list="getImageFileList(col.field)"
              :auto-upload="false"
              list-type="picture-card"
              accept="image/*"
              class="image-upload-control"
            >
              <el-icon><Plus /></el-icon>
              <template #tip>
                <div class="el-upload__tip">
                  支持 JPG、PNG、GIF、WEBP 格式，不超过 5MB
                </div>
              </template>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleCancelEditDialog">{{ t('common.cancel') }}</el-button>
        <el-button
          v-if="dialogMode !== 'view'"
          type="primary"
          @click="handleSaveEdit"
        >
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 详情查看对话框 -->
    <el-dialog
      v-model="showViewDialog"
      :title="viewDialogTitle"
      width="800px"
      :close-on-click-modal="false"
      class="view-dialog"
    >
      <el-descriptions :column="1" border>
        <el-descriptions-item
          v-for="col in viewColumns"
          :key="col.field"
          :label="col.hiddenInForm === true ? '' : getColumnLabelForForm(col)"
          :label-align="'right'"
          :label-style="{ width: '150px' }"
        >
          <!-- 布尔值显示 -->
          <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
            {{ viewFormData[col.field] === 1 || viewFormData[col.field] === '1' || viewFormData[col.field] === true ? t('common.yes') : t('common.no') }}
          </span>
          <!-- 下拉框类型且配置了数据源，使用字典映射显示 -->
          <span v-else-if="(col.controlTypeCode === 'ControlType_Select' ) && col.dataSource">
            {{ getDictionaryLabel(col.field, viewFormData[col.field]) }}
          </span>
          <!-- 多选下拉框类型，显示为逗号分隔的文本 -->
          <span v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource">
            {{ viewFormData[col.field] ? String(viewFormData[col.field]).split(',').map((val: string) => getDictionaryLabel(col.field, val.trim())).join(', ') : viewFormData[col.field] }}
          </span>
          <!-- 文件上传类型，显示下载链接 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_FileUpload' && viewFormData[col.field]">
            <el-button type="primary" link size="small" @click="downloadFile(viewFormData[col.field])">
              <el-icon><Download /></el-icon>
              {{ getFileNameFromUrl(viewFormData[col.field]) }}
            </el-button>
          </div>
          <!-- 图片上传类型，显示预览 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload' && viewFormData[col.field]">
            <el-image
              :src="viewFormData[col.field]"
              :preview-src-list="[viewFormData[col.field]]"
              fit="cover"
              style="width: 100px; height: 100px; border-radius: 4px;"
              preview-teleported
            >
              <template #error>
                <div class="image-slot">
                  <el-icon><Picture /></el-icon>
                </div>
              </template>
            </el-image>
          </div>
          <!-- 默认文本显示 -->
          <span v-else>{{ viewFormData[col.field] !== null && viewFormData[col.field] !== undefined ? viewFormData[col.field] : '-' }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="showViewDialog = false">{{ t('common.confirm') || '确认' }}</el-button>
      </template>
    </el-dialog>

    <!-- 从表详情查看对话框 -->
    <el-dialog
      v-model="showDetailViewDialog"
      :title="detailViewDialogTitle"
      width="800px"
      :close-on-click-modal="false"
      class="view-dialog"
    >
      <el-descriptions :column="1" border>
        <el-descriptions-item
          v-for="col in detailViewColumns"
          :key="col.field"
          :label="col.hiddenInForm === true ? '' : getDetailTableColumnLabel(col, detailViewTableIndex)"
          :label-align="'right'"
          :label-style="{ width: '150px' }"
        >
          <!-- 布尔值显示 -->
          <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
            {{ detailViewFormData[col.field] === 1 || detailViewFormData[col.field] === '1' || detailViewFormData[col.field] === true ? t('common.yes') : t('common.no') }}
          </span>
          <!-- 下拉框类型且配置了数据源，使用字典映射显示 -->
          <span v-else-if="(col.controlTypeCode === 'ControlType_Select' ) && col.dataSource">
            {{ getDictionaryLabel(col.field, detailViewFormData[col.field]) }}
          </span>
          <!-- 默认文本显示 -->
          <span v-else>{{ detailViewFormData[col.field] !== null && detailViewFormData[col.field] !== undefined ? detailViewFormData[col.field] : '-' }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="showDetailViewDialog = false">{{ t('common.confirm') || '确认' }}</el-button>
      </template>
    </el-dialog>

    <!-- 从表编辑对话框 -->
    <el-dialog
      v-model="detailEditDialogVisible"
      :title="detailDialogTitle"
      width="800px"
      :close-on-click-modal="false"
      class="edit-dialog"
    >
      <el-form
        ref="detailEditFormRef"
        :model="detailEditForm"
        :rules="detailFormRules"
        label-width="120px"
      >
        <el-form-item
          v-for="col in getCurrentDetailTableColumns"
          :key="col.field"
          :label="(col.isHidden || col.hiddenInForm) ? '' : getDetailTableColumnLabel(col, currentDetailTableIndex)"
          :prop="col.field"
          v-show="!(col.isHidden || col.hiddenInForm)"
        >
          <!-- 文本框 -->
          <el-input
            v-if="col.controlTypeCode === 'ControlType_String'"
            v-model="detailEditForm[col.field]"
            :placeholder="t('message.inputPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            :disabled="col.isReadonly || detailDialogMode === 'view'"
          />
          <!-- 数字框 -->
          <el-input-number
            v-else-if="col.controlTypeCode === 'ControlType_Number'"
            v-model="detailEditForm[col.field]"
            :disabled="col.isReadonly || detailDialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 日期 -->
          <el-date-picker
            v-else-if="col.controlTypeCode === 'ControlType_Date'"
            v-model="detailEditForm[col.field]"
            type="date"
            :placeholder="t('message.selectPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            clearable
            value-format="YYYY-MM-DD"
            :disabled="col.isReadonly || detailDialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 日期时间 -->
          <el-date-picker
            v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
            v-model="detailEditForm[col.field]"
            type="datetime"
            :placeholder="t('message.selectPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            clearable
            value-format="YYYY-MM-DD HH:mm:ss"
            :disabled="col.isReadonly || detailDialogMode === 'view'"
            style="width: 100%"
          />
          <!-- 文件上传控件 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_FileUpload'" class="file-upload-wrapper">
            <el-upload
              :disabled="col.isReadonly || detailDialogMode === 'view'"
              :show-file-list="true"
              :on-remove="(file: any) => handleDetailFileRemove(col.field, file)"
              :on-change="(file: any) => handleDetailFileChange(col.field, file)"
              :file-list="getDetailFileList(col.field)"
              :auto-upload="false"
              class="file-upload-control"
            >
              <el-button type="primary" size="small">
                <el-icon><Upload /></el-icon>
                选择文件
              </el-button>
              <template #tip>
                <div class="el-upload__tip">
                  支持 PDF、Word、Excel、TXT 等格式，不超过 10MB
                </div>
              </template>
            </el-upload>
          </div>
          <!-- 图片上传控件 -->
          <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload'" class="image-upload-wrapper">
            <el-upload
              :disabled="col.isReadonly || detailDialogMode === 'view'"
              :show-file-list="true"
              :on-remove="(file: any) => handleDetailImageRemove(col.field, file)"
              :on-change="(file: any) => handleDetailImageChange(col.field, file)"
              :file-list="getDetailImageFileList(col.field)"
              :auto-upload="false"
              list-type="picture-card"
              accept="image/*"
              class="image-upload-control"
            >
              <el-icon><Plus /></el-icon>
              <template #tip>
                <div class="el-upload__tip">
                  支持 JPG、PNG、GIF、WEBP 格式，不超过 5MB
                </div>
              </template>
            </el-upload>
          </div>
          <!-- 布尔值 -->
          <el-switch
            v-else-if="col.controlTypeCode === 'ControlType_Boolean'"
            v-model="detailEditForm[col.field]"
            :active-value="1"
            :inactive-value="0"
            :disabled="detailDialogMode === 'view'"
          />
          <!-- 下拉框 -->
          <el-select
            v-else-if="col.controlTypeCode === 'ControlType_Select'"
            v-model="detailEditForm[col.field]"
            :placeholder="t('message.selectPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            clearable
            :disabled="detailDialogMode === 'view'"
            style="width: 100%"
          >
            <el-option
              v-for="item in getDictionaryData(col.field)"
              :key="item.id"
              :label="item.text"
              :value="item.id"
            />
          </el-select>
          <!-- 多选下拉 -->
          <el-select
            v-else-if="col.controlTypeCode === 'ControlType_MultiSelect'"
            v-model="detailEditForm[col.field]"
            :placeholder="t('message.selectPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            multiple
            clearable
            :disabled="detailDialogMode === 'view'"
            style="width: 100%"
          >
            <el-option
              v-for="item in getDictionaryData(col.field)"
              :key="item.id"
              :label="item.text"
              :value="item.id"
            />
          </el-select>
          <!-- 密码框 -->
          <el-input
            v-else-if="col.controlTypeCode === 'ControlType_Password'"
            v-model="detailEditForm[col.field]"
            type="password"
            show-password
            :placeholder="t('message.inputPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            :disabled="detailDialogMode === 'view'"
          />
          <!-- 默认文本框 -->
          <el-input
            v-else
            v-model="detailEditForm[col.field]"
            :placeholder="t('message.inputPlaceholder', { field: getDetailTableColumnLabel(col, currentDetailTableIndex) })"
            :disabled="detailDialogMode === 'view'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="detailEditDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSaveDetailEdit" v-if="detailDialogMode !== 'view'">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 从表按钮表单对话框 -->
    <ButtonFormDialog
      v-model="detailButtonFormDialogVisible"
      :config="detailButtonFormDialogConfig"
      @submit="handleDetailButtonFormSubmit"
    />

    <!-- 用户角色分配对话框 -->
    <UserRoleDialog
      v-if="showUserRoleDialog"
      v-model="showUserRoleDialog"
      :user-id="currentDialogRow?.id"
      :user-info="{
        username: currentDialogRow?.username,
        nickname: currentDialogRow?.nickname
      }"
      @success="handleUserRoleSuccess"
    />

    <!-- 角色菜单权限配置对话框 -->
    <RoleMenuDialog
      v-if="showRoleMenuDialog"
      v-model="showRoleMenuDialog"
      :role-id="currentDialogRow?.id"
      :role-info="{
        name: currentDialogRow?.name,
        code: currentDialogRow?.code
      }"
      @success="handleRoleMenuSuccess"
    />

    <!-- 自定义页面弹窗（支持全屏） -->
    <el-dialog
      v-model="showPageDialog"
      :title="currentDialogButton?.buttonCode || currentDialogButton?.typeCode || '页面'"
      :fullscreen="isFullscreen"
      :width="isFullscreen ? '100%' : '70%'"
      :close-on-click-modal="false"
      @close="handlePageDialogClose"
      class="page-dialog"
    >
      <template #header="{ titleId, titleClass }">
        <div class="dialog-header">
          <span :id="titleId" :class="titleClass">{{ currentDialogButton?.buttonCode || currentDialogButton?.typeCode || '页面' }}</span>
          <div class="header-actions">
            <el-button :icon="isFullscreen ? 'Crop' : 'FullScreen'" circle @click="toggleFullscreen" />
          </div>
        </div>
      </template>
      <div v-if="currentDialogButton?.pageValue" class="page-dialog-content">
        <iframe
          :src="buildPageUrl(currentDialogButton.pageValue, currentDialogRow)"
          frameborder="0"
          class="page-iframe"
        />
      </div>
    </el-dialog>

    <!-- 弹窗配置页面 - Dialog 类型 -->
    <el-dialog
      v-if="buttonPageConfig?.dialogType === 'dialog' || !buttonPageConfig?.dialogType"
      :model-value="showButtonPageDialog"
      @update:model-value="(val: boolean) => showButtonPageDialog = val"
      :fullscreen="isButtonPageFullscreen"
      :width="isButtonPageFullscreen ? '100%' : (buttonPageConfig?.pageWidth || '50%')"
      :close-on-click-modal="false"
      destroy-on-close
      class="button-page-dialog"
    >
      <template #header="{ titleId, titleClass }">
        <div class="dialog-header">
          <span :id="titleId" :class="titleClass">{{ buttonPageDialogTitle }}</span>
          <div class="header-actions">
            <el-button circle @click="toggleButtonPageFullscreen">
              <template #icon>
                <svg v-if="isButtonPageFullscreen" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024"><path fill="currentColor" d="M512 64a448 448 0 1 1 0 896 448 448 0 0 1 0-896zm0 393.664H352.256a32 32 0 1 0 0 64H448V613.44a32 32 0 0 0 64 0v-91.776h95.744a32 32 0 1 0 0-64H512v-91.776a32 32 0 1 0-64 0v91.776z"></path></svg>
                <svg v-else xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024"><path fill="currentColor" d="M160 96h704a32 32 0 0 1 32 32v704a32 32 0 0 1-32 32H160a32 32 0 0 1-32-32V128a32 32 0 0 1 32-32zm32 64v640h640V160H192z"></path></svg>
              </template>
            </el-button>
          </div>
        </div>
      </template>
      <ButtonPageContent
        v-if="buttonPageConfig"
        :page-config="buttonPageConfig"
        :parent-data="buttonPageParentData"
        :i18n-config="menuI18nConfig"
        :button-code="clickedButton?.buttonCode"
        :is-fullscreen="isButtonPageFullscreen"
        :menu-id="getMenuId()"
        @close="handleButtonPageDialogClose"
      />
    </el-dialog>

    <!-- 弹窗配置页面 - Drawer 类型 -->
    <el-drawer
      v-else
      :model-value="showButtonPageDialog"
      @update:model-value="(val: boolean) => showButtonPageDialog = val"
      :title="buttonPageDialogTitle"
      :size="buttonPageConfig?.pageWidth || '50%'"
      :direction="buttonPageConfig?.drawerDirection || 'rtl'"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <ButtonPageContent
        v-if="buttonPageConfig"
        :page-config="buttonPageConfig"
        :parent-data="buttonPageParentData"
        :i18n-config="menuI18nConfig"
        :button-code="clickedButton?.buttonCode"
        :is-fullscreen="isButtonPageFullscreen"
        :menu-id="getMenuId()"
        @close="handleButtonPageDialogClose"
      />
    </el-drawer>
    </div>
    <!-- 结束 page-content -->

    <!-- 按钮表单对话框（主表） -->
    <ButtonFormDialog
      v-model="buttonFormDialogVisible"
      :config="buttonFormDialogConfig"
      :form-data="buttonFormData"
      @submit="handleButtonFormSubmit"
    />

    <!-- 按钮表单对话框（树表右侧） -->
    <ButtonFormDialog
      v-model="rightButtonFormDialogVisible"
      :config="rightButtonFormDialogConfig"
      :form-data="rightButtonFormData"
      @submit="handleRightButtonFormSubmit"
    />

    <!-- 主表右键菜单 -->
    <teleport to="body">
      <div
        v-if="contextMenuVisible"
        class="context-menu"
        :style="{ left: contextMenuPosition.x + 'px', top: contextMenuPosition.y + 'px' }"
        @click.stop
      >
        <div
          v-for="btn in contextMenuButtons"
          :key="btn.buttonCode"
          class="context-menu-item"
          @click="handleContextMenuClick(btn)"
        >
          <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
          <span>{{ getButtonLabel(btn) }}</span>
        </div>
      </div>
    </teleport>

    <!-- 从表右键菜单 -->
    <teleport to="body">
      <template v-for="(detailTable, dtIndex) in detailTablesConfig" :key="`detail-context-${dtIndex}`">
        <div
          v-if="detailContextMenuVisible[dtIndex]"
          class="context-menu"
          :style="{ left: detailContextMenuPosition[dtIndex]?.x + 'px', top: detailContextMenuPosition[dtIndex]?.y + 'px' }"
          @click.stop
        >
          <div
            v-for="btn in getDetailTableContextMenuButtons(detailTable)"
            :key="btn.buttonCode"
            class="context-menu-item"
            @click="handleDetailContextMenuClick(detailTable, dtIndex, btn)"
          >
            <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
            <span>{{ getDetailTableButtonLabel(btn, dtIndex) }}</span>
          </div>
        </div>
      </template>
    </teleport>

    <!-- 左侧树右键菜单 -->
    <teleport to="body">
      <div
        v-if="treeContextMenuVisible"
        class="context-menu"
        :style="{ left: treeContextMenuPosition.x + 'px', top: treeContextMenuPosition.y + 'px' }"
        @click.stop
      >
        <div
          v-for="btn in leftTreeContextMenuButtons"
          :key="btn.buttonCode"
          class="context-menu-item"
          @click="handleTreeContextMenuClick(btn)"
        >
          <el-icon v-if="btn.icon"><component :is="btn.icon" /></el-icon>
          <span>{{ getButtonLabel(btn) }}</span>
        </div>
      </div>
    </teleport>

    <!-- 导出选项弹窗 -->
    <el-dialog
      v-model="showExportDialog"
      :title="t('common.export') || '导出数据'"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="exportForm" label-width="100px">
        <el-form-item :label="t('common.dataRange') || '数据范围'">
          <el-radio-group v-model="exportForm.exportMode">
            <el-radio value="current">
              {{ t('message.currentPage') || '当前页' }} ({{ pagination.size || 20 }}条)
            </el-radio>
            <el-radio value="selected" :disabled="selectedRows.length === 0">
              {{ t('message.selectedRows') || '选中行' }} ({{ selectedRows.length }}条)
            </el-radio>
            <el-radio value="all">
              {{ t('message.allData') || '全部数据' }}
            </el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item :label="t('common.exportConfig') || '导出配置'">
          <div class="export-options">
            <el-checkbox v-model="exportForm.includeDetailTables" :disabled="detailTablesConfig.length === 0">
              {{ t('message.includeDetailTables') || '包含从表数据' }}
              <span v-if="detailTablesConfig.length > 0" class="detail-tables-hint">
                ({{ detailTablesConfig.length }}个从表)
              </span>
            </el-checkbox>
            <el-checkbox v-model="exportForm.formatEnumValues">
              {{ t('message.formatEnumValues') || '格式化枚举值显示' }}
            </el-checkbox>
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showExportDialog = false">{{ t('common.cancel') || '取消' }}</el-button>
        <el-button type="primary" @click="handleExecuteExport">{{ t('common.confirm') || '确认' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, ElLoading, type FormInstance, type FormRules } from 'element-plus'
import { menuApi, type Menu, type DynamicQueryParams } from '@/modules/system/api/menu'
import { dictApi, type DictItem } from '@/modules/system/api/dict'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'
import { useI18n } from 'vue-i18n'
import request from '@/utils/request'
import { uploadGeneralFile, uploadGeneralImage } from '@/api/upload'
import UserRoleDialog from '@/components/UserRoleDialog.vue'
import RoleMenuDialog from '@/components/RoleMenuDialog.vue'
import ButtonPageContent from '@/components/ButtonPageContent.vue'
import ButtonFormDialog from '@/components/ButtonFormDialog.vue'

defineOptions({
  name: 'SystemDataPage'
})

// 接收 menuId 作为 prop
const props = defineProps<{
  menuId?: string
  openExportTasks?: () => void
}>()

const route = useRoute()
const userStore = useUserStore()
const localeStore = useLocaleStore()
const { t } = useI18n()
const { getI18nText } = localeStore

// 状态
const loading = ref(false)
const menuConfig = ref<any>(null)
const tableData = ref<any[]>([])
const dictionary = ref<Record<string, any[]>>({})
const selectedRows = ref<any[]>([])
const currentRow = ref<any>(null) // 当前点击的行（用于工具栏操作按钮）
const isInitialized = ref(false) // 标记是否已经初始化，防止重复加载

// 从表相关状态
const detailTablesData = ref<Record<number, any[]>>({})
const detailTableLoading = ref<Record<number, boolean>>({})
const detailTableSelectedRows = ref<Record<number, any[]>>({}) // 从表选中行数据
const detailTableAutoColumns = ref<Record<number, any[]>>({}) // 从表自动生成的列配置
const activeDetailTabIndex = ref('0') // 从表Tab激活索引
const currentMasterRow = ref<any>(null) // 当前选中的主表行

// 搜索表单
const searchForm = reactive<Record<string, any>>({})
const searchFormContainerRef = ref() // 搜索表单容器引用

// 高级查询面板展开状态
const showAdvancedSearch = ref(false)

// 切换高级查询面板
const toggleAdvancedSearch = () => {
  showAdvancedSearch.value = !showAdvancedSearch.value
}

// 分页
const pagination = reactive({
  current: 1,
  size: 10, // 初始值，会在 getPageConfig 中根据配置更新
  total: 0,
  sortField: '',
  sortOrder: undefined as 'ASC' | 'DESC' | undefined
})

// 从表分页
const detailTablePagination = ref<Record<number, {
  current: number
  size: number
  total: number
  pages: number
}>>({})

// 编辑对话框
const showEditDialog = ref(false)
const dialogTitle = ref('')
const dialogMode = ref<'add' | 'edit' | 'view'>('add') // 对话框模式
const currentButton = ref<any>(null)
const editFormRef = ref<FormInstance>()
const editForm = reactive<Record<string, any>>({})
const editFormRules: FormRules = {}
// 标记当前编辑的是右侧从表（用于树表关联页面）
const isEditingRightTable = ref(false)

// 详情查看对话框
const showViewDialog = ref(false)
const viewDialogTitle = ref('')
const viewFormData = reactive<Record<string, any>>({})

// 从表详情查看对话框
const showDetailViewDialog = ref(false)
const detailViewDialogTitle = ref('')
const detailViewFormData = reactive<Record<string, any>>({})
const detailViewTableIndex = ref<number>(0)

// 从表编辑对话框状态
const detailEditDialogVisible = ref(false)
const detailDialogMode = ref<'add' | 'edit' | 'view'>('add')
const detailDialogTitle = ref('')
const detailEditForm = reactive<Record<string, any>>({})
const detailEditFormRef = ref<FormInstance>()
const currentDetailTableIndex = ref<number>(-1)
const currentDetailRow = ref<any>(null)

// 文件上传相关状态
const uploadFileLists = reactive<Record<string, any[]>>({})
const uploadProgress = reactive<Record<string, number>>({})

// 自定义对话框
const showUserRoleDialog = ref(false)
const showRoleMenuDialog = ref(false)

// 导出选项弹窗
const showExportDialog = ref(false)
const exportForm = reactive({
  exportMode: 'current' as 'current' | 'selected' | 'all',
  includeDetailTables: true,
  formatEnumValues: true
})
const currentExportButton = ref<any>(null)

// 自定义页面弹窗
const showPageDialog = ref(false)
const isFullscreen = ref(false)
const currentDialogButton = ref<any>(null) // 当前按钮配置
const currentDialogRow = ref<any>(null) // 当前行数据（用于对话框组件）

// 弹窗页面相关
const showButtonPageDialog = ref(false)
const buttonPageConfig = ref<any>(null)
const buttonPageParentData = ref<any>(null)
const buttonPageDialogTitle = ref('')
const clickedButton = ref<any>(null) // 当前点击的按钮
const isButtonPageFullscreen = ref(false) // 按钮弹窗全屏状态

// 按钮表单对话框相关状态（主表）
const buttonFormDialogVisible = ref(false)
const buttonFormDialogConfig = ref<any>(null)
const buttonFormData = reactive<Record<string, any>>({})
const buttonFormSelectedRows = ref<any[]>([])

// 按钮表单对话框相关状态（树表右侧）
const rightButtonFormDialogVisible = ref(false)
const rightButtonFormDialogConfig = ref<any>(null)
const rightButtonFormData = reactive<Record<string, any>>({})
const rightButtonFormSelectedRows = ref<any[]>([])

// 按钮表单对话框相关状态（从表）
const detailButtonFormDialogVisible = ref(false)
const detailButtonFormDialogConfig = ref<any>(null)
const detailButtonFormData = reactive<Record<string, any>>({})
const detailButtonFormSelectedRows = ref<any[]>([])

// 当前菜单的多语言配置
const menuI18nConfig = computed(() => {
  // 直接从 menuConfig 获取 i18nData，因为它已经在 getPageConfig 中解析过了
  const i18nData = menuConfig.value?.i18nData
  return i18nData || {}
})

// 右键菜单状态
const contextMenuVisible = ref(false)
const contextMenuPosition = ref({ x: 0, y: 0 })
const contextMenuCurrentRow = ref<any>(null)
const detailContextMenuVisible = ref<Record<number, boolean>>({})
const detailContextMenuPosition = ref<Record<number, { x: number; y: number }>>({})
const detailContextMenuCurrentRow = ref<Record<number, any>>({})

// 树表关联页面状态
const treeData = ref<any[]>([])
const treeLoading = ref(false)
const selectedTreeNode = ref<any>(null)
const treeRef = ref()
// 左侧树的右键菜单状态
const treeContextMenuVisible = ref(false)
const treeContextMenuPosition = ref({ x: 0, y: 0 })
const treeContextMenuCurrentNode = ref<any>(null)
const rightTableData = ref<any[]>([])
const rightTableLoading = ref(false)
const rightSearchForm = reactive<Record<string, any>>({})
const rightSearchFormContainerRef = ref()
const rightSearchFormRef = ref()
const rightSelectedRows = ref<any[]>([])
const rightCurrentRow = ref<any>(null)
const rightPagination = reactive({
  current: 1,
  size: 10,
  total: 0,
  sortField: '',
  sortOrder: undefined as 'ASC' | 'DESC' | undefined
})

// 计算属性
const displayColumns = computed(() => {
  if (!menuConfig.value?.columnList) return []
  return menuConfig.value.columnList.filter((col: any) => !col.isHidden)
})

const searchableColumns = computed(() => {
  if (!menuConfig.value?.columnList) return []
  return menuConfig.value.columnList.filter((col: any) => col.isSearchable)
})

// 普通查询条件（显示在主区域，自动换行）
const normalSearchColumns = computed(() => {
  if (!menuConfig.value?.columnList) return []
  return menuConfig.value.columnList.filter((col: any) => col.isSearchable && !col.isAdvancedSearch)
})

// 高级查询条件（显示在右侧展开面板）
const advancedSearchColumns = computed(() => {
  if (!menuConfig.value?.columnList) return []
  return menuConfig.value.columnList.filter((col: any) => col.isAdvancedSearch === true)
})

// 是否有任何查询条件
const hasAnySearchColumns = computed(() => {
  return menuConfig.value?.columnList?.some((col: any) => col.isSearchable) ?? false
})

// 是否有高级查询条件
const hasAdvancedSearch = computed(() => {
  return advancedSearchColumns.value.length > 0
})

// 已填写的高级查询条件数量
const filledAdvancedCount = computed(() => {
  return advancedSearchColumns.value.filter((col: any) => {
    const value = searchForm[col.field]
    return value !== null && value !== '' &&
           (!Array.isArray(value) || value.length > 0)
  }).length
})

// 是否有已填写的高级查询条件
const hasFilledAdvancedConditions = computed(() => {
  return filledAdvancedCount.value > 0
})

const editColumns = computed(() => {
  // 最高优先级：使用当前按钮配置的表单字段（适用于主表和从表）
  if (currentButton.value?.formFields && currentButton.value.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(currentButton.value.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 过滤掉隐藏的字段（不在表单中显示）
        return buttonFormFields.filter((col: any) => !col.isHidden)
      }
    } catch (e) {
      console.error('解析按钮表单字段失败:', e)
    }
  }

  // 如果正在编辑右侧从表，使用从表的列配置
  if (isEditingRightTable.value && rightTreeConfig.value?.columnList) {
    return rightTreeConfig.value.columnList.filter((col: any) => {
      if (!col.field || col.field.trim() === '') return false
      // 只根据 isHidden 判断是否显示
      return !col.isHidden
    })
  }

  // 回退：使用主表的列配置
  if (!menuConfig.value?.columnList) return []

  // 只根据 isHidden 过滤字段
  return menuConfig.value.columnList.filter((col: any) => {
    // 检查字段名是否有效
    if (!col.field || col.field.trim() === '') return false
    // 只过滤隐藏字段
    return !col.isHidden
  })
})

// 详情对话框显示的列
const viewColumns = computed(() => {
  if (!menuConfig.value?.columnList) return []
  return menuConfig.value.columnList.filter((col: any) => {
    // 过滤隐藏字段和表单隐藏字段
    return col.isHidden !== true && col.hiddenInForm !== true
  })
})

// 从表详情对话框显示的列
const detailViewColumns = computed(() => {
  const dtIndex = detailViewTableIndex.value
  if (!detailTablesConfig.value[dtIndex]?.columnList) return []
  return detailTablesConfig.value[dtIndex].columnList.filter((col: any) => {
    return col.isHidden !== true && col.hiddenInForm !== true
  })
})

const buttonBarButtons = computed(() => {
  if (!menuConfig.value?.buttonList) return []
  const buttons = menuConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ButtonBar' || btn.menuPositionCode === 'ButtonBar'
  )
  // 根据用户权限过滤按钮
  return buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    return userStore.hasButtonPermission(btn.id)
  })
})

const rowButtons = computed(() => {
  if (!menuConfig.value?.buttonList) return []
  const buttons = menuConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_Row' || btn.menuPositionCode === 'Row'
  )
  // 根据用户权限过滤按钮
  return buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    return userStore.hasButtonPermission(btn.id)
  })
})

// 右键菜单按钮
const contextMenuButtons = computed(() => {
  if (!menuConfig.value?.buttonList) return []
  const buttons = menuConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ContextMenu' || btn.menuPositionCode === 'ContextMenu'
  )
  // 根据用户权限过滤按钮
  return buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    return userStore.hasButtonPermission(btn.id)
  })
})

// 左侧树右键菜单按钮
const leftTreeContextMenuButtons = computed(() => {
  // 对于树表关联页面，左侧树是主表，按钮存储在 menuConfig.buttonList 中
  if (!menuConfig.value?.buttonList) return []

  const buttons = menuConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ContextMenu' || btn.menuPositionCode === 'ContextMenu'
  )

  // 根据用户权限过滤按钮
  return buttons.filter((btn: any) => {
    if (!btn.id) return true
    return userStore.hasButtonPermission(btn.id)
  })
})

const hasBatchOperation = computed(() => {
  // 检查 configJson 中的主表 enableCheckbox 配置（表级别配置）
  if (menuConfig.value?.enableCheckbox === 1) {
    return true
  }
  // 否则根据是否有批量操作按钮来判断
  return buttonBarButtons.value.some((btn: any) => btn.typeCode === 'ButtonType_BatchEditButton' || btn.typeCode === 'ButtonType_DeleteButton')
})

// 检查主表是否启用分页
const isMasterTablePaginationEnabled = computed(() => {
  // 默认启用分页
  return menuConfig.value?.enablePagination !== 0
})

// 从表配置
const detailTablesConfig = computed(() => {
  if (!menuConfig.value?.detailTables) return []
  return menuConfig.value.detailTables.map((dt: any) => ({
    ...dt,
    columnList: (dt.columnList || []).map((col: any) => ({
      ...col
    })),
    buttonList: (dt.buttonList || []).map((btn: any) => ({
      ...btn
    }))
  }))
})

// 树表关联页面计算属性
// 左侧树配置（从主表的 treeConfig 读取）
const leftTreeConfig = computed(() => {
  if (menuConfig.value?.pageType !== 'tree_table') return null
  // 返回树配置
  const config = {
    treeConfig: menuConfig.value.treeConfig,
    sqlText: menuConfig.value.sqlText,
    // 使用菜单名称作为树的标题
    tableLabel: menuConfig.value.pageName || '树形数据'
  }
  return config
})

// 右侧列表配置（第一个从表，索引为0）
// 树表关联页面结构：
// - 主表 (menuConfig) 有 treeConfig（左侧树）
// - detailTables[0] 是右侧数据列表（使用 dataMapping 关联左侧树）
const rightTreeConfig = computed(() => {
  if (menuConfig.value?.pageType !== 'tree_table' || !menuConfig.value?.detailTables) {
    return null
  }
  return menuConfig.value.detailTables[0] || null
})

// 树组件属性配置
// 注意：后端 TreeDataResponse 已经将标签放入 'label' 字段，所以这里固定使用 'label'
// labelField 只是后端用来从数据库字段获取标签的配置，不是前端数据结构字段
const treeProps = computed(() => {
  // 始终返回标准的 label 字段名
  return {
    children: 'children',
    label: 'label'
  }
})

// 树节点唯一标识
const treeNodeKey = computed(() => {
  return leftTreeConfig.value?.treeConfig?.valueField || 'id'
})

// 是否默认展开所有节点
const isTreeExpandAll = computed(() => {
  return leftTreeConfig.value?.treeConfig?.defaultExpandAll === true
})

// 右侧列表按钮栏按钮
const rightButtonBarButtons = computed(() => {
  // 对于树表关联页面，右侧从表应该有自己的按钮配置
  // 如果 detailTables[0].buttonList 为空，说明后端没有配置从表按钮
  if (!rightTreeConfig.value?.buttonList) return []
  const buttons = rightTreeConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ButtonBar' || btn.menuPositionCode === 'ButtonBar'
  )
  return buttons.filter((btn: any) => {
    if (!btn.id) return true
    return userStore.hasButtonPermission(btn.id)
  })
})

// 右侧列表行按钮
const rightRowButtons = computed(() => {
  // 对于树表关联页面，右侧从表应该有自己的按钮配置
  // 如果 detailTables[0].buttonList 为空，说明后端没有配置从表按钮
  if (!rightTreeConfig.value?.buttonList) return []
  const buttons = rightTreeConfig.value.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_Row' || btn.menuPositionCode === 'Row'
  )
  return buttons.filter((btn: any) => {
    if (!btn.id) return true
    return userStore.hasButtonPermission(btn.id)
  })
})

// 右侧列表是否支持批量操作
const hasRightBatchOperation = computed(() => {
  if (rightTreeConfig.value?.enableCheckbox === 1) {
    return true
  }
  return rightButtonBarButtons.value.some((btn: any) => btn.typeCode === 'ButtonType_BatchEditButton' || btn.typeCode === 'ButtonType_DeleteButton')
})

// 右侧列表显示列（过滤掉隐藏列）
const rightDisplayColumns = computed(() => {
  if (!rightTreeConfig.value?.columnList) return []
  return rightTreeConfig.value.columnList.filter((col: any) => !col.isHidden)
})

// 右侧列表可搜索列
const rightSearchableColumns = computed(() => {
  if (!rightTreeConfig.value?.columnList) return []
  return rightTreeConfig.value.columnList.filter((col: any) => col.isSearchable === true)
})

// 右侧列表普通搜索列（非高级搜索）
const rightNormalSearchColumns = computed(() => {
  return rightSearchableColumns.value.filter((col: any) => !col.isAdvancedSearch)
})

// 右侧列表高级搜索列
// const rightAdvancedSearchColumns = computed(() => {
//   return rightSearchableColumns.value.filter((col: any) => col.isAdvancedSearch === true)
// })

// 右侧列表是否有搜索列
const rightHasAnySearchColumns = computed(() => {
  return rightSearchableColumns.value.length > 0
})

// 右侧列表是否有高级搜索
// const rightHasAdvancedSearch = computed(() => {
//   return rightAdvancedSearchColumns.value.length > 0
// })

// 右侧列表是否启用分页
const isRightTablePaginationEnabled = computed(() => {
  return rightTreeConfig.value?.enablePagination !== 0
})

// 根据URL查找菜单
const findMenuByUrl = (menus: Menu[], url: string): Menu | null => {
  for (const menu of menus) {
    if (menu.url === url) return menu
    if (menu.children) {
      const found = findMenuByUrl(menu.children, url)
      if (found) return found
    }
  }
  return null
}

const findMenuById = (menus: Menu[], id: string): Menu | null => {
  for (const menu of menus) {
    // 使用 == 进行宽松比较，或者转换为字符串后比较
    if (String(menu.id) === String(id)) return menu
    if (menu.children) {
      const found = findMenuById(menu.children, id)
      if (found) return found
    }
  }
  return null
}

// 辅助函数：安全地获取 menuId
const getMenuId = (): string | undefined => {
  if (props.menuId) return props.menuId

  const paramsMenuId = route.params.menuId
  if (paramsMenuId) {
    return Array.isArray(paramsMenuId) ? paramsMenuId[0] : paramsMenuId
  }

  const queryMenuId = route.query.menuId
  if (queryMenuId) {
    if (Array.isArray(queryMenuId)) {
      return queryMenuId[0] || undefined
    }
    return queryMenuId || undefined
  }

  return undefined
}

// 获取页面配置
const getPageConfig = async () => {
  try {
    let menuId = getMenuId()

    // 如果没有menuId,根据当前路径查找菜单
    if (!menuId && userStore.menusList) {
      const currentPath = route.path
      const menu = findMenuByUrl(userStore.menusList, currentPath)
      if (menu) {
        menuId = String(menu.id)
      }
    }

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 从store获取配置（自动处理缓存和按需加载）
    const config = await userStore.getMenuConfig(menuId)

    menuConfig.value = config as any

    // 从菜单列表中获取菜单名称
    if (userStore.menusList) {
      const menu = findMenuById(userStore.menusList, menuId)
      if (menu) {
        // 将菜单的名称信息添加到配置中
        menuConfig.value.pageName = menu.pageName || ''
        // 添加 pageType（从菜单列表中获取）
        menuConfig.value.pageType = (menu as any).pageType || 'simple'
        // enableCheckbox 等表格配置已从 configJson 中读取，不需要从菜单列表中覆盖
        // 添加 i18nJson
        menuConfig.value.i18nJson = (menu as any).i18nJson || ''
      }
    }

    // 解析 i18n 配置
    if (menuConfig.value?.i18nJson) {
      try {
        menuConfig.value.i18nData = JSON.parse(menuConfig.value.i18nJson)
      } catch (e) {
        menuConfig.value.i18nData = {}
      }
    } else {
      menuConfig.value.i18nData = {}
    }

    // 根据配置更新主表分页大小
    if (menuConfig.value?.defaultPageSize) {
      pagination.size = menuConfig.value.defaultPageSize
    }

    // 初始化从表分页状态
    if (menuConfig.value?.detailTables) {
      menuConfig.value.detailTables.forEach((_dt: any, index: number) => {
        if (!detailTablePagination.value[index]) {
          initDetailTablePagination(index)
        }
      })
    }

    // 初始化搜索表单
    searchableColumns.value.forEach((col: any) => {
      if (col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime') {
        searchForm[col.field] = []  // 日期范围初始化为空数组
      } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
        searchForm[col.field] = []  // MultiSelect 初始化为空数组
      } else {
        searchForm[col.field] = ''
      }
    })

    // 树表关联页面：初始化右侧搜索表单
    if (menuConfig.value?.pageType === 'tree_table') {
      // 直接初始化，不需要 nextTick（rightSearchableColumns 是 computed，已经可用）
      rightSearchableColumns.value.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime') {
          rightSearchForm[col.field] = []
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          rightSearchForm[col.field] = []
        } else {
          rightSearchForm[col.field] = ''
        }
      })

      // 根据右侧列表配置更新分页大小
      if (rightTreeConfig.value?.defaultPageSize) {
        rightPagination.size = rightTreeConfig.value.defaultPageSize
      }
    }
  } catch (error) {
    ElMessage.error(t('message.loadDataFailed'))
  }
}

// 加载数据字典和数据源
const loadDictionaryData = async () => {
  try {
    // 收集所有需要加载字典的列
    let allColumns: any[] = []

    // 主表的列
    if (menuConfig.value?.columnList) {
      allColumns = allColumns.concat(menuConfig.value.columnList)
    }

    // 树表关联页面：右侧列表的列（detailTables[0]）
    if (menuConfig.value?.pageType === 'tree_table' && menuConfig.value?.detailTables?.[0]?.columnList) {
      allColumns = allColumns.concat(menuConfig.value.detailTables[0].columnList)
    }

    // 如果没有任何列，直接返回
    if (allColumns.length === 0) return

    // 只收集控件类型是下拉框且配置了 dataSource 的列
    const columnsWithDataSource = allColumns.filter((col: any) =>
      (col.controlTypeCode === 'ControlType_Select' ||
       col.controlTypeCode === 'ControlType_MultiSelect' ||
       col.controlTypeCode === 'ControlType_Select') && col.dataSource
    )

    // 收集需要加载的字典（只加载未缓存的）
    const dictPromises: Promise<void>[] = []
    for (const col of columnsWithDataSource) {
      // 如果已经加载过该字段的字典数据，跳过
      if (dictionary.value[col.field] && dictionary.value[col.field].length > 0) {
        continue
      }

      dictPromises.push(
        (async () => {
          try {
            const dataSource = col.dataSource
            let items: any[] = []

            // 判断数据源类型
            if (dataSource.startsWith('SQL:')) {
              // SQL查询数据源
              const sql = dataSource.substring(4)
              const response = await menuApi.queryDataSource(sql)
              // SQL查询返回 {value, label} 格式，转换为 {id, text} 格式
              const responseData = (response as any).data || response
              items = (Array.isArray(responseData) ? responseData : []).map((item: any) => ({
                id: item.value,
                text: item.label
              }))
            } else {
              // 数据字典数据源（包括 DIC:xxx 和纯ID格式）
              // 后端会自动处理 DIC: 前缀
              const response = await dictApi.getDictItemsByTypeCode(dataSource)
              const responseData = (response as any).data || response
              const dictItems: DictItem[] = Array.isArray(responseData) ? responseData : []
              // 数据字典返回 {itemValue, itemName} 格式，转换为 {id, text} 格式
              items = dictItems.map((item: DictItem) => ({
                id: item.itemValue,
                text: item.itemName
              }))
            }

            // 存储数据，统一使用 {id, text} 格式
            dictionary.value[col.field] = items
          } catch (error) {
            dictionary.value[col.field] = []
          }
        })()
      )
    }

    // 并行加载所有字典数据
    await Promise.all(dictPromises)
  } catch (error) {
    // 静默失败，不显示错误消息
  }
}

// 获取页面数据
const getPageData = async (loadDictFirst: boolean = false) => {
  loading.value = true
  try {
    let menuId = getMenuId()

    // 如果没有menuId，根据当前路径查找菜单
    if (!menuId && userStore.menusList) {
      const currentPath = route.path
      const menu = findMenuByUrl(userStore.menusList, currentPath)
      if (menu) {
        menuId = String(menu.id)
      }
    }

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      loading.value = false
      return
    }

    // 如果需要先加载字典（避免显示原始值后再显示字典标签的闪烁）
    if (loadDictFirst) {
      await loadDictionaryData()
    }

    // 构建查询参数
    const query: Record<string, string> = {}
    Object.entries(searchForm).forEach(([key, value]) => {
      // 跳过空值和空数组
      if (!value || (Array.isArray(value) && value.length === 0)) {
        return
      }

      const col = searchableColumns.value.find((c: any) => c.field === key)

      // 日期范围查询处理
      if ((col?.controlTypeCode === 'ControlType_Date' || col?.controlTypeCode === 'ControlType_DateTime') &&
          Array.isArray(value) && value.length === 2) {
        const [startDate, endDate] = value
        if (startDate && endDate) {
          query[`${key}_start`] = startDate
          query[`${key}_end`] = endDate
        } else if (startDate) {
          query[`${key}_start`] = startDate
        } else if (endDate) {
          query[`${key}_end`] = endDate
        }
      }
      // MultiSelect 类型的查询处理
      else if (col?.controlTypeCode === 'ControlType_MultiSelect' && Array.isArray(value)) {
        // 将数组转换为逗号分隔的字符串，后端可以用 IN 查询
        if (value.length > 0) {
          query[key] = `IN:${value.join(',')}`
        }
      }
      // 模糊查询
      else if (col?.isFuzzySearchable) {
        query[key] = `Fuzzy:${value}`
      } else {
        query[key] = value
      }
    })

    // 获取主表排序参数
    const sortParams = {
      sortField: menuConfig.value?.sortField || '',
      sortOrder: menuConfig.value?.sortOrder || 'ASC'
    }

    const pageData = await menuApi.queryDynamicData({
      menuId: menuId,
      pageNum: pagination.current,
      pageSize: pagination.size,
      params: query,
      sortField: sortParams.sortField,
      sortOrder: sortParams.sortOrder
    })

    // 转换数据类型：确保分页参数是数字类型（后端返回的是字符串）
    const total = Number((pageData as any).total || 0)
    const size = Number((pageData as any).size || 10)
    const current = Number((pageData as any).current || 1)

    // 转换数据:将布尔值转换为数字(处理 TINYINT(1) 被识别为布尔值的问题)
    const records = ((pageData as any).records || []).map((row: any) => {
      const convertedRow: any = {}
      Object.keys(row).forEach(key => {
        const value = row[key]
        // 如果是布尔值,转换为数字(true->1, false->0)
        if (typeof value === 'boolean') {
          convertedRow[key] = value ? 1 : 0
        } else {
          convertedRow[key] = value
        }
      })
      return convertedRow
    })

    tableData.value = records
    // 使用转换后的数字类型
    pagination.total = total
    // 同步更新当前页和每页大小（确保与后端返回的一致）
    pagination.current = current
    pagination.size = size
  } catch (error) {
    ElMessage.error(t('message.loadDataFailed'))
  } finally {
    loading.value = false
  }
}

// 获取字典数据
const getDictionaryData = (field: string) => {
  return dictionary.value[field] || []
}

// 获取字典标签
const getDictionaryLabel = (field: string, value: any) => {
  const items = getDictionaryData(field)

  // 如果值为 null、undefined 或空字符串,显示为空
  if (value === null || value === undefined || value === '') {
    return ''
  }

  // 如果字典数据未加载,返回原始值
  if (!items || items.length === 0) {
    return value
  }

  // 尝试宽松匹配（处理字符串和数字类型不一致的问题）
  const item = items.find((i: any) =>
    i.id === value ||
    String(i.id) === String(value) ||
    i.id == value
  )

  return item ? item.text : value
}

// 获取列标签
const getColumnLabel = (col: any) => {
  const locale = localeStore.locale

  // 优先使用 i18n 配置
  // 1. 主表的列配置
  if (menuConfig.value?.i18nData?.columns?.[col.field]?.label) {
    const i18nLabel = menuConfig.value.i18nData.columns[col.field].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // 2. 树表关联页面：右侧列表是从表（detailTables[0]）
  if (menuConfig.value?.pageType === 'tree_table' && menuConfig.value?.i18nData?.detailTables?.['0']?.columns?.[col.field]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables['0'].columns[col.field].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // 如果没有i18n配置，使用field名称作为fallback
  return col.field || ''
}

// 获取列标签（用于表单项）
const getColumnLabelForForm = (col: any) => {
  const label = getColumnLabel(col)
  // 如果标签为空，返回字段名作为备选
  if (!label || label.trim() === '') {
    return col.field || '未命名'
  }
  return label
}

// 获取布尔值：兼容 tinyint(1) 返回数字和 char(1) 返回字符串
const getBooleanValue = (isActive: boolean, currentValue: any) => {
  // 如果当前值是字符串类型，返回字符串的 '1' 或 '0'
  if (typeof currentValue === 'string') {
    return isActive ? '1' : '0'
  }
  // 否则返回数字的 1 或 0
  return isActive ? 1 : 0
}

// 获取按钮标签
const getButtonLabel = (btn: any) => {
  const locale = localeStore.locale

  // 优先使用 i18n 配置
  const buttonCode = btn.buttonCode || btn.typeCode

  // 1. 主表的按钮配置
  if (menuConfig.value?.i18nData?.buttons?.[buttonCode]?.label) {
    const i18nLabel = menuConfig.value.i18nData.buttons[buttonCode].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // 2. 树表关联页面：右侧列表是从表（detailTables[0]）
  if (menuConfig.value?.pageType === 'tree_table' && menuConfig.value?.i18nData?.detailTables?.['0']?.buttons?.[buttonCode]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables['0'].buttons[buttonCode].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // Fallback: 返回按钮编码
  return btn.buttonCode || btn.typeCode || '按钮'
}

// 查询
const handleSearch = () => {
  // 清空主表选中行和从表数据
  currentMasterRow.value = null
  detailTablesData.value = {}

  pagination.current = 1
  getPageData()
}

// 高级查询确定
const handleAdvancedSearchConfirm = () => {
  showAdvancedSearch.value = false
  handleSearch()
}

// 重置
const handleReset = () => {
  // 清空主表选中行和从表数据
  currentMasterRow.value = null
  detailTablesData.value = {}

  Object.keys(searchForm).forEach(key => {
    const col = searchableColumns.value.find((c: any) => c.field === key)
    // 日期类型重置为空数组
    if (col?.controlTypeCode === 'ControlType_Date' || col?.controlTypeCode === 'ControlType_DateTime') {
      searchForm[key] = []
    }
    // MultiSelect 重置为空数组
    else if (col?.controlTypeCode === 'ControlType_MultiSelect') {
      searchForm[key] = []
    }
    // 其他类型重置为空字符串
    else {
      searchForm[key] = ''
    }
  })
  pagination.current = 1
  getPageData()
}

// 分页
const handleSizeChange = (size: number) => {
  pagination.size = size
  pagination.current = 1
  getPageData()
}

const handleCurrentChange = (current: number) => {
  pagination.current = current
  getPageData()
}

// 单击行 - 用于主从表页面加载从表数据
const handleRowClick = (row: any) => {
  currentRow.value = row
  currentMasterRow.value = row

  // 如果有从表配置，加载从表数据
  if (detailTablesConfig.value.length > 0) {
    loadDetailTableData(row.id)
  }
}

// 双击行 - 打开查看详情对话框
const handleRowDblClick = (row: any) => {
  viewDialogTitle.value = `查看详情 - ${menuConfig.value.pageName || ''}`
  // 清空并填充数据
  Object.keys(viewFormData).forEach(key => delete viewFormData[key])
  Object.assign(viewFormData, convertRowDataForEdit(row))
  showViewDialog.value = true
}

// 双击树表右侧从表行 - 打开查看详情对话框
const handleRightTableRowDblClick = (row: any) => {
  // 树表关联页面的右侧表格是 detailTables[0]
  const dtIndex = 0
  detailViewTableIndex.value = dtIndex
  const detailTable = detailTablesConfig.value[dtIndex]
  detailViewDialogTitle.value = `查看详情 - ${getDetailTableLabel(detailTable, dtIndex)}`
  // 清空并填充数据
  Object.keys(detailViewFormData).forEach(key => delete detailViewFormData[key])
  Object.assign(detailViewFormData, convertRowDataForEdit(row))
  showDetailViewDialog.value = true
}

// 双击从表行 - 打开查看详情对话框
const handleDetailTableRowDblClick = (detailTable: any, row: any, dtIndex: number) => {
  detailViewTableIndex.value = dtIndex
  detailViewDialogTitle.value = `查看详情 - ${getDetailTableLabel(detailTable, dtIndex)}`
  // 清空并填充数据
  Object.keys(detailViewFormData).forEach(key => delete detailViewFormData[key])
  Object.assign(detailViewFormData, convertRowDataForEdit(row))
  showDetailViewDialog.value = true
}

// 选择行 (复选框)
const handleSelectionChange = (rows: any[]) => {
  selectedRows.value = rows
}

// 从表选择行 (复选框)
const handleDetailTableSelectionChange = (dtIndex: number, rows: any[]) => {
  detailTableSelectedRows.value[dtIndex] = rows
}

// 按钮点击
const handleButtonClick = async (btn: any) => {
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      dialogMode.value = 'add'
      dialogTitle.value = `${t('common.add')} - ${menuConfig.value.pageName || ''}`
      // 清空表单
      Object.keys(editForm).forEach(key => delete editForm[key])
      // 清空上传文件列表
      resetUploadFileLists()
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('新增按钮未配置表单字段，请先配置')
        return
      }
      // 获取所有配置的字段（包括隐藏字段），用于初始化表单数据
      let allAddFormFields: any[] = []
      try {
        allAddFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(allAddFormFields) || allAddFormFields.length === 0) {
          ElMessage.error('新增按钮表单字段配置为空，请先配置')
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error('新增按钮表单字段配置格式错误')
        return
      }
      // 初始化所有字段的默认值（包括隐藏字段和只读字段）
      allAddFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm[col.field] = []
        } else {
          editForm[col.field] = ''
        }
      })
      showEditDialog.value = true
      break

    case 'ButtonType_ExportButton':
      // 打开导出选项弹窗
      currentExportButton.value = btn
      // 如果有选中行，默认选中"选中行"模式
      if (selectedRows.value.length > 0) {
        exportForm.exportMode = 'selected'
      } else {
        exportForm.exportMode = 'current'
      }
      showExportDialog.value = true
      break

    case 'ButtonType_EditButton':
      // 按钮栏的编辑按钮：支持单选编辑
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
      // 设置当前按钮（用于获取formFields配置）
      currentButton.value = btn
      // 使用选中行打开编辑对话框
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${menuConfig.value.pageName || ''}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      // 初始化所有配置的字段
      let allColumns: any[] = []
      try {
        allColumns = JSON.parse(btn.formFields)
        if (!Array.isArray(allColumns) || allColumns.length === 0) {
          ElMessage.error('编辑按钮表单字段配置为空，请先配置')
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error('编辑按钮表单字段配置格式错误')
        return
      }
      allColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm[col.field] = []
        } else {
          editForm[col.field] = ''
        }
      })
      // 再用实际数据覆盖
      Object.assign(editForm, convertRowDataForEdit(selectedRows.value[0]))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      // 按钮栏的删除按钮：支持批量删除
      if (selectedRows.value.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${selectedRows.value.length} 条数据吗？`, t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        // 获取menuId
        let menuId = getMenuId()
        if (!menuId && userStore.menusList) {
          const currentPath = route.path
          const menu = findMenuByUrl(userStore.menusList, currentPath)
          if (menu) {
            menuId = String(menu.id)
          }
        }

        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        // 检查是否配置了API或SQL
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleButtonClick Delete] 准备批量删除，选中行数:', selectedRows.value.length)

        // 批量删除：一次性传递所有选中行的数据
        await executeButtonAction(btn, selectedRows.value, menuId)

        ElMessage.success('删除成功')
        getPageData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      await handleCustomPage(btn, selectedRows.value.length > 0 ? selectedRows.value[0] : (currentRow.value || {}))
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        // 按钮栏按钮：必须选择一行数据才能打开弹窗
        if (selectedRows.value.length === 0 && !currentRow.value) {
          ElMessage.warning('请先选择一行数据')
          return
        }
        // 按钮栏按钮：传递选中的行或当前行作为父数据
        const parentData = selectedRows.value.length > 0
          ? selectedRows.value[0]
          : currentRow.value
        await openButtonPageDialog(btn, parentData)
        return
      }
      await handleCustomPage(btn, selectedRows.value.length > 0 ? selectedRows.value[0] : currentRow.value)
      break

    case 'ButtonType_OperationButton':
      // 工具栏操作按钮：批量操作或自定义操作
      await handleOperationButtonClick(btn)
      break

    default:
      ElMessage.info(t('message.operationFailed'))
  }
}

// 处理主表自定义操作按钮点击
const handleOperationButtonClick = async (btn: any) => {
  let menuId = getMenuId()
  if (!menuId && userStore.menusList) {
    const currentPath = route.path
    const menu = findMenuByUrl(userStore.menusList, currentPath)
    if (menu) {
      menuId = String(menu.id)
    }
  }

  if (!menuId) {
    ElMessage.error(t('message.loadDataFailed'))
    return
  }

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
    if (selectedRows.value.length === 0 && !currentRow.value) {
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
    await openButtonFormDialog(btn, selectedRows.value.length > 0 ? selectedRows.value : [])
  } else {
    // 直接执行模式
    await executeDirectOperation(btn, selectedRows.value.length > 0 ? selectedRows.value : [], menuId)
  }
}

// 直接执行操作
const executeDirectOperation = async (btn: any, selectedData: any[], menuId: string) => {
  try {
    // 如果有选中数据，传递选中数据；否则传递空对象
    const dataToPass = selectedData.length > 0 ? selectedData : {}

    const result = await executeButtonAction(btn, dataToPass, menuId)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    getPageData()
  } catch (error: any) {
    ElMessage.error(error.message || t('message.operationFailed'))
  }
}

// 打开按钮表单对话框
const openButtonFormDialog = async (
  btn: any,
  selectedData: any[]
) => {
  // 检查是否配置了表单字段
  if (!btn.formFields || btn.formFields.trim() === '') {
    ElMessage.error('按钮未配置表单字段，请先配置')
    return
  }

  buttonFormDialogConfig.value = {
    button: btn,
    selectedData,
    title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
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

// 处理按钮表单提交
const handleButtonFormSubmit = async (formData: Record<string, any>) => {
  const config = buttonFormDialogConfig.value
  const { button, selectedData } = config

  try {
    // 获取 menuId
    let menuId = getMenuId()
    if (!menuId && userStore.menusList) {
      const currentPath = route.path
      const menu = findMenuByUrl(userStore.menusList, currentPath)
      if (menu) {
        menuId = String(menu.id)
      }
    }

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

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
    getPageData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

// 构建执行参数
const buildExecuteParams = (_btn: any, selectedData: any[], formData: Record<string, any>): any => {
  if (selectedData && selectedData.length > 0) {
    return {
      selectedIds: selectedData.map((row: any) => row.id),
      selectedData: selectedData,
      formData: formData
    }
  }
  return formData
}

// 处理树表右侧表格自定义操作按钮点击
const handleRightTableOperationButtonClick = async (btn: any) => {
  const menuId = getMenuId()
  if (!menuId) {
    ElMessage.error(t('message.loadDataFailed'))
    return
  }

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
    if (rightSelectedRows.value.length === 0 && !rightCurrentRow.value) {
      ElMessage.warning('请先选择数据')
      return
    }
    if (selectionMode === 'single' && rightSelectedRows.value.length > 1) {
      ElMessage.warning('此操作只能选择一条数据')
      return
    }
  }

  // 获取选中的数据
  const selectedData = rightSelectedRows.value.length > 0 ? rightSelectedRows.value : (rightCurrentRow.value ? [rightCurrentRow.value] : [])

  // 根据是否显示表单执行不同流程
  if (showForm) {
    await openRightButtonFormDialog(btn, selectedData)
  } else {
    await executeRightDirectOperation(btn, selectedData, menuId)
  }
}

// 直接执行树表右侧操作
const executeRightDirectOperation = async (btn: any, selectedData: any[], menuId: string) => {
  try {
    const dataToPass = selectedData.length > 0 ? selectedData : {}

    const result = await executeButtonAction(btn, dataToPass, menuId)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    loadRightTableData()
  } catch (error: any) {
    ElMessage.error(error.message || t('message.operationFailed'))
  }
}

// 打开树表右侧按钮表单对话框
const openRightButtonFormDialog = async (btn: any, selectedData: any[]) => {
  rightButtonFormDialogConfig.value = {
    button: btn,
    selectedData,
    title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
    submitText: btn.formSubmitText || '确定'
  }

  const formFields = btn.formFields ? JSON.parse(btn.formFields) : []

  rightButtonFormData.value = {}
  formFields.forEach((field: any) => {
    if (field.controlTypeCode === 'ControlType_Boolean' ) {
      rightButtonFormData.value[field.field] = 0
    } else if (field.controlTypeCode === 'ControlType_MultiSelect') {
      rightButtonFormData.value[field.field] = []
    } else {
      rightButtonFormData.value[field.field] = ''
    }
  })

  rightButtonFormSelectedRows.value = selectedData
  rightButtonFormDialogVisible.value = true
}

// 处理树表右侧按钮表单提交
const handleRightButtonFormSubmit = async (formData: Record<string, any>) => {
  const config = rightButtonFormDialogConfig.value
  const { button, selectedData } = config

  console.log('[SystemDataPage handleRightButtonFormSubmit] ========== 树表右侧按钮表单提交 ==========')
  console.log('[SystemDataPage handleRightButtonFormSubmit] button:', button)
  console.log('[SystemDataPage handleRightButtonFormSubmit] formData:', formData)
  console.log('[SystemDataPage handleRightButtonFormSubmit] selectedData:', selectedData)
  console.log('[SystemDataPage handleRightButtonFormSubmit] selectedTreeNode:', selectedTreeNode.value)

  try {
    const menuId = getMenuId()
    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    const executeParams = buildExecuteParams(button, selectedData, formData)
    console.log('[SystemDataPage handleRightButtonFormSubmit] executeParams:', executeParams)

    // 获取右侧从表的 dataMapping 配置（树表关联页面的右侧表格是 detailTables[0]）
    const rightTableConfig = menuConfig.value?.detailTables?.[0]
    console.log('[SystemDataPage handleRightButtonFormSubmit] rightTableConfig:', rightTableConfig)
    console.log('[SystemDataPage handleRightButtonFormSubmit] rightTableConfig.dataMapping:', rightTableConfig?.dataMapping)

    // 构建从表参数，包含 dataMapping 配置
    const detailParams = {
      detailTableIndex: 0,
      dataMapping: rightTableConfig?.dataMapping || []
    }
    console.log('[SystemDataPage handleRightButtonFormSubmit] detailParams:', detailParams)

    const result = await executeButtonAction(button, executeParams, menuId, detailParams)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    rightButtonFormDialogVisible.value = false
    loadRightTableData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

// 打开从表按钮表单对话框
const openDetailButtonFormDialog = async (detailTable: any, btn: any, selectedData: any[]) => {
  // 检查是否配置了表单字段
  if (!btn.formFields || btn.formFields.trim() === '') {
    ElMessage.error('按钮未配置表单字段，请先配置')
    return
  }

  detailButtonFormDialogConfig.value = {
    button: btn,
    selectedData,
    detailTable,
    title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
    submitText: btn.formSubmitText || '确定'
  }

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
  const { button, selectedData, detailTable } = config

  console.log('[SystemDataPage handleDetailButtonFormSubmit] ========== 从表按钮表单提交 ==========')
  console.log('[SystemDataPage handleDetailButtonFormSubmit] button:', button)
  console.log('[SystemDataPage handleDetailButtonFormSubmit] formData:', formData)
  console.log('[SystemDataPage handleDetailButtonFormSubmit] selectedData:', selectedData)
  console.log('[SystemDataPage handleDetailButtonFormSubmit] detailTable:', detailTable)
  console.log('[SystemDataPage handleDetailButtonFormSubmit] detailTable.dataMapping:', detailTable?.dataMapping)

  try {
    const menuId = getMenuId()
    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 构建执行参数：合并选中数据和表单数据
    const executeParams = buildExecuteParams(button, selectedData, formData)
    console.log('[SystemDataPage handleDetailButtonFormSubmit] executeParams:', executeParams)

    // 构建从表参数，包含 dataMapping 配置
    const detailParams = {
      detailTableIndex: currentDetailTableIndex.value,
      dataMapping: detailTable?.dataMapping || []
    }
    console.log('[SystemDataPage handleDetailButtonFormSubmit] detailParams:', detailParams)

    const result = await executeButtonAction(button, executeParams, menuId, detailParams)

    if (result && typeof result === 'object' && result.message) {
      ElMessage.success(result.message)
    } else {
      ElMessage.success('操作成功')
    }

    detailButtonFormDialogVisible.value = false
    await loadDetailTableData(currentMasterRow.value.id)
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

// 执行导出
const handleExecuteExport = async () => {
  if (!currentExportButton.value) return

  const btn = currentExportButton.value
  const exportSql = btn.url || btn.sqlText

  if (!exportSql) {
    ElMessage.error('未配置导出SQL')
    return
  }

  try {
    // 获取menuId
    let menuId = getMenuId()
    if (!menuId && userStore.menusList) {
      const currentPath = route.path
      const menu = findMenuByUrl(userStore.menusList, currentPath)
      if (menu) {
        menuId = String(menu.id)
      }
    }

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 准备导出参数
    const selectedIds = exportForm.exportMode === 'selected'
      ? selectedRows.value.map((row: any) => row.id)
      : undefined

    // 过滤空值参数
    const filteredParams: Record<string, any> = {}
    if (searchForm) {
      Object.entries(searchForm).forEach(([key, value]) => {
        // 跳过空值、空数组、null
        if (value !== null && value !== undefined && value !== '' &&
          !(Array.isArray(value) && value.length === 0) &&
          !(typeof value === 'string' && value === '[]')) {
          filteredParams[key] = value
        }
      })
    }

    // 根据导出模式选择导出方式
    // - current 和 selected 模式：使用小数据量导出（前端生成Excel）
    // - all 模式：使用大数据量导出（后端使用SXSSFWorkbook生成Excel）
    if (exportForm.exportMode === 'current' || exportForm.exportMode === 'selected') {
      await executeSmallDataExport(menuId, exportSql, filteredParams, selectedIds)
    } else {
      await executeLargeDataExport(menuId, exportSql, filteredParams, selectedIds)
    }
  } catch (error: any) {
    ElMessage.error(error.message || '导出失败')
  }
}

// 小数据量同步导出（前端生成Excel）
const executeSmallDataExport = async (menuId: string, exportSql: string, params: Record<string, any>, selectedIds?: string[]) => {
  const result = await menuApi.exportPageData({
    menuId,
    exportMode: exportForm.exportMode,
    selectedIds,
    includeDetailTables: exportForm.includeDetailTables,
    exportSql,
    params: Object.keys(params).length > 0 ? params : undefined,
    sortField: pagination.sortField,
    sortOrder: pagination.sortOrder
  })

  // 生成Excel文件
  await exportToExcel(result, exportForm.formatEnumValues)

  showExportDialog.value = false
  ElMessage.success('导出成功')
}

// 大数据量同步导出（后端使用SXSSFWorkbook生成Excel）
const executeLargeDataExport = async (menuId: string, exportSql: string, params: Record<string, any>, selectedIds?: string[]) => {
  // 显示 loading 提示
  const loadingInstance = ElLoading.service({
    lock: true,
    text: '正在导出数据，请稍候...',
    background: 'rgba(0, 0, 0, 0.7)'
  })

  try {
    // 调用后端同步导出接口（使用 SXSSFWorkbook）
    const blob = await menuApi.exportLargeData({
      menuId,
      exportMode: exportForm.exportMode,
      selectedIds,
      includeDetailTables: exportForm.includeDetailTables,
      exportSql,
      params: Object.keys(params).length > 0 ? params : undefined,
      sortField: pagination.sortField,
      sortOrder: pagination.sortOrder
    }) as any

    // 下载文件
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${menuConfig.value.pageName}_${new Date().getTime()}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    showExportDialog.value = false
    ElMessage.success('导出成功')
  } catch (error: any) {
    ElMessage.error(error.message || '导出失败')
    throw error
  } finally {
    loadingInstance.close()
  }
}

// 导出到Excel
const exportToExcel = async (data: any, formatEnum: boolean) => {
  const XLSX = await import('xlsx')

  // 创建工作簿
  const workbook = XLSX.utils.book_new()

  // 处理主表数据
  const masterSheet = createWorksheet(data.masterData, data.masterColumns, formatEnum, XLSX)
  XLSX.utils.book_append_sheet(workbook, masterSheet, data.masterTableName || '主表')

  // 处理从表数据
  if (data.detailTables && data.detailTables.length > 0) {
    for (const detailTable of data.detailTables) {
      // 将分组数据展平为表格
      const flatData: any[] = []
      for (const [, rows] of Object.entries(detailTable.data)) {
        if (Array.isArray(rows)) {
          flatData.push(...rows)
        }
      }

      if (flatData.length > 0) {
        const detailSheet = createWorksheet(flatData, detailTable.columns, formatEnum, XLSX)
        XLSX.utils.book_append_sheet(workbook, detailSheet, detailTable.displayName || detailTable.tableName)
      }
    }
  }

  // 生成文件名
  const fileName = `${data.masterTableName}_${new Date().getTime()}.xlsx`

  // 导出文件
  XLSX.writeFile(workbook, fileName)
}

// 创建工作表
const createWorksheet = (data: any[], columns: any[], formatEnum: boolean, XLSX: any) => {
  // 构建表头
  const headers = columns.map(col => col.label)
  const fields = columns.map(col => col.field)

  // 构建数据行
  const rows = data.map(row => {
    return fields.map(field => {
      let value = row[field]

      // 格式化枚举值
      if (formatEnum && value !== null && value !== undefined) {
        const column = columns.find((col: any) => col.field === field)
        if (column?.controlTypeCode === 'ControlType_Select' || column?.controlTypeCode === 'ControlType_Select') {
          // 尝试从字典数据中获取显示文本
          const dictData = getDictionaryData(field)
          const dictItem = dictData.find((item: any) => item.id === value)
          if (dictItem) {
            value = dictItem.text
          }
        }
        // 布尔值格式化
        if (typeof value === 'number' && (column?.controlTypeCode === 'ControlType_Boolean' || column?.controlTypeCode === 'ControlType_Boolean')) {
          value = value === 1 ? '是' : '否'
        }
      }

      return value ?? ''
    })
  })

  // 合并表头和数据
  const wsData = [headers, ...rows]

  // 创建工作表
  return XLSX.utils.aoa_to_sheet(wsData)
}

// 行按钮点击
const handleRowButtonClick = async (btn: any, row: any) => {
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${menuConfig.value.pageName || ''}`
      // 清空表单
      Object.keys(editForm).forEach(key => delete editForm[key])
      // 清空上传文件列表
      resetUploadFileLists()
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('编辑按钮未配置表单字段，请先配置')
        return
      }
      // 初始化所有配置的字段
      let allColumns: any[] = []
      try {
        allColumns = JSON.parse(btn.formFields)
        if (!Array.isArray(allColumns) || allColumns.length === 0) {
          ElMessage.error('编辑按钮表单字段配置为空，请先配置')
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error('编辑按钮表单字段配置格式错误')
        return
      }
      allColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          editForm[col.field] = []
        } else {
          editForm[col.field] = ''
        }
      })
      // 填充数据（转换布尔值）
      Object.assign(editForm, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_ViewButton':
      dialogMode.value = 'view'
      dialogTitle.value = `${t('common.operation')} - ${menuConfig.value.pageName || ''}`
      // 清空表单
      Object.keys(editForm).forEach(key => delete editForm[key])
      // 清空上传文件列表
      resetUploadFileLists()
      // 填充数据（转换布尔值）
      Object.assign(editForm, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      // 行操作中的删除按钮：使用选中行进行批量删除
      // 如果没有选中行，则将当前行加入选中行列表
      const rowsToDelete = selectedRows.value.length > 0 ? selectedRows.value : [row]

      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${rowsToDelete.length} 条数据吗？`, t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        // 调用删除接口 (优先API,其次SQL)
        let menuId = getMenuId()
        if (!menuId && userStore.menusList) {
          const currentPath = route.path
          const menu = findMenuByUrl(userStore.menusList, currentPath)
          if (menu) {
            menuId = String(menu.id)
          }
        }

        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        // 检查是否配置了API或SQL
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleRowButtonClick Delete] 准备批量删除，选中行数:', rowsToDelete.length)

        // 批量删除：一次性传递所有要删除的行数据
        await executeButtonAction(btn, rowsToDelete, menuId)

        ElMessage.success(t('message.deleteSuccess'))
        getPageData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, row)
        return
      }
      await handleCustomPage(btn, row)
      break

    default:
      // 自定义操作按钮
      try {
        // 调用自定义操作接口 (优先API,其次SQL)
        let menuId = getMenuId()
        if (!menuId && userStore.menusList) {
          const currentPath = route.path
          const menu = findMenuByUrl(userStore.menusList, currentPath)
          if (menu) {
            menuId = String(menu.id)
          }
        }

        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        // 检查是否配置了API或SQL
        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置操作API或SQL或存储过程')
          return
        }

        // 确定传递的数据 (单行或多行)
        let dataToPass: any = null
        if (selectedRows.value.length > 0) {
          // 多选: 传递数组
          dataToPass = selectedRows.value
        } else if (row) {
          // 单行: 传递对象
          dataToPass = row
        }
        // 如果都没有选择,传递null (使用配置的默认参数)

        // 执行自定义操作
        const result = await executeButtonAction(btn, dataToPass, menuId)

        // 根据返回结果显示消息
        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }

        getPageData()
      } catch (error: any) {
        ElMessage.error(error.message || t('message.operationFailed'))
      }
      break
  }
}

// 主表右键菜单处理
const handleTableContextMenu = (row: any, _column: any, event: MouseEvent) => {
  event.preventDefault()
  // 调试：查看按钮列表
  // 只有当有右键菜单按钮时才显示
  if (contextMenuButtons.value.length === 0) {
    return
  }
  contextMenuCurrentRow.value = row
  contextMenuPosition.value = { x: event.clientX, y: event.clientY }
  contextMenuVisible.value = true
}

// 关闭主表右键菜单
const closeContextMenu = () => {
  contextMenuVisible.value = false
  // 同时关闭所有从表右键菜单
  Object.keys(detailContextMenuVisible.value).forEach(key => {
    detailContextMenuVisible.value[Number(key)] = false
  })
}

// 主表右键菜单项点击
const handleContextMenuClick = async (btn: any) => {
  closeContextMenu()
  if (contextMenuCurrentRow.value) {
    await handleRowButtonClick(btn, contextMenuCurrentRow.value)
  }
}

// 自定义页面/对话框处理函数
const handleCustomPage = async (btn: any, row: any) => {
  // 使用 pageType 和 pageValue
  if (btn.pageType === 'component' || btn.pageType === 'url') {
    const value = btn.pageValue
    if (!value) {
      ElMessage.warning('未配置组件或路径')
      return
    }

    if (btn.pageType === 'component') {
      // 组件方式：直接显示对话框组件（推荐方式）
      // 用于系统内实现的页面，使用组件名如 RoleMenuDialog
      handleCustomDialog(value, row)
    } else {
      // 外部链接：使用弹窗 + iframe 嵌入外部页面
      // 注意：url类型仅用于外部链接（http/https开头），系统内页面请使用组件方式
      openPageInDialog(value, row, btn)
    }
    return
  }

  ElMessage.warning('请先配置页面类型和组件名/路径')
}

// 弹窗模式打开页面
const openPageInDialog = (_pageUrl: string, row: any, btn: any) => {
  currentDialogRow.value = row
  currentDialogButton.value = btn
  isFullscreen.value = false // 重置全屏状态
  showPageDialog.value = true
}

// 构建页面URL（添加查询参数）
const buildPageUrl = (pageUrl: string, row: any) => {
  if (!row) return pageUrl

  const params = new URLSearchParams()
  Object.keys(row).forEach(key => {
    if (row[key] !== null && row[key] !== undefined) {
      params.append(key, String(row[key]))
    }
  })

  const fullPath = params.toString() ? `${pageUrl}?${params.toString()}` : pageUrl

  // 如果是绝对路径（以 http 开头），直接返回
  // 注意：url类型应该仅用于外部链接（http/https开头）
  if (fullPath.startsWith('http://') || fullPath.startsWith('https://')) {
    return fullPath
  }

  // 如果已经包含 hash（如 #/xxx），直接返回
  if (fullPath.startsWith('#/')) {
    return fullPath
  }

  // 如果是 hash 路由模式，需要构建完整的 URL
  const pathWithSlash = fullPath.startsWith('/') ? fullPath : `/${fullPath}`
  return `${window.location.origin}/#${pathWithSlash}`
}

// 切换全屏
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
}

// 页面弹窗关闭回调
const handlePageDialogClose = () => {
  showPageDialog.value = false
  isFullscreen.value = false
  currentDialogRow.value = null
  currentDialogButton.value = null
  getPageData() // 刷新列表
}

// 打开弹窗页面
const openButtonPageDialog = async (btn: any, row: any) => {
  if (!btn.pageConfig) {
    ElMessage.warning('按钮未配置弹窗页面')
    return
  }

  clickedButton.value = btn
  buttonPageConfig.value = btn.pageConfig
  buttonPageParentData.value = row || {}

  // 根据配置初始化全屏状态（仅对话框类型支持）
  isButtonPageFullscreen.value = btn.pageConfig.dialogType === 'dialog' && btn.pageConfig.fullscreen === true

  // 尝试从 i18n 配置获取翻译标题
  if (menuI18nConfig.value) {
    const buttonI18n = menuI18nConfig.value.buttons?.[btn.buttonCode]
    const pageTitleI18n = buttonI18n?.dialogConfig?.pageTitle
    const translatedTitle = getI18nText(pageTitleI18n)
    buttonPageDialogTitle.value = translatedTitle || btn.pageConfig.pageTitle || '详情'
  } else {
    buttonPageDialogTitle.value = btn.pageConfig.pageTitle || '详情'
  }

  showButtonPageDialog.value = true
}

// 弹窗页面关闭
const handleButtonPageDialogClose = () => {
  showButtonPageDialog.value = false
  buttonPageConfig.value = null
  buttonPageParentData.value = null
  isButtonPageFullscreen.value = false // 重置全屏状态
  getPageData() // 刷新列表
}

// 切换按钮弹窗全屏
const toggleButtonPageFullscreen = () => {
  isButtonPageFullscreen.value = !isButtonPageFullscreen.value
}

// 处理自定义对话框
const handleCustomDialog = (dialogType: string, row: any) => {
  currentDialogRow.value = row

  switch (dialogType) {
    case 'UserRoleDialog':
      showUserRoleDialog.value = true
      break
    case 'RoleMenuDialog':
      showRoleMenuDialog.value = true
      break
    default:
      ElMessage.warning(`未知的对话框类型: ${dialogType}`)
  }
}

// 用户角色对话框成功回调
const handleUserRoleSuccess = () => {
  showUserRoleDialog.value = false
  currentDialogRow.value = null
  getPageData() // 刷新列表
}

// 角色菜单权限对话框成功回调
const handleRoleMenuSuccess = () => {
  showRoleMenuDialog.value = false
  currentDialogRow.value = null
  getPageData() // 刷新列表
}

// 保存编辑
// 取消编辑对话框
const handleCancelEditDialog = () => {
  showEditDialog.value = false
  isEditingRightTable.value = false
}

// 保存编辑
const handleSaveEdit = async () => {
  if (!editFormRef.value) return

  try {
    await editFormRef.value.validate()

    // 获取menuId
    let menuId = getMenuId()
    if (!menuId && userStore.menusList) {
      const currentPath = route.path
      const menu = findMenuByUrl(userStore.menusList, currentPath)
      if (menu) {
        menuId = String(menu.id)
      }
    }

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 获取当前按钮配置
    let currentBtn: any = null

    // 通过按钮代码判断是否是从表按钮
    const isDetailButton = currentButton.value?.buttonCode?.startsWith('btn_detail_')

    console.log('[SystemDataPage handleSaveEdit] ========== 保存编辑 ==========')
    console.log('[SystemDataPage handleSaveEdit] isEditingRightTable:', isEditingRightTable.value)
    console.log('[SystemDataPage handleSaveEdit] currentButton:', currentButton.value)
    console.log('[SystemDataPage handleSaveEdit] isDetailButton (通过按钮代码判断):', isDetailButton)

    // 如果通过按钮代码判断是从表按钮，强制设置 isEditingRightTable 为 true
    if (isDetailButton && !isEditingRightTable.value) {
      console.log('[SystemDataPage handleSaveEdit] 检测到从表按钮，强制设置 isEditingRightTable = true')
      isEditingRightTable.value = true
    }

    // 优先使用已保存的按钮配置（在点击按钮时已经设置）
    if (currentButton.value && currentButton.value.typeCode === `ButtonType_${dialogMode.value.charAt(0).toUpperCase() + dialogMode.value.slice(1)}Button`) {
      currentBtn = currentButton.value
      console.log('[SystemDataPage handleSaveEdit] 使用已保存的按钮配置')
    } else {
      console.log('[SystemDataPage handleSaveEdit] 查找按钮配置')
      // 如果没有已保存的按钮配置，则查找
      if (dialogMode.value === 'add') {
        // 新增：查找新增按钮
        if (isEditingRightTable.value) {
          // 树表关联页面右侧从表新增
          currentBtn = rightButtonBarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
          console.log('[SystemDataPage handleSaveEdit] 从右侧按钮栏查找新增按钮:', currentBtn)
        } else {
          // 主表新增
          currentBtn = buttonBarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
          console.log('[SystemDataPage handleSaveEdit] 从主表按钮栏查找新增按钮:', currentBtn)
        }
      } else if (dialogMode.value === 'edit') {
        // 编辑：查找编辑按钮（可能在行操作或右键菜单中）
        if (isEditingRightTable.value) {
          // 树表关联页面右侧从表编辑：从右侧从表的按钮配置中查找
          currentBtn = rightRowButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
        } else {
          // 主表编辑：从主表的按钮配置中查找
          currentBtn = rowButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_EditButton') ||
                        contextMenuButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
        }
      }
    }

    if (!currentBtn) {
      ElMessage.error('未找到对应的按钮配置')
      return
    }

    // 检查是否配置了API或SQL
    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error('未配置保存API或SQL')
      return
    }

    // 转换 MultiSelect 数值为逗号分隔的字符串
    const submitData = { ...editForm }
    // 根据当前编辑的是主表还是从表，使用对应的列配置
    const columnList = isEditingRightTable.value ? rightTreeConfig.value?.columnList : menuConfig.value?.columnList
    if (columnList) {
      columnList.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
          if (Array.isArray(submitData[col.field])) {
            submitData[col.field] = submitData[col.field].join(',')
          }
        }
      })
    }

    console.log('[SystemDataPage handleSaveEdit] ========== 保存编辑数据 ==========')
    console.log('[SystemDataPage handleSaveEdit] isEditingRightTable:', isEditingRightTable.value)
    console.log('[SystemDataPage handleSaveEdit] submitData 原始:', editForm)
    console.log('[SystemDataPage handleSaveEdit] submitData keys:', Object.keys(editForm))
    console.log('[SystemDataPage handleSaveEdit] submitData:', submitData)
    console.log('[SystemDataPage handleSaveEdit] submitData TECHNOLOGYZONEID:', submitData['TECHNOLOGYZONEID'])
    console.log('[SystemDataPage handleSaveEdit] selectedTreeNode:', selectedTreeNode.value)

    // 如果编辑的是右侧从表，需要传递 dataMapping 配置
    let detailParams = undefined
    if (isEditingRightTable.value && rightTreeConfig.value?.dataMapping) {
      detailParams = {
        detailTableIndex: 0,
        dataMapping: rightTreeConfig.value.dataMapping || []
      }
      console.log('[SystemDataPage handleSaveEdit] detailParams:', detailParams)
    }

    // 执行保存操作 (传表单数据和从表参数)
    const result = await executeButtonAction(currentBtn, submitData, menuId, detailParams)

    // 检查是否成功更新了数据
    console.log('保存操作返回结果:', result)
    if (result && result.total !== undefined) {
      // 将 total 转换为数字（可能是字符串类型）
      const affectedRows = typeof result.total === 'string' ? parseInt(result.total, 10) : result.total
      if (affectedRows === 0) {
        ElMessage.warning('保存成功，但没有数据被更新（可能是数据已被其他用户修改）')
      } else {
        ElMessage.success(`保存成功，已更新 ${affectedRows} 条数据`)
      }
    } else {
      ElMessage.success(t('message.saveSuccess'))
    }

    // 记录当前是否编辑从表，然后重置状态
    const wasEditingRightTable = isEditingRightTable.value
    isEditingRightTable.value = false
    showEditDialog.value = false

    // 根据编辑的是主表还是从表来刷新数据
    if (!wasEditingRightTable) {
      // 树表关联页面：刷新树数据
      if (menuConfig.value?.pageType === 'tree_table') {
        loadTreeData()
      } else {
        // 普通页面：刷新主表数据
        getPageData()
      }
    } else {
      // 编辑的是右侧从表，刷新右侧数据
      loadRightTableData()
    }
  } catch (error: any) {
    // 发生错误时也要重置状态
    isEditingRightTable.value = false
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || t('message.operationFailed'))
    }
  }
}

// 获取按钮类型
const getButtonType = (typeCode: string, colorType?: string) => {
  // 如果有自定义颜色，优先使用
  if (colorType) return colorType
  const typeMap: Record<string, string> = {
    'ButtonType_AddButton': 'primary',
    'ButtonType_EditButton': 'primary',
    'ButtonType_DeleteButton': 'danger',
    'ButtonType_ExportButton': 'success'
  }
  return typeMap[typeCode] || 'default'
}

// ==================== 按钮API调用相关函数 ====================

/**
 * 替换API参数中的模板变量
 * 支持格式:
 *   - #{fields} 替换为所有行的字段值数组（多选模式），单行时生成单元素数组
 * @param templateParams 模板参数字符串 (JSON格式)
 * @param data 数据对象 (单行或数组)
 * @returns 替换后的参数对象
 */
const replaceApiTemplateParams = (templateParams: string, data: any): any => {
  if (!templateParams || !templateParams.trim()) {
    return {}
  }

  try {
    // 解析JSON模板
    let templateStr = templateParams

    // 判断是否为数组（多选模式）
    const isArray = Array.isArray(data) && data.length > 0
    const rowData = isArray ? data[0] : data

    // 如果有有效数据，进行占位符替换
    if (rowData && typeof rowData === 'object') {
      // 先处理多选占位符 #{fields} 格式（必须在单行占位符之前处理）
      // 支持：多选时 [1,2,3]，单行时 [1]
      templateStr = templateStr.replace(/\#\{(\w+)s\}/g, (match, field) => {
        let values: any[]
        if (isArray) {
          // 多选：提取所有行的该字段值
          values = data.map((item: any) => item[field]).filter((v: any) => v !== undefined && v !== null)
        } else {
          // 单行：生成单元素数组
          const value = rowData[field]
          values = (value !== undefined && value !== null) ? [value] : []
        }
        if (values.length > 0) {
          // 返回 JSON 数组字符串
          return JSON.stringify(values)
        }
        // 无数据时保持占位符，让后续 JSON.parse 失败从而返回空对象
        return match
      })

      // 再处理单选占位符 #{field} 格式（非 #{fields} 的其他占位符）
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
    return {}
  }
}

/**
 * 执行按钮API调用
 * @param btn 按钮配置对象
 * @param data 数据 (单行、多行数组或null)
 * @returns API调用结果
 */
const executeButtonApi = async (btn: any, data: any | any[] | null) => {
  if (!btn.apiUrl) {
    throw new Error('未配置API地址')
  }

  // 准备请求参数
  let requestParams: any = {}

  // 如果配置了apiParams模板,解析并替换变量
  if (btn.apiParams && btn.apiParams.trim()) {
    requestParams = replaceApiTemplateParams(btn.apiParams, data)
  } else if (data) {
    // 没有配置模板参数时,直接使用数据
    if (Array.isArray(data)) {
      requestParams = { items: data }
    } else {
      requestParams = data
    }
  }

  // 根据请求方式发送请求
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
      // DELETE请求的参数通常在URL中或body中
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
 * 构建按钮SQL参数（合并表单数据 + 字段映射 + 固定常量）
 * 用于按钮SQL执行时，将父页面字段值或固定常量传递到SQL占位符中
 * @param formData 表单数据
 * @param detailParams 从表参数（可选），包含 dataMapping 配置
 */
const buildButtonSqlParams = (formData: any, detailParams?: any) => {
  console.log('[SystemDataPage buildButtonSqlParams] ========== 开始构建SQL参数 ==========')
  console.log('[SystemDataPage buildButtonSqlParams] formData:', formData)
  console.log('[SystemDataPage buildButtonSqlParams] detailParams:', detailParams)

  let params: Record<string, any> = {}

  // 规范化输入：行数据数组（如从表删除/批量操作传入 [row] 或多行）时，
  // 取首行作为字段来源，避免对数组展开导致 params 的 key 变成下标（0/1...）
  // 而行字段（id 等）丢失，后端 #{id} 等占位符无法替换。
  // 注意：批量删除的 ${ids} 占位符在 executeButtonAction 中基于原始 data 单独处理，不依赖此处。
  let input: any = formData
  if (Array.isArray(formData)) {
    input = formData.length > 0 ? formData[0] : {}
  }

  // 如果 formData 包含 formData 字段（来自按钮表单），则展开它
  if (input && input.formData && typeof input.formData === 'object') {
    // 表单模式：将 formData 字段展开到 params 中
    params = { ...input.formData }
    // 同时保留其他字段（如 selectedIds, selectedData）
    if (input.selectedIds) params.selectedIds = input.selectedIds
    if (input.selectedData) params.selectedData = input.selectedData
  } else {
    // 非表单模式：直接使用 formData
    params = { ...input }
  }

  console.log('[SystemDataPage buildButtonSqlParams] 展开后的 params:', params)

  // 获取父数据：优先使用树节点数据，其次使用主表行数据
  let parentData = selectedTreeNode.value
  if (!parentData) {
    parentData = currentMasterRow.value
  }
  console.log('[SystemDataPage buildButtonSqlParams] 使用的父数据:', parentData)
  console.log('[SystemDataPage buildButtonSqlParams] 父数据完整内容:', JSON.parse(JSON.stringify(parentData)))

  // 处理字段映射配置
  let mappings: any[] = []

  // 优先使用从表的 dataMapping 配置
  if (detailParams?.dataMapping && Array.isArray(detailParams.dataMapping)) {
    // 从表的 dataMapping 配置格式：{ sourceField, targetField }
    console.log('[SystemDataPage buildButtonSqlParams] 使用从表 dataMapping 配置:', JSON.parse(JSON.stringify(detailParams.dataMapping)))
    console.log('[SystemDataPage buildButtonSqlParams] dataMapping 每一项的详细信息:')
    detailParams.dataMapping.forEach((m: any, index: number) => {
      console.log(`  [${index}] sourceField: "${m.sourceField}", targetField: "${m.targetField}"`)
    })
    mappings = detailParams.dataMapping.map((m: any) => ({
      valueType: 'field',
      sourceField: m.sourceField,
      targetParam: m.targetField
    }))
  } else if (menuConfig.value?.buttonFieldMapping) {
    // 页面级的按钮字段映射配置
    try {
      mappings = typeof menuConfig.value.buttonFieldMapping === 'string'
        ? JSON.parse(menuConfig.value.buttonFieldMapping)
        : menuConfig.value.buttonFieldMapping
      console.log('[SystemDataPage buildButtonSqlParams] 使用页面级 buttonFieldMapping 配置:', mappings)
    } catch {
      mappings = []
    }
  } else {
    console.log('[SystemDataPage buildButtonSqlParams] 没有找到字段映射配置')
  }

  console.log('[SystemDataPage buildButtonSqlParams] 最终使用的 mappings:', JSON.parse(JSON.stringify(mappings)))

  // 检查是否是从表操作，如果是，添加主键字段的占位符
  if (detailParams?.detailTableIndex !== undefined) {
    // 获取从表的列配置，找到主键字段
    const detailTable = menuConfig.value?.detailTables?.[detailParams.detailTableIndex]
    if (detailTable?.columnList) {
      const primaryKeyColumn = detailTable.columnList.find((col: any) => col.isPrimaryKey === true)
      if (primaryKeyColumn && params[primaryKeyColumn.field] === undefined) {
        console.log(`[SystemDataPage buildButtonSqlParams] 检测到从表操作，添加主键字段占位符: ${primaryKeyColumn.field}`)
        params[primaryKeyColumn.field] = '' // 空字符串，让后端生成雪花ID
      }
    }
  }

  // 应用字段映射
  mappings.forEach((mapping: any) => {
    if (mapping.valueType === 'constant' && mapping.constantValue) {
      // 固定常量值
      console.log(`[SystemDataPage buildButtonSqlParams] 设置常量: ${mapping.targetParam} = ${mapping.constantValue}`)
      params[mapping.targetParam] = mapping.constantValue
    } else if (mapping.valueType === 'field' && mapping.sourceField) {
      // 从父页面获取字段值（映射字段始终使用父数据的值，会覆盖表单中的值）
      let sourceValue = parentData?.[mapping.sourceField]

      // 如果直接在父数据中找不到，尝试从父数据的 data 属性中获取（树节点结构）
      if (sourceValue === undefined && parentData?.data) {
        sourceValue = parentData.data[mapping.sourceField]
        console.log(`[SystemDataPage buildButtonSqlParams] 尝试从 parentData.data 获取字段: ${mapping.sourceField} = ${sourceValue}`)
      }

      // 不区分大小写匹配
      if (sourceValue === undefined && parentData) {
        const keyLower = mapping.sourceField.toLowerCase()
        // 先在父数据的第一层查找
        let matchedKey = Object.keys(parentData).find(
          k => k.toLowerCase() === keyLower
        )
        if (matchedKey) {
          sourceValue = parentData[matchedKey]
        }
        // 如果在父数据中找不到，尝试在 data 属性中查找
        if (sourceValue === undefined && parentData.data) {
          matchedKey = Object.keys(parentData.data).find(
            k => k.toLowerCase() === keyLower
          )
          if (matchedKey) {
            sourceValue = parentData.data[matchedKey]
            console.log(`[SystemDataPage buildButtonSqlParams] 不区分大小写匹配成功: ${matchedKey} -> ${mapping.sourceField} = ${sourceValue}`)
          }
        }
      }

      if (sourceValue !== undefined && sourceValue !== null) {
        console.log(`[SystemDataPage buildButtonSqlParams] 映射字段成功: ${mapping.sourceField} -> ${mapping.targetParam} = ${sourceValue}`)
        params[mapping.targetParam] = sourceValue
      } else {
        console.log(`[SystemDataPage buildButtonSqlParams] 映射字段失败: ${mapping.sourceField} -> ${mapping.targetParam}, 源值不存在`)
        console.log(`[SystemDataPage buildButtonSqlParams] 可用的字段:`, Object.keys(parentData || {}), parentData?.data ? Object.keys(parentData.data) : [])
      }
    }
  })

  console.log('[SystemDataPage buildButtonSqlParams] 最终 params:', params)
  console.log('[SystemDataPage buildButtonSqlParams] ========== 构建SQL参数结束 ==========')

  return params
}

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
 * 执行按钮操作 (优先API,其次SQL/存储过程)
 * @param btn 按钮配置
 * @param data 数据 (单行、多行数组或null)
 * @param menuId 菜单ID (SQL执行时需要)
 * @param action 操作类型 (add/edit/delete/custom) - 用于雪花ID生成，或从表参数对象 {detailTableIndex, dataMapping}
 */
const executeButtonAction = async (btn: any, data: any | any[] | null, menuId?: string, action?: string | any) => {
  console.log('[SystemDataPage executeButtonAction] ========== 执行按钮操作 ==========')
  console.log('[SystemDataPage executeButtonAction] btn:', btn)
  console.log('[SystemDataPage executeButtonAction] data:', data)
  console.log('[SystemDataPage executeButtonAction] menuId:', menuId)
  console.log('[SystemDataPage executeButtonAction] action:', action)
  console.log('[SystemDataPage executeButtonAction] action type:', typeof action)

  // 优先级: API > SQL/存储过程
  if (hasButtonApi(btn)) {
    // 执行API调用
    return await executeButtonApi(btn, data)
  } else if (hasButtonSql(btn) || hasButtonStoredProcedure(btn)) {
    // 如果是存储过程配置，构建CALL语句
    let sql = btn.sqlText || btn.url
    if (hasButtonStoredProcedure(btn)) {
      sql = buildProcedureCallSql(btn, data)
    }

    // 如果 action 是对象（从表参数），先提取出来，使用默认 'custom' 来推导 sqlAction
    let detailParams: any = null
    let actionType = action

    if (action && typeof action === 'object') {
      detailParams = action
      actionType = 'custom'
      console.log('[SystemDataPage executeButtonAction] 检测到从表参数对象，提取 detailParams:', detailParams)
    }

    // 确定操作类型：优先使用传入的action，否则根据按钮类型判断
    let sqlAction = actionType || 'custom'
    if (sqlAction === 'custom') {
      // 如果没有明确指定action，根据按钮类型判断
      if (btn.typeCode === 'ButtonType_AddButton') {
        sqlAction = 'add'
      } else if (btn.typeCode === 'ButtonType_EditButton') {
        sqlAction = 'edit'
      } else if (btn.typeCode === 'ButtonType_DeleteButton') {
        sqlAction = 'delete'
      }
    }

    console.log('[SystemDataPage executeButtonAction] sqlAction:', sqlAction)
    console.log('[SystemDataPage executeButtonAction] 原始 SQL:', sql)
    console.log('[SystemDataPage executeButtonAction] data:', data)
    console.log('[SystemDataPage executeButtonAction] data 类型:', Array.isArray(data) ? 'array' : typeof data)

    // 构建包含字段映射的完整参数（传递从表参数以便使用 dataMapping）
    const finalParams = buildButtonSqlParams(data || {}, detailParams)

    // 替换 SQL 中的 ${ids} 占位符
    let processedSql = sql
    if (sql && sql.includes('${ids}')) {
      let ids: any[] = []

      if (data && typeof data === 'object' && data._batch && data.ids) {
        // ButtonPageContent 格式的批量操作: { id: ['id1', 'id2'], _batch: true }
        console.log('[SystemDataPage executeButtonAction] 检测到批量操作格式 (ButtonPageContent)')
        ids = Array.isArray(data.ids) ? data.ids : [data.ids]
      } else if (Array.isArray(data)) {
        // 批量操作：data 是数组，提取所有行的主键
        console.log('[SystemDataPage executeButtonAction] 批量操作：从数组中提取主键')
        const primaryKeyField = Object.keys(data[0]).find(key => {
          // 尝试找到主键字段（通常以 'ID' 或 'id' 结尾）
          return key.toUpperCase().endsWith('ID') || key === 'id'
        })
        if (primaryKeyField) {
          ids = data.map(row => row[primaryKeyField])
          console.log(`[SystemDataPage executeButtonAction] 找到主键字段: ${primaryKeyField}, 提取 ${ids.length} 个ID`)
        } else {
          console.warn('[SystemDataPage executeButtonAction] 警告: 无法找到主键字段')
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
        console.log('[SystemDataPage executeButtonAction] 替换 ${ids} 为:', idsString)
      } else {
        console.warn('[SystemDataPage executeButtonAction] 警告: SQL 中包含 ${ids} 占位符，但没有找到 ids 数据')
      }
    }

    // 从表新增：根据 dataMapping 自动补全 INSERT 中缺失的关联字段。
    // 低代码配置的从表 INSERT SQL 经常遗漏外键字段（如 order_id），而该字段在数据库是 NOT NULL 无默认值，
    // 导致即使前端通过 dataMapping 把主表关联值放进 params，SQL 不引用该占位符也会报错。
    // 这里在提交前扫描 INSERT 语句，将 dataMapping 中未出现的 targetField 自动追加到字段列表与 VALUES 列表。
    if (detailParams?.dataMapping && Array.isArray(detailParams.dataMapping)
        && detailParams.dataMapping.length > 0
        && /^\s*INSERT\s+INTO/i.test(processedSql)) {
      detailParams.dataMapping.forEach((mapping: any) => {
        const targetField = mapping.targetField
        if (!targetField) return
        // SQL 中既没有该字段名、也没有对应占位符时才补全（避免重复）
        const placeholder = `#{${targetField}}`
        const fieldAlreadyInSql = new RegExp(`\\b${targetField.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i').test(processedSql)
        if (fieldAlreadyInSql || processedSql.includes(placeholder)) return

        // 匹配 INSERT INTO ... (字段列表) ... VALUES (值列表)
        // 分别向两个字段列表末尾追加（去掉末尾的右括号再补回）
        const insertMatch = processedSql.match(/^(\s*INSERT\s+INTO\s+\S+\s*)\(([^)]*)\)([\s\S]*?VALUES\s*)\(([^)]*)\)([\s\S]*)$/i)
        if (insertMatch) {
          const [, prefix, colList, middle, valList, suffix] = insertMatch
          processedSql = `${prefix}(${colList}, ${targetField})${middle}(${valList}, ${placeholder})${suffix}`
          console.log(`[SystemDataPage executeButtonAction] 自动补全从表 INSERT 关联字段: ${targetField}`)
        }
      })
    }

    console.log('[SystemDataPage executeButtonAction] 处理后的 SQL:', processedSql)

    const requestParams = {
      menuId: menuId || '',
      pageNum: 1,
      pageSize: 1,
      params: {
        ...finalParams,
        _action: sqlAction,
        _sql: processedSql
      }
    } as DynamicQueryParams

    // 如果是存储过程配置类型，添加存储过程相关参数
    if (btn.buttonConfigType === 'procedure') {
      if (!requestParams.params) requestParams.params = {}
      requestParams.params._buttonConfigType = 'procedure'
      requestParams.params._procedureName = btn.procedureName
      requestParams.params._procedureParams = btn.procedureParams || '[]'
      requestParams.params._procedureReturnType = btn.procedureReturnType || 'resultSet'
    }

    return await menuApi.queryDynamicData(requestParams)
  } else {
    throw new Error('按钮未配置SQL或API或存储过程')
  }
}

// 转换行数据为编辑表单数据格式（处理布尔值转换和类型匹配）
const convertRowDataForEdit = (row: any) => {
  const converted: any = {}

  if (!menuConfig.value?.columnList) return row

  menuConfig.value.columnList.forEach((col: any) => {
    const value = row[col.field]

    // 主键字段：确保作为字符串处理，避免JavaScript大整数精度丢失
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }

    // 密码框类型：在编辑模式下清空密码值，让用户重新输入或不修改
    if (col.controlTypeCode === 'ControlType_Password') {
      converted[col.field] = ''
      return
    }

    // 文件上传和图片上传类型：直接使用URL值，初始化文件列表
    if (col.controlTypeCode === 'ControlType_FileUpload' || col.controlTypeCode === 'ControlType_ImageUpload') {
      converted[col.field] = value || ''
      if (value) {
        uploadFileLists[col.field] = [{
          name: getFileNameFromUrl(value),
          url: value
        }]
      }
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
    // 下拉框类型：将值转换为字符串，与字典的 itemValue 类型保持一致
    else if ((col.controlTypeCode === 'ControlType_Select' ) && col.dataSource) {
      // 转换为字符串，确保与字典的 id (itemValue) 类型匹配
      converted[col.field] = value != null ? String(value) : value
    }
    // 多选下拉框类型：将逗号分隔的字符串转换为数组
    else if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        // 将逗号分隔的字符串转换为数组，去除空格
        converted[col.field] = value.split(',').map(v => v.trim()).filter(v => v !== '')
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

// ========== 文件上传相关处理函数 ==========

// 从URL提取文件名
const getFileNameFromUrl = (url: string) => {
  if (!url) return ''
  const parts = url.split('/')
  return parts[parts.length - 1]
}

// 获取字段对应的文件列表
const getFileList = (field: string) => {
  return uploadFileLists[field] || []
}

// 获取字段对应的图片文件列表
const getImageFileList = (field: string) => {
  const list = uploadFileLists[field] || []
  // 如果是已有URL（编辑模式），转换为 el-upload 需要的格式
  if (editForm[field] && !list.find(f => f.url === editForm[field])) {
    return [{ name: getFileNameFromUrl(editForm[field]), url: editForm[field] }]
  }
  return list
}

// 从表文件列表
const getDetailFileList = (field: string) => {
  const list = uploadFileLists[`detail_${field}`] || []
  if (detailEditForm[field] && !list.find(f => f.url === detailEditForm[field])) {
    return [{ name: getFileNameFromUrl(detailEditForm[field]), url: detailEditForm[field] }]
  }
  return list
}

// 从表图片文件列表
const getDetailImageFileList = (field: string) => {
  const list = uploadFileLists[`detail_${field}`] || []
  if (detailEditForm[field] && !list.find(f => f.url === detailEditForm[field])) {
    return [{ name: getFileNameFromUrl(detailEditForm[field]), url: detailEditForm[field] }]
  }
  return list
}

// 文件验证
const validateFile = (file: any, type: 'file' | 'image') => {
  if (type === 'image') {
    const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
    if (!allowedTypes.includes(file.raw?.type)) {
      return { valid: false, message: '只支持 JPG、PNG、GIF、WEBP 格式的图片' }
    }
    const maxSize = 5 * 1024 * 1024
    if (file.raw?.size > maxSize) {
      return { valid: false, message: '图片大小不能超过 5MB' }
    }
  } else {
    // 通用文件验证
    const maxSize = 10 * 1024 * 1024
    if (file.raw?.size > maxSize) {
      return { valid: false, message: '文件大小不能超过 10MB' }
    }
  }
  return { valid: true }
}

// 处理主表文件选择
const handleFileChange = async (field: string, uploadFile: any) => {
  if (!uploadFile.raw) return

  // 验证文件
  const validation = validateFile(uploadFile, 'file')
  if (!validation.valid) {
    ElMessage.error(validation.message)
    return
  }

  // 自动上传
  try {
    uploadProgress[field] = 0
    const response = await uploadGeneralFile(uploadFile.raw, 'documents', (percent) => {
      uploadProgress[field] = percent
    })

    // 更新表单值为URL
    editForm[field] = response.url

    // 更新文件列表
    uploadFileLists[field] = [{
      name: response.filename,
      url: response.url
    }]

    ElMessage.success('文件上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '文件上传失败')
  }
}

// 处理主表图片选择
const handleImageChange = async (field: string, uploadFile: any) => {
  if (!uploadFile.raw) return

  // 验证图片
  const validation = validateFile(uploadFile, 'image')
  if (!validation.valid) {
    ElMessage.error(validation.message)
    return
  }

  // 自动上传
  try {
    uploadProgress[field] = 0
    const response = await uploadGeneralImage(uploadFile.raw, (percent) => {
      uploadProgress[field] = percent
    })

    // 更新表单值为URL
    editForm[field] = response.url

    // 更新文件列表
    uploadFileLists[field] = [{
      name: response.filename,
      url: response.url
    }]

    ElMessage.success('图片上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '图片上传失败')
  }
}

// 处理主表文件移除
const handleFileRemove = (field: string, file: any) => {
  uploadFileLists[field] = uploadFileLists[field].filter(f => f.uid !== file.uid)
  editForm[field] = ''
}

// 处理主表图片移除
const handleImageRemove = (field: string, file: any) => {
  uploadFileLists[field] = uploadFileLists[field].filter(f => f.uid !== file.uid)
  editForm[field] = ''
}

// 处理从表文件选择
const handleDetailFileChange = async (field: string, uploadFile: any) => {
  if (!uploadFile.raw) return

  const validation = validateFile(uploadFile, 'file')
  if (!validation.valid) {
    ElMessage.error(validation.message)
    return
  }

  try {
    const listKey = `detail_${field}`
    const response = await uploadGeneralFile(uploadFile.raw, 'documents')
    detailEditForm[field] = response.url
    uploadFileLists[listKey] = [{
      name: response.filename,
      url: response.url
    }]
    ElMessage.success('文件上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '文件上传失败')
  }
}

// 处理从表图片选择
const handleDetailImageChange = async (field: string, uploadFile: any) => {
  if (!uploadFile.raw) return

  const validation = validateFile(uploadFile, 'image')
  if (!validation.valid) {
    ElMessage.error(validation.message)
    return
  }

  try {
    const listKey = `detail_${field}`
    const response = await uploadGeneralImage(uploadFile.raw)
    detailEditForm[field] = response.url
    uploadFileLists[listKey] = [{
      name: response.filename,
      url: response.url
    }]
    ElMessage.success('图片上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '图片上传失败')
  }
}

// 处理从表文件移除
const handleDetailFileRemove = (field: string, file: any) => {
  const listKey = `detail_${field}`
  uploadFileLists[listKey] = uploadFileLists[listKey].filter(f => f.uid !== file.uid)
  detailEditForm[field] = ''
}

// 处理从表图片移除
const handleDetailImageRemove = (field: string, file: any) => {
  const listKey = `detail_${field}`
  uploadFileLists[listKey] = uploadFileLists[listKey].filter(f => f.uid !== file.uid)
  detailEditForm[field] = ''
}

// 清空上传文件列表
const resetUploadFileLists = () => {
  Object.keys(uploadFileLists).forEach(key => {
    delete uploadFileLists[key]
  })
}

// 文件下载
const downloadFile = (url: string) => {
  if (!url) return
  window.open(url, '_blank')
}

// 确保行数据中的主键字段为字符串（用于删除等操作）
const ensurePrimaryKeyAsString = (row: any) => {
  if (!menuConfig.value?.columnList) return row

  const result = { ...row }
  menuConfig.value.columnList.forEach((col: any) => {
    if (col.isPrimaryKey === true && row[col.field] != null) {
      result[col.field] = String(row[col.field])
    }
  })

  return result
}

// 监听 menuId 变化，重新加载数据
watch(() => props.menuId, (newMenuId) => {
  if (newMenuId && isInitialized.value) {
    // 重置状态
    tableData.value = []
    menuConfig.value = null
    pagination.current = 1
    Object.keys(searchForm).forEach(key => delete searchForm[key])

    // 重新加载（传入 true 确保字典先加载）
    getPageConfig().then(() => {
      getPageData(true)
    })
  }
})

// ========== 从表相关函数 ==========

// 获取从表显示列
const getDetailTableDisplayColumns = (detailTable: any) => {
  // 如果有配置列，使用配置的列
  if (detailTable.columnList && detailTable.columnList.length > 0) {
    return detailTable.columnList.filter((col: any) => !col.isHidden)
  }

  // 如果没有配置列，从自动生成的列配置中获取
  const detailTableIndex = detailTablesConfig.value.indexOf(detailTable)
  if (detailTableAutoColumns.value[detailTableIndex]) {
    return detailTableAutoColumns.value[detailTableIndex]
  }

  return []
}

// 获取从表列标签
const getDetailTableColumnLabel = (col: any, detailTableIndex?: number) => {
  const locale = localeStore.locale

  // 优先使用 i18n 配置
  if (detailTableIndex !== undefined && menuConfig.value?.i18nData?.detailTables?.[detailTableIndex]?.columns?.[col.field]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables[detailTableIndex].columns[col.field].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // Fallback: 返回字段名
  return col.field || ''
}

// 获取从表数据
const getDetailTableData = (detailTable: any) => {
  // 返回当前从表的数据
  return detailTablesData.value[detailTablesConfig.value.indexOf(detailTable)] || []
}

// 获取从表按钮栏按钮
const getDetailTableButtonBarButtons = (detailTable: any) => {
  if (!detailTable.buttonList) return []
  const buttons = detailTable.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ButtonBar' || btn.menuPositionCode === 'ButtonBar'
  )
  // 根据用户权限过滤按钮
  const filtered = buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    const hasPermission = userStore.hasButtonPermission(btn.id)
    return hasPermission
  })
  return filtered
}

// 获取从表行按钮
const getDetailTableRowButtons = (detailTable: any) => {
  if (!detailTable.buttonList) return []
  const buttons = detailTable.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_Row' || btn.menuPositionCode === 'Row'
  )
  // 根据用户权限过滤按钮
  const filtered = buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    return userStore.hasButtonPermission(btn.id)
  })
  return filtered
}

// 获取从表右键菜单按钮
const getDetailTableContextMenuButtons = (detailTable: any) => {
  if (!detailTable.buttonList) return []
  const buttons = detailTable.buttonList.filter((btn: any) =>
    btn.menuPositionCode === 'MenuPosition_ContextMenu' || btn.menuPositionCode === 'ContextMenu'
  )
  // 根据用户权限过滤按钮
  return buttons.filter((btn: any) => {
    if (!btn.id) return true // 如果没有按钮ID，默认显示（向后兼容）
    return userStore.hasButtonPermission(btn.id)
  })
}

// 获取从表按钮标签
const getDetailTableButtonLabel = (btn: any, detailTableIndex: number) => {
  const locale = localeStore.locale
  const buttonCode = btn.buttonCode || btn.typeCode

  // 优先使用 i18n 配置
  if (menuConfig.value?.i18nData?.detailTables?.[detailTableIndex]?.buttons?.[buttonCode]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables[detailTableIndex].buttons[buttonCode].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // Fallback: 返回按钮编码
  return btn.buttonCode || btn.typeCode || '按钮'
}

// 获取从表名称
const getDetailTableLabel = (detailTable: any, detailTableIndex: number) => {
  const locale = localeStore.locale

  // 优先使用 i18n 配置
  if (menuConfig.value?.i18nData?.detailTables?.[detailTableIndex]?.tableLabel) {
    const i18nLabel = menuConfig.value.i18nData.detailTables[detailTableIndex].tableLabel
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  // Fallback 到原有逻辑
  return detailTable.tableLabel || `从表${Number(detailTableIndex) + 1}`
}

// 从表辅助函数
// 转换从表行数据用于编辑
const convertDetailRowDataForEdit = (row: any, detailTable: any) => {
  const converted: any = {}
  if (!detailTable.columnList) return row

  detailTable.columnList.forEach((col: any) => {
    const value = row[col.field]
    if (col.isPrimaryKey === true) {
      converted[col.field] = value != null ? String(value) : value
      return
    }
    if (col.controlTypeCode === 'ControlType_Boolean' ) {
      converted[col.field] = (value === true || value === 'true' || value === 1 || value === '1') ? 1 : 0
    } else if ((col.controlTypeCode === 'ControlType_Select' ) && col.dataSource) {
      converted[col.field] = value != null ? String(value) : value
    } else if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
      if (value && typeof value === 'string' && value.trim() !== '') {
        converted[col.field] = value.split(',').map(v => v.trim()).filter(v => v !== '')
      } else {
        converted[col.field] = []
      }
    } else {
      converted[col.field] = value
    }
  })

  Object.keys(row).forEach(key => {
    if (!(key in converted)) {
      converted[key] = row[key]
    }
  })

  return converted
}

// 确保从表主键为字符串
const ensureDetailPrimaryKeyAsString = (row: any, detailTable: any) => {
  if (!detailTable.columnList) return row

  const result = { ...row }
  detailTable.columnList.forEach((col: any) => {
    if (col.isPrimaryKey === true && row[col.field] != null) {
      result[col.field] = String(row[col.field])
    }
  })

  return result
}

// 获取当前编辑的从表列配置（改为计算属性以支持响应式更新）
const getCurrentDetailTableColumns = computed(() => {
  if (currentDetailTableIndex.value < 0) {
    return []
  }
  const detailTable = detailTablesConfig.value[currentDetailTableIndex.value]

  // 优先使用当前按钮配置的表单字段
  if (currentButton.value?.formFields && currentButton.value.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(currentButton.value.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 过滤掉隐藏的字段
        return buttonFormFields.filter((col: any) => !col.isHidden)
      }
    } catch (e) {
      console.error('解析按钮表单字段失败:', e)
    }
  }

  // 回退：使用从表的列配置
  const columns = (detailTable?.columnList || [])

  // 只根据 isHidden 过滤字段
  return columns.filter((col: any) => {
    if (!col || !col.field) {
      return false
    }
    // 只过滤隐藏字段
    return !col.isHidden
  })
})

// 从表导出
const handleDetailTableExport = async (detailTable: any, dtIndex: number, btn: any) => {
  const exportSql = btn.url || btn.sqlText
  if (!exportSql) {
    ElMessage.error('未配置导出SQL')
    return
  }

  try {
    const menuId = getMenuId()
    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 构建父页面数据（用于 dataMapping 多字段关联）
    const buildParentData = (row: any, dataMapping: any[]) => {
      if (!dataMapping || dataMapping.length === 0) return undefined
      const parentData: Record<string, any> = {}
      dataMapping.forEach((mapping: any) => {
        // 支持从行数据直接获取，或从 data 属性获取（树节点结构）
        let value = row[mapping.sourceField]
        if (value === undefined && row.data) {
          value = row.data[mapping.sourceField]
        }
        parentData[mapping.sourceField] = value
      })
      return parentData
    }

    const result = await menuApi.queryDynamicData({
      menuId: menuId,
      detailTableIndex: dtIndex,
      // 使用 parentData 传递主表数据，支持多字段关联
      parentData: buildParentData(currentMasterRow.value, detailTable.dataMapping),
      pageNum: 1,
      pageSize: 10000,
      params: { _action: 'export', _sql: exportSql }
    })

    const data = (result as any).records || []
    if (data.length === 0) {
      ElMessage.warning('没有数据可导出')
      return
    }

    // 生成CSV并下载
    const columns = getDetailTableDisplayColumns(detailTable)
    const headers = columns.map((col: any) => getDetailTableColumnLabel(col, dtIndex))
    const fields = columns.map((col: any) => col.field)

    let csvContent = headers.join(',') + '\n'
    data.forEach((row: any) => {
      const rowContent = fields.map((field: string) => {
        const value = row[field]
        if (value && typeof value === 'string' && (value.includes(',') || value.includes('"'))) {
          return `"${value.replace(/"/g, '""')}"`
        }
        return value || ''
      })
      csvContent += rowContent.join(',') + '\n'
    })

    const blob = new Blob(['\ufeff' + csvContent], { type: 'text/csv;charset=utf-8;' })
    const link = document.createElement('a')
    const url = URL.createObjectURL(blob)
    link.setAttribute('href', url)
    link.setAttribute('download', `${getDetailTableLabel(detailTable, dtIndex)}_${new Date().getTime()}.csv`)
    link.style.visibility = 'hidden'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
  } catch (error: any) {
    ElMessage.error(error.message || '导出失败')
  }
}

// 保存从表编辑
const handleSaveDetailEdit = async () => {
  if (!detailEditFormRef.value) return

  try {
    await detailEditFormRef.value.validate()

    const menuId = getMenuId()
    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    const dtIndex = currentDetailTableIndex.value
    if (dtIndex < 0 || dtIndex >= detailTablesConfig.value.length) {
      ElMessage.error('从表索引无效')
      return
    }

    const detailTable = detailTablesConfig.value[dtIndex]
    let currentBtn: any = null

    if (detailDialogMode.value === 'add') {
      // 从按钮栏或右键菜单中查找新增按钮
      const addButton = detailTable.buttonList?.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
      if (addButton && (!addButton.id || userStore.hasButtonPermission(addButton.id))) {
        currentBtn = addButton
      }
    } else if (detailDialogMode.value === 'edit') {
      // 从行操作或右键菜单中查找编辑按钮
      const editButton = detailTable.buttonList?.find((btn: any) => btn.typeCode === 'ButtonType_EditButton')
      if (editButton && (!editButton.id || userStore.hasButtonPermission(editButton.id))) {
        currentBtn = editButton
      }
    }

    if (!currentBtn) {
      ElMessage.error('未找到对应的按钮配置')
      return
    }

    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error('未配置保存API或SQL')
      return
    }

    // 转换 MultiSelect 数值
    const submitData = { ...detailEditForm }
    if (detailTable.columnList) {
      detailTable.columnList.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource) {
          if (Array.isArray(submitData[col.field])) {
            submitData[col.field] = submitData[col.field].join(',')
          }
        }
      })
    }

    // 提交前校验：数字类型字段（ControlType_Number）不能为空，否则后端会把空字符串绑给
    // decimal/int 列导致 "Incorrect decimal value: ''" 报错。这里在提交前拦截并提示用户。
    if (detailTable.columnList) {
      for (const col of detailTable.columnList) {
        if (col.controlTypeCode !== 'ControlType_Number') continue
        // 跳过隐藏字段（隐藏的数字字段通常由系统自动处理，如雪花ID等不在此列）
        if (col.isHidden || col.hiddenInForm) continue
        const val = submitData[col.field]
        const isEmpty = val === '' || val === null || val === undefined
        if (isEmpty) {
          const fieldLabel = getDetailTableColumnLabel(col, dtIndex)
          ElMessage.warning(`${fieldLabel} 不能为空，请填写数字`)
          return
        }
      }
    }

    // 传递从表参数（含 dataMapping），供 executeButtonAction / buildButtonSqlParams
    // 自动补全 INSERT 中缺失的关联字段（如 order_id），避免后端收到参数但 SQL 未引用导致
    // NOT NULL 字段无默认值报错。
    const detailParams = {
      detailTableIndex: dtIndex,
      dataMapping: detailTable.dataMapping || []
    }
    await executeButtonAction(currentBtn, submitData, menuId, detailParams)

    ElMessage.success(t('message.saveSuccess'))
    detailEditDialogVisible.value = false
    await loadDetailTableData(currentMasterRow.value.id)
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || t('message.operationFailed'))
    }
  }
}

// 从表表单验证规则
const detailFormRules = computed(() => {
  const columns = getCurrentDetailTableColumns.value
  const rules: Record<string, any> = {}

  columns.forEach((col: any) => {
    if (col.required) {
      rules[col.field] = [
        { required: true, message: `${getDetailTableColumnLabel(col, currentDetailTableIndex.value)}不能为空`, trigger: 'blur' }
      ]
    }
  })

  return rules
})

// 从表按钮栏按钮点击
const handleDetailTableButtonClick = async (detailTable: any, btn: any, dtIndex: number) => {
  currentDetailTableIndex.value = dtIndex
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      detailDialogMode.value = 'add'
      detailDialogTitle.value = `${t('common.add')} - ${getDetailTableLabel(detailTable, dtIndex)}`
      // 清空表单
      Object.keys(detailEditForm).forEach(key => delete detailEditForm[key])

      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('新增按钮未配置表单字段，请先配置')
        return
      }
      // 获取所有配置的字段（包括隐藏字段），用于初始化表单数据
      let allDetailAddFormFields: any[] = []
      try {
        allDetailAddFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(allDetailAddFormFields) || allDetailAddFormFields.length === 0) {
          ElMessage.error('新增按钮表单字段配置为空，请先配置')
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error('新增按钮表单字段配置格式错误')
        return
      }

      // 初始化所有字段的默认值（包括隐藏字段和只读字段）
      allDetailAddFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          detailEditForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          detailEditForm[col.field] = []
        } else {
          detailEditForm[col.field] = ''
        }
      })

      // 自动填充 dataMapping 配置的字段值（这些字段通常是隐藏的关联字段）
      if (detailTable.dataMapping && currentMasterRow.value) {
        detailTable.dataMapping.forEach((mapping: any) => {
          const sourceValue = currentMasterRow.value[mapping.sourceField]
          if (sourceValue !== undefined && sourceValue !== null) {
            detailEditForm[mapping.targetField] = sourceValue
          }
        })
      }
      detailEditDialogVisible.value = true
      break

    case 'ButtonType_DeleteButton':
      // 从表按钮栏的删除按钮：支持批量删除
      const detailSelectedRowsForDelete = detailTableSelectedRows.value[dtIndex] || []
      if (detailSelectedRowsForDelete.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${detailSelectedRowsForDelete.length} 条数据吗？`, t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleDetailTableButtonClick Delete] 准备批量删除，选中行数:', detailSelectedRowsForDelete.length)

        // 批量删除：一次性传递所有选中行的数据
        await executeButtonAction(btn, detailSelectedRowsForDelete, menuId)

        ElMessage.success('删除成功')
        await loadDetailTableData(currentMasterRow.value.id)
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_ExportButton':
      await handleDetailTableExport(detailTable, dtIndex, btn)
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮（按钮栏）
      // 检查是否是弹窗配置页面，传递当前主表行数据
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, currentMasterRow.value || {})
        return
      }
      await handleCustomPage(btn, currentMasterRow.value || {})
      break

    default:
      // 其他自定义操作按钮
      try {
        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置操作API或SQL或存储过程')
          return
        }

        // 获取自定义操作按钮配置
        const showForm = btn.showForm ?? false
        const selectionMode = btn.selectionMode ?? 'multiple'


        // 获取从表的选中数据
        const detailSelectedRows = detailTableSelectedRows.value[dtIndex] || []
        const detailCurrentRow = null // 从表当前行暂未实现

        // 检查选择要求
        let selectedData = []
        if (selectionMode !== 'none') {
          if (detailSelectedRows.length === 0 && !detailCurrentRow) {
            ElMessage.warning('请先选择数据')
            return
          }
          if (selectionMode === 'single' && detailSelectedRows.length > 1) {
            ElMessage.warning('此操作只能选择一条数据')
            return
          }
          selectedData = detailSelectedRows.length > 0 ? detailSelectedRows : [detailCurrentRow]
        }

        // 根据是否显示表单执行不同流程
        if (showForm) {
          // 显示表单模式
          await openDetailButtonFormDialog(detailTable, btn, selectedData)
        } else {
          // 直接执行模式
          const result = await executeButtonAction(btn, selectedData.length > 0 ? selectedData : (currentMasterRow.value || {}), menuId)
          if (result && typeof result === 'object' && result.message) {
            ElMessage.success(result.message)
          } else {
            ElMessage.success('操作成功')
          }
          await loadDetailTableData(currentMasterRow.value.id)
        }
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break
  }
}

// 从表行按钮点击
const handleDetailTableRowButtonClick = async (detailTable: any, btn: any, row: any, dtIndex: number) => {
  currentDetailTableIndex.value = dtIndex
  currentButton.value = btn
  currentDetailRow.value = row

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      detailDialogMode.value = 'edit'
      detailDialogTitle.value = `${t('common.edit')} - ${getDetailTableLabel(detailTable, dtIndex)}`
      Object.keys(detailEditForm).forEach(key => delete detailEditForm[key])
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error('编辑按钮未配置表单字段，请先配置')
        return
      }
      // 初始化所有字段（包括隐藏字段）
      let detailEditFormFields: any[] = []
      try {
        detailEditFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(detailEditFormFields) || detailEditFormFields.length === 0) {
          ElMessage.error('编辑按钮表单字段配置为空，请先配置')
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error('编辑按钮表单字段配置格式错误')
        return
      }
      detailEditFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          detailEditForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
          detailEditForm[col.field] = []
        } else {
          detailEditForm[col.field] = ''
        }
      })
      // 再用实际数据覆盖
      Object.assign(detailEditForm, convertDetailRowDataForEdit(row, detailTable))
      detailEditDialogVisible.value = true
      break

    case 'ButtonType_DeleteButton':
      // 从表行操作中的删除按钮：使用选中行进行批量删除
      const detailSelectedRows = detailTableSelectedRows.value[dtIndex] || []
      const detailRowsToDelete = detailSelectedRows.length > 0 ? detailSelectedRows : [row]

      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${detailRowsToDelete.length} 条数据吗？`, t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleDetailRowButtonClick Delete] 准备批量删除，选中行数:', detailRowsToDelete.length)

        // 批量删除：一次性传递所有要删除的行数据
        await executeButtonAction(btn, detailRowsToDelete, menuId)
        ElMessage.success(t('message.deleteSuccess'))
        await loadDetailTableData(currentMasterRow.value.id)
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, row)
        return
      }
      await handleCustomPage(btn, row)
      break

    default:
      // 其他自定义操作按钮
      try {
        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置操作API或SQL或存储过程')
          return
        }

        const result = await executeButtonAction(btn, ensureDetailPrimaryKeyAsString(row, detailTable), menuId)
        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }
        await loadDetailTableData(currentMasterRow.value.id)
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break
  }
}

// 从表右键菜单处理
const handleDetailTableContextMenu = (detailTable: any, dtIndex: number, row: any, _column: any, event: MouseEvent) => {
  event.preventDefault()
  // 只有当有右键菜单按钮时才显示
  const contextMenuButtons = getDetailTableContextMenuButtons(detailTable)
  if (contextMenuButtons.length === 0) {
    return
  }
  detailContextMenuCurrentRow.value[dtIndex] = row
  detailContextMenuPosition.value[dtIndex] = { x: event.clientX, y: event.clientY }
  detailContextMenuVisible.value[dtIndex] = true
}

// 从表右键菜单项点击
const handleDetailContextMenuClick = async (detailTable: any, dtIndex: number, btn: any) => {
  closeContextMenu() // 使用统一的关闭函数
  const row = detailContextMenuCurrentRow.value[dtIndex]
  if (row) {
    await handleDetailTableRowButtonClick(detailTable, btn, row, dtIndex)
  }
}

// 加载从表数据
const loadDetailTableData = async (_masterRowId: number) => {
  if (!currentMasterRow.value) {
    // 清空从表数据和分页状态
    detailTablesConfig.value.forEach((_detailTable: any, index: number) => {
      detailTablesData.value[index] = []
      detailTableAutoColumns.value[index] = []
      // 初始化分页状态
      if (!detailTablePagination.value[index]) {
        initDetailTablePagination(index)
      }
    })
    return
  }

  for (let i = 0; i < detailTablesConfig.value.length; i++) {
    const detailTable = detailTablesConfig.value[i]
    if (!detailTable.sqlText) continue

    try {
      detailTableLoading.value[i] = true

      // 初始化分页状态（如果尚未初始化）
      if (!detailTablePagination.value[i]) {
        initDetailTablePagination(i)
      }

      // 获取分页参数
      const paginationParams = detailTablePagination.value[i] || {
        current: 1,
        size: detailTable.defaultPageSize || 10
      }

      // 获取排序参数
      const sortParams = {
        sortField: detailTable.sortField || '',
        sortOrder: detailTable.sortOrder || 'ASC'
      }

      // 从表查询：使用动态分页和排序参数
      const menuId = getMenuId()

      // 构建父页面数据（用于 dataMapping 多字段关联）
      const buildParentData = (row: any, dataMapping: any[]) => {
        if (!dataMapping || dataMapping.length === 0) return undefined
        const parentData: Record<string, any> = {}
        dataMapping.forEach((mapping: any) => {
          // 支持从行数据直接获取，或从 data 属性获取（树节点结构）
          let value = row[mapping.sourceField]
          if (value === undefined && row.data) {
            value = row.data[mapping.sourceField]
          }
          parentData[mapping.sourceField] = value
        })
        return parentData
      }

      const result = await menuApi.queryDynamicData({
        menuId: menuId || '',
        detailTableIndex: i,
        // 传递 parentData 用于多字段关联
        parentData: buildParentData(currentMasterRow.value, detailTable.dataMapping),
        pageNum: paginationParams.current,
        pageSize: paginationParams.size,
        sortField: sortParams.sortField,
        sortOrder: sortParams.sortOrder
      })

      // 更新分页信息
      // 确保分页对象存在
      if (!detailTablePagination.value[i]) {
        initDetailTablePagination(i)
      }

      // 转换字符串为数字并更新
      const current = Number((result as any).current || 1)
      const size = Number((result as any).size || 10)
      const total = Number((result as any).total || 0)
      const pages = Number((result as any).pages || 0)

      detailTablePagination.value[i] = {
        ...detailTablePagination.value[i],
        current,
        size,
        total,
        pages
      }

      // 转换数据:将布尔值转换为数字(处理 TINYINT(1) 被识别为布尔值的问题)
      const records = ((result as any).records || []).map((row: any) => {
        const convertedRow: any = {}
        Object.keys(row).forEach(key => {
          const value = row[key]
          // 如果是布尔值,转换为数字(true->1, false->0)
          if (typeof value === 'boolean') {
            convertedRow[key] = value ? 1 : 0
          } else {
            convertedRow[key] = value
          }
        })
        return convertedRow
      })

      detailTablesData.value[i] = records

      // 如果从表没有配置列，自动从数据中生成列配置
      if (!detailTable.columnList || detailTable.columnList.length === 0) {
        const data = detailTablesData.value[i]
        if (data && data.length > 0) {
          const firstRow = data[0]
          // 排除系统字段
          const excludeFields = ['deleted', 'create_by', 'update_by', 'update_time', 'create_time']
          const columns = Object.keys(firstRow)
            .filter(key => !excludeFields.includes(key))
            .map((key) => ({
              field: key,
              controlTypeCode: null,
              isHidden: false
            }))
          detailTableAutoColumns.value[i] = columns
        } else {
          detailTableAutoColumns.value[i] = []
        }
      }
    } catch (error) {
      detailTablesData.value[i] = []
      detailTableAutoColumns.value[i] = []
    } finally {
      detailTableLoading.value[i] = false
    }
  }
}

// 初始化从表分页状态
const initDetailTablePagination = (index: number) => {
  const detailTable = detailTablesConfig.value[index]
  detailTablePagination.value[index] = {
    current: 1,
    size: detailTable.defaultPageSize || 10,
    total: 0,
    pages: 0
  }
}

// 从表页码改变
const handleDetailPageChange = (index: number, page: number) => {
  if (detailTablePagination.value[index]) {
    detailTablePagination.value[index].current = page
    // 重新加载从表数据
    loadDetailTableData(currentMasterRow.value?.id || 0)
  }
}

// 从表每页条数改变
const handleDetailSizeChange = (index: number, size: number) => {
  if (detailTablePagination.value[index]) {
    detailTablePagination.value[index].size = size
    detailTablePagination.value[index].current = 1 // 重置到第一页
    // 重新加载从表数据
    loadDetailTableData(currentMasterRow.value?.id || 0)
  }
}

// 检查从表是否启用分页
const isDetailTablePaginationEnabled = (index: number): boolean => {
  const detailTable = detailTablesConfig.value[index]
  // 默认启用分页
  return detailTable.enablePagination !== 0
}

// ==================== 树表关联页面方法 ====================

// 加载左侧树数据
const loadTreeData = async () => {
  if (!leftTreeConfig.value) return

  try {
    treeLoading.value = true
    const menuId = getMenuId()

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 调用获取树数据的接口
    const result = await menuApi.getTreeData({
      menuId: menuId || '',
      params: {}
    })

    treeData.value = (result as any).data || result || []
  } catch (error) {
    ElMessage.error(t('message.loadDataFailed'))
    treeData.value = []
  } finally {
    treeLoading.value = false
  }
}

// 处理树节点点击
const handleTreeNodeClick = (data: any) => {
  selectedTreeNode.value = data
  // 加载右侧列表数据
  loadRightTableData()
}

// 处理树节点右键菜单
const handleTreeNodeContextMenu = (event: MouseEvent, data: any) => {
  event.preventDefault()
  event.stopPropagation()

  // 设置右键菜单位置和当前节点数据
  treeContextMenuPosition.value = { x: event.clientX, y: event.clientY }
  treeContextMenuCurrentNode.value = data
  treeContextMenuVisible.value = true
}

// 处理树节点右键菜单按钮点击
const handleTreeContextMenuClick = async (btn: any) => {
  treeContextMenuVisible.value = false

  if (!treeContextMenuCurrentNode.value) return

  const nodeData = treeContextMenuCurrentNode.value
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      // 新增子节点：操作主表（树表），使用主表的字段配置
      isEditingRightTable.value = false
      dialogMode.value = 'add'
      dialogTitle.value = `${t('common.add')} - ${leftTreeConfig.value?.tableLabel || '树节点'}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      // 初始化字段默认值 - 使用主表的列配置
      if (menuConfig.value?.columnList) {
        menuConfig.value.columnList.forEach((col: any) => {
          if (!col.isHidden) {
            if (col.controlTypeCode === 'ControlType_Boolean' ) {
              editForm[col.field] = 0
            } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
              editForm[col.field] = []
            } else {
              editForm[col.field] = ''
            }
          }
          // 对于树表，如果设置了父字段，自动填充父节点ID
          if (leftTreeConfig.value?.treeConfig?.parentField && col.field === leftTreeConfig.value.treeConfig.parentField) {
            editForm[col.field] = nodeData.id
          }
        })
      }
      showEditDialog.value = true
      break

    case 'ButtonType_EditButton':
      // 编辑树节点：操作主表（树表），使用主表的字段配置
      isEditingRightTable.value = false
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${leftTreeConfig.value?.tableLabel || '树节点'}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      // 将树节点数据转换为编辑表单格式
      if (leftTreeConfig.value?.treeConfig?.valueField) {
        const primaryKey = leftTreeConfig.value.treeConfig.valueField
        // 这里需要通过API获取完整数据，暂时使用节点数据
        Object.assign(editForm, { [primaryKey]: nodeData.id, ...nodeData.data })
      }
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      try {
        await ElMessageBox.confirm(t('message.deleteConfirm'), t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleTreeContextMenuButtonClick Delete] 删除树节点')

        // 使用树节点的ID执行删除
        await executeButtonAction(btn, { id: nodeData.id }, menuId)

        ElMessage.success('删除成功')
        // 重新加载树数据
        loadTreeData()
        // 清空右侧列表
        rightTableData.value = []
        rightPagination.total = 0
        selectedTreeNode.value = null
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    default:
      // 其他操作按钮
      try {
        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置操作API或SQL或存储过程')
          return
        }

        // 传递树节点数据
        const result = await executeButtonAction(btn, nodeData, menuId)

        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success('操作成功')
        }

        // 刷新树数据
        loadTreeData()
      } catch (error: any) {
        ElMessage.error(error.message || t('message.operationFailed'))
      }
      break
  }
}

// 加载右侧列表数据
const loadRightTableData = async () => {
  if (!rightTreeConfig.value || !selectedTreeNode.value) {
    rightTableData.value = []
    rightPagination.total = 0
    return
  }

  try {
    rightTableLoading.value = true
    const menuId = getMenuId()

    if (!menuId) {
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 构建查询参数
    const query: Record<string, any> = {}

    // 添加搜索条件
    Object.entries(rightSearchForm).forEach(([key, value]) => {
      if (!value || (Array.isArray(value) && value.length === 0)) {
        return
      }

      // 使用右侧列表的列配置
      const col = rightSearchableColumns.value.find((c: any) => c.field === key)

      // 日期范围查询处理
      if ((col?.controlTypeCode === 'ControlType_Date' || col?.controlTypeCode === 'ControlType_DateTime') &&
          Array.isArray(value) && value.length === 2) {
        const [startDate, endDate] = value
        if (startDate && endDate) {
          query[`${key}_start`] = startDate
          query[`${key}_end`] = endDate
        } else if (startDate) {
          query[`${key}_start`] = startDate
        } else if (endDate) {
          query[`${key}_end`] = endDate
        }
      }
      // MultiSelect 类型的查询处理
      else if (col?.controlTypeCode === 'ControlType_MultiSelect' && Array.isArray(value)) {
        if (value.length > 0) {
          query[key] = `IN:${value.join(',')}`
        }
      }
      // 模糊查询
      else if (col?.isFuzzySearchable) {
        query[key] = `Fuzzy:${value}`
      } else {
        query[key] = value
      }
    })

    // 调用动态查询接口获取右侧列表数据
    // 树表关联模式：使用 parentData 传递树节点数据，支持多字段关联
    const buildParentData = (row: any, dataMapping: any[]) => {
      if (!dataMapping || dataMapping.length === 0) return undefined
      const parentData: Record<string, any> = {}
      dataMapping.forEach((mapping: any) => {
        // 树节点的业务数据在 data 属性中，同时兼容直接在节点上的情况
        let value = row[mapping.sourceField]
        if (value === undefined && row.data) {
          value = row.data[mapping.sourceField]
        }
        parentData[mapping.sourceField] = value
      })
      return parentData
    }

    const parentData = buildParentData(selectedTreeNode.value, rightTreeConfig.value?.dataMapping)

    const result = await menuApi.queryDynamicData({
      menuId: menuId || '',
      detailTableIndex: 0, // 右侧列表是第一个从表（索引0）
      // 传递 parentData 用于多字段关联
      parentData: parentData,
      pageNum: rightPagination.current,
      pageSize: rightPagination.size,
      params: query,
      sortField: rightTreeConfig.value.sortField || '',
      sortOrder: rightTreeConfig.value.sortOrder || 'ASC'
    })

    // 转换数据类型
    const total = Number((result as any).total || 0)
    const size = Number((result as any).size || 10)
    const current = Number((result as any).current || 1)

    // 转换数据:将布尔值转换为数字
    const records = ((result as any).records || []).map((row: any) => {
      const convertedRow: any = {}
      Object.keys(row).forEach(key => {
        const value = row[key]
        if (typeof value === 'boolean') {
          convertedRow[key] = value ? 1 : 0
        } else {
          convertedRow[key] = value
        }
      })
      return convertedRow
    })

    rightTableData.value = records
    rightPagination.total = total
    rightPagination.current = current
    rightPagination.size = size
  } catch (error) {
    ElMessage.error(t('message.loadDataFailed'))
    rightTableData.value = []
  } finally {
    rightTableLoading.value = false
  }
}

// 右侧列表查询
const handleRightSearch = () => {
  rightPagination.current = 1
  loadRightTableData()
}

// 右侧列表重置
const handleRightReset = () => {
  Object.keys(rightSearchForm).forEach(key => {
    const col = rightSearchableColumns.value.find((c: any) => c.field === key)
    if (col?.controlTypeCode === 'ControlType_Date' || col?.controlTypeCode === 'ControlType_DateTime') {
      rightSearchForm[key] = []
    } else if (col?.controlTypeCode === 'ControlType_MultiSelect') {
      rightSearchForm[key] = []
    } else {
      rightSearchForm[key] = ''
    }
  })
  rightPagination.current = 1
  loadRightTableData()
}

// 右侧列表分页
const handleRightSizeChange = (size: number) => {
  rightPagination.size = size
  rightPagination.current = 1
  loadRightTableData()
}

const handleRightCurrentChange = (current: number) => {
  rightPagination.current = current
  loadRightTableData()
}

// 右侧列表行点击
const handleRightRowClick = (row: any) => {
  rightCurrentRow.value = row
}

// 右侧列表选择行
const handleRightSelectionChange = (rows: any[]) => {
  rightSelectedRows.value = rows
}

// 右侧列表按钮点击
const handleRightButtonClick = async (btn: any) => {
  console.log('[SystemDataPage handleRightButtonClick] ========== 右侧按钮点击 ==========')
  console.log('[SystemDataPage handleRightButtonClick] btn:', btn)
  console.log('[SystemDataPage handleRightButtonClick] btn.typeCode:', btn.typeCode)
  console.log('[SystemDataPage handleRightButtonClick] btn.buttonCode:', btn.buttonCode)
  console.log('[SystemDataPage handleRightButtonClick] menuConfig.value?.pageType:', menuConfig.value?.pageType)
  console.log('[SystemDataPage handleRightButtonClick] isEditingRightTable 修改前:', isEditingRightTable.value)

  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      console.log('[SystemDataPage handleRightButtonClick] 进入 AddButton 分支')
      // 树表关联页面：检查是否已选择左侧树节点
      if (menuConfig.value?.pageType === 'tree_table' && !selectedTreeNode.value) {
        console.log('[SystemDataPage handleRightButtonClick] 树表关联页面，但未选择树节点')
        ElMessage.warning('请先选择左侧树数据')
        return
      }

      // 标记为编辑右侧从表（新增时也需要设置，以便保存时使用正确的按钮配置）
      isEditingRightTable.value = true
      console.log('[SystemDataPage handleRightButtonClick] 设置 isEditingRightTable = true')
      console.log('[SystemDataPage handleRightButtonClick] isEditingRightTable 修改后:', isEditingRightTable.value)
      dialogMode.value = 'add'
      dialogTitle.value = `${t('common.add')} - ${rightTreeConfig.value?.tableLabel || ''}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      // 初始化字段默认值 - 使用从表的列配置
      if (rightTreeConfig.value?.columnList) {
        rightTreeConfig.value.columnList.forEach((col: any) => {
          if (!col.isHidden) {
            if (col.controlTypeCode === 'ControlType_Boolean' ) {
              editForm[col.field] = 0
            } else if (col.controlTypeCode === 'ControlType_MultiSelect') {
              editForm[col.field] = []
            } else {
              editForm[col.field] = ''
            }
          }
        })

        // 自动填充 dataMapping 配置的字段值
        if (rightTreeConfig.value?.dataMapping && selectedTreeNode.value) {
          console.log('[SystemDataPage handleRightButtonClick] ========== 自动填充映射字段 ==========')
          console.log('[SystemDataPage handleRightButtonClick] dataMapping:', JSON.parse(JSON.stringify(rightTreeConfig.value.dataMapping)))
          console.log('[SystemDataPage handleRightButtonClick] selectedTreeNode:', selectedTreeNode.value)
          rightTreeConfig.value.dataMapping.forEach((mapping: any) => {
            console.log(`[SystemDataPage handleRightButtonClick] 处理映射: ${mapping.sourceField} -> ${mapping.targetField}`)
            const column = rightTreeConfig.value.columnList.find((c: any) => c.field === mapping.targetField)
            console.log(`[SystemDataPage handleRightButtonClick] 找到列配置:`, column)
            if (column) {
              // 即使字段隐藏或只读，也要填充值
              let sourceValue = selectedTreeNode.value[mapping.sourceField]
              // 尝试从 data 属性获取
              if (sourceValue === undefined && selectedTreeNode.value.data) {
                sourceValue = selectedTreeNode.value.data[mapping.sourceField]
                console.log(`[SystemDataPage handleRightButtonClick] 从 data 属性获取值: ${mapping.sourceField} = ${sourceValue}`)
              }
              if (sourceValue !== undefined && sourceValue !== null) {
                editForm[mapping.targetField] = sourceValue
                console.log(`[SystemDataPage handleRightButtonClick] 填充字段值: ${mapping.targetField} = ${sourceValue}`)
              } else {
                console.log(`[SystemDataPage handleRightButtonClick] 源值不存在: ${mapping.sourceField}`)
              }
            }
          })
          console.log('[SystemDataPage handleRightButtonClick] 填充后的 editForm:', editForm)
        }
      }
      showEditDialog.value = true
      break

    case 'ButtonType_OperationButton':
      await handleRightTableOperationButtonClick(btn)
      break

    case 'ButtonType_EditButton':
      // 右侧列表按钮栏的编辑按钮：支持单选编辑
      if (rightSelectedRows.value.length === 0) {
        ElMessage.warning('请先选择一行数据')
        return
      }
      if (rightSelectedRows.value.length > 1) {
        ElMessage.warning('编辑操作只能选择一行数据')
        return
      }
      // 标记为编辑右侧从表
      isEditingRightTable.value = true
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${rightTreeConfig.value?.tableLabel || ''}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      Object.assign(editForm, convertRowDataForEdit(rightSelectedRows.value[0]))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      // 右侧列表按钮栏的删除按钮：支持批量删除
      if (rightSelectedRows.value.length === 0) {
        ElMessage.warning('请先选择要删除的数据')
        return
      }
      try {
        await ElMessageBox.confirm(`确定要删除选中的 ${rightSelectedRows.value.length} 条数据吗？`, t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        console.log('[SystemDataPage handleRightButtonClick Delete] 准备批量删除，选中行数:', rightSelectedRows.value.length)
        console.log('[SystemDataPage handleRightButtonClick Delete] 选中行数据:', rightSelectedRows.value)

        // 批量删除：一次性传递所有选中行的数据
        await executeButtonAction(btn, rightSelectedRows.value, menuId)

        ElMessage.success('删除成功')
        loadRightTableData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        // 按钮栏按钮：必须选择表格行数据才能打开弹窗（树节点不算）
        if (rightSelectedRows.value.length === 0 && !rightCurrentRow.value) {
          ElMessage.warning('请先选择一行数据')
          return
        }
        // 按钮栏按钮：传递选中的行作为父数据
        const parentData = rightSelectedRows.value.length > 0
          ? rightSelectedRows.value[0]
          : rightCurrentRow.value
        await openButtonPageDialog(btn, parentData)
        return
      }
      await handleCustomPage(btn, rightSelectedRows.value.length > 0 ? rightSelectedRows.value[0] : rightCurrentRow.value || selectedTreeNode.value || {})
      break

    default:
      ElMessage.info(t('message.operationFailed'))
  }
}

// 右侧列表行按钮点击
const handleRightRowButtonClick = async (btn: any, row: any) => {
  currentButton.value = btn
  currentRow.value = row

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      // 标记为编辑右侧从表
      isEditingRightTable.value = true
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${rightTreeConfig.value?.tableLabel || ''}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      Object.assign(editForm, row)
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
      try {
        await ElMessageBox.confirm(t('message.deleteConfirm'), t('common.operation'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })

        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error('未配置删除API或SQL或存储过程')
          return
        }

        await executeButtonAction(btn, row, menuId)
        ElMessage.success(t('message.deleteSuccess'))
        loadRightTableData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          ElMessage.error(error.message || t('message.operationFailed'))
        }
      }
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, row)
        return
      }
      await handleCustomPage(btn, row)
      break

    default:
      ElMessage.info(t('message.operationFailed'))
  }
}

onMounted(() => {
  // 加载页面配置和数据
  // keep-alive 会缓存组件状态，切换标签页时不会重新加载
  if (!isInitialized.value) {
    isInitialized.value = true
    getPageConfig().then(() => {
      // 根据页面类型决定加载方式
      if (menuConfig.value?.pageType === 'tree_table') {
        // 树表关联页面：加载树数据和字典
        return loadDictionaryData().then(() => {
          loadTreeData()
        })
      } else {
        // 其他页面类型：正常加载页面数据
        getPageData(true)
      }
    }).catch((error) => {
      ElMessage.error(t('message.loadDataFailed'))
    })
  }

  // 添加全局点击监听，用于关闭右键菜单
  const handleClick = (e: MouseEvent) => {
    // 检查点击是否在右键菜单内部
    const target = e.target as HTMLElement
    if (target.closest('.context-menu')) {
      return // 点击的是右键菜单内部，不关闭
    }
    closeContextMenu()
    // 关闭树右键菜单
    treeContextMenuVisible.value = false
  }

  const handleContextMenu = (e: Event) => {
    // 检查右键是否在右键菜单内部
    const target = e.target as HTMLElement
    if (target.closest('.context-menu')) {
      return // 右键的是右键菜单内部，不关闭
    }
    // 如果右键的不是表格行、树节点或从表，关闭当前菜单
    if (!target.closest('.el-table__body-wrapper') && !target.closest('.detail-table') && !target.closest('.el-tree')) {
      closeContextMenu()
    }
    // 关闭树右键菜单
    treeContextMenuVisible.value = false
  }

  document.addEventListener('click', handleClick, true) // 使用捕获阶段
  document.addEventListener('contextmenu', handleContextMenu, true) // 使用捕获阶段

  // 存储引用以便在 onUnmounted 中移除
  ;(window as any)._contextMenuClickHandler = handleClick
  ;(window as any)._contextMenuHandler = handleContextMenu
})

onUnmounted(() => {
  // 移除全局点击监听
  const clickHandler = (window as any)._contextMenuClickHandler
  const contextMenuHandler = (window as any)._contextMenuHandler
  if (clickHandler) {
    document.removeEventListener('click', clickHandler, true)
    delete (window as any)._contextMenuClickHandler
  }
  if (contextMenuHandler) {
    document.removeEventListener('contextmenu', contextMenuHandler, true)
    delete (window as any)._contextMenuHandler
  }
  // 清理右键菜单状态
  closeContextMenu()
})
</script>

<style scoped lang="scss">
@use '@/assets/styles/variables.scss' as *;

.system-data-page {

  .page-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 8px 16px;
    margin-bottom: 4px;
    background: #fff;
    border-radius: 4px;

    .toolbar-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 500;
      color: #303133;

      .title-text {
        font-size: 16px;
      }
    }

    .toolbar-actions {
      display: flex;
      gap: 8px;
    }
  }

  .loading-skeleton {
    .skeleton-button-bar {
      margin-bottom: 16px;
      display: flex;
      gap: 8px;
    }

    .skeleton-search {
      margin-bottom: 16px;

      .skeleton-search-items {
        display: flex;
        gap: 12px;
        align-items: center;
        flex-wrap: wrap;
      }
    }

    .skeleton-table {
      .skeleton-pagination {
        margin-top: 16px;
        display: flex;
        justify-content: flex-end;
        gap: 8px;
      }
    }
  }

  .page-content {
    animation: fadeIn 0.3s ease-in-out;
  }

  .button-bar {
    margin-top: 1px;
    padding:8px 0px 8px 0px; 
    border-top: 1px solid #ebeef5;
    display: flex;
    gap: 8px;
  }

  .search-card {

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
          display: flex;
          flex-wrap: wrap;
          align-items: flex-start;
        }

        :deep(.el-form-item) {
          margin-bottom: 10px;
          margin-right: 10px;

          .el-form-item__content {
            width: 190px;
          }

          // 日期范围选择器需要更宽的空间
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

        .advanced-badge {
          margin-left: 4px;
        }
      }
    }
  }

  .table-card {
    // 查询栏样式优化 - 确保按钮固定在右侧
    .search-form-wrapper {
      display: flex;
      flex-wrap: nowrap;
      align-items: flex-start;

      .search-form {
        flex: 1;
        min-width: 0;
        overflow: hidden;

        :deep(.el-form) {
          display: flex;
          flex-wrap: wrap;
          align-items: flex-start;
        }

        :deep(.el-form-item) {
          margin-bottom: 10px;
          margin-right: 10px;

          .el-form-item__content {
            width: 190px;
          }

          &.date-range-item .el-form-item__content {
            width: auto;
          }
        }
      }

      .search-actions {
        flex-shrink: 0;
        display: flex;
        flex-direction: row;
        gap: 8px;
        align-self: flex-start;
        padding:0px 0px 4px 0px; 
      }
    }

    .el-pagination {
      display: flex !important;
      justify-content: flex-end;
      padding: 5px 0 0 0 !important;
    }
  }

  .detail-tables-tabs {

    .detail-table-button-bar {
      margin-bottom: 8px;
      display: flex;
      gap: 8px;
    }

    .detail-table {
      .el-table__body-wrapper {
        max-height: 400px;
        overflow-y: auto;
      }
    }
  }

  // 操作按钮样式优化
  :deep(.operation-button) {
    padding: 0 4px !important;
    margin: 0 2px;
    font-size: 12px;
    white-space: nowrap;
  }

  // 自定义按钮颜色样式
  :deep(.el-button--custom-purple) {
    --el-button-bg-color: #9c27b0;
    --el-button-border-color: #9c27b0;
    --el-button-text-color: #ffffff;
    &:hover, &:focus {
      --el-button-bg-color: #8e24aa;
      --el-button-border-color: #8e24aa;
    }
  }
  :deep(.el-button--custom-cyan) {
    --el-button-bg-color: #00bcd4;
    --el-button-border-color: #00bcd4;
    --el-button-text-color: #ffffff;
    &:hover, &:focus {
      --el-button-bg-color: #00acc1;
      --el-button-border-color: #00acc1;
    }
  }
  :deep(.el-button--custom-pink) {
    --el-button-bg-color: #e91e63;
    --el-button-border-color: #e91e63;
    --el-button-text-color: #ffffff;
    &:hover, &:focus {
      --el-button-bg-color: #d81b60;
      --el-button-border-color: #d81b60;
    }
  }
  :deep(.el-button--custom-yellow) {
    --el-button-bg-color: #ffc107;
    --el-button-border-color: #ffc107;
    --el-button-text-color: #000000;
    &:hover, &:focus {
      --el-button-bg-color: #ffb300;
      --el-button-border-color: #ffb300;
    }
  }
  :deep(.el-button--custom-deepblue) {
    --el-button-bg-color: #1a237e;
    --el-button-border-color: #1a237e;
    --el-button-text-color: #ffffff;
    &:hover, &:focus {
      --el-button-bg-color: #151c6b;
      --el-button-border-color: #151c6b;
    }
  }

  // 表格单元格文本溢出省略样式
  :deep(.el-table__cell) {
    .table-cell-text {
      display: inline-block;
      max-width: 100%;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      word-break: keep-all;
    }
  }

  // 文件上传控件样式
  .file-upload-wrapper,
  .image-upload-wrapper {
    width: 100%;
  }

  .file-link {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .image-preview {
    display: flex;
    align-items: center;
    justify-content: center;

    .image-slot {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 60px;
      height: 60px;
      background: #f5f7fa;
      border-radius: 4px;
      color: #909399;
      font-size: 24px;
    }
  }

  // 页面弹窗样式
  .page-dialog-content {
    width: 100%;
    height: calc(100vh - 250px); // 减去弹窗头部和底部的预留空间
    min-height: 400px;
    display: flex;
    flex-direction: column;

    .page-iframe {
      width: 100%;
      height: 100%;
      border: none;
    }
  }

  // 页面抽屉样式 - 使用 calc 计算高度，减去抽屉头部高度
  .page-drawer-content {
    width: 100%;
    height: calc(100vh - 60px); // 减去抽屉头部的高度
    display: flex;
    flex-direction: column;

    .page-iframe {
      width: 100%;
      height: 100%;
      border: none;
    }
  }

  // 树表关联页面布局
  .tree-table-layout {
    margin-top: 16px;

    .tree-card {
      height: calc(100vh - 280px);
      min-height: 400px;

      :deep(.el-card__body) {
        padding: 12px;
        height: calc(100% - 60px);
        overflow-y: auto;
      }

      .card-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        font-weight: 500;
      }

      .custom-tree-node {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 14px;
      }
    }

    .table-card {
      height: calc(100vh - 280px);
      min-height: 400px;
      display: flex;
      flex-direction: column;

      :deep(.el-card__body) {
        padding: 12px;
        flex: 1;
        display: flex;
        flex-direction: column;
        overflow: hidden;
      }

      .search-form-wrapper {
        flex-shrink: 0;
      }

      .button-bar {
        flex-shrink: 0;
      }

      :deep(.el-table) {
        flex: 1;
      }

      .el-pagination {
        flex-shrink: 0;
        margin-top: 12px;
      }
    }
  }
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 右键菜单样式
.context-menu {
  position: fixed;
  z-index: 9999;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  padding: 4px 0;
  min-width: 120px;

  .context-menu-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    cursor: pointer;
    font-size: 14px;
    color: #606266;
    transition: all 0.2s;

    &:hover {
      background: #f5f7fa;
      color: #409eff;
    }

    .el-icon {
      font-size: 16px;
    }
  }
}

// 导出选项样式
.export-options {
  display: flex;
  flex-direction: column;
  gap: 8px;

  .detail-tables-hint {
    color: #909399;
    font-size: 12px;
  }
}

// 表单控件居中显示
/* 仅针对编辑对话框（.edit-dialog）应用居中样式，不影响其他对话框 */
:deep(.el-dialog.edit-dialog) {
  .el-form {
    max-width: #{$form-dialog-max-width};
    margin: 0 auto;

    .el-form-item {
      display: flex;
      justify-content: center;

      .el-form-item__label {
        text-align: right;
        width: #{$form-label-width};
        flex-shrink: 0;
      }

      .el-form-item__content {
        width: #{$form-item-content-width};
        max-width: #{$form-item-content-width};
        text-align: left;
        flex-shrink: 0;

        .el-input,
        .el-select,
        .el-input-number,
        .el-cascader,
        .el-date-picker {
          width: 100%;
        }

        // 确保下拉框选项文字大小一致
        .el-select {
          .el-select__wrapper {
            font-size: 14px;
          }
        }

        // 确保开关控件文字大小一致
        .el-switch {
          font-size: 14px;
        }

        // 确保输入框文字大小一致
        .el-input {
          .el-input__wrapper {
            font-size: 14px;
          }
        }
      }
    }
  }
}

// 表格单元格内统一样式
:deep(.el-table) {
  .el-table__cell {
    // 表格单元格内的文字大小统一
    .table-cell-text {
      font-size: 13px;
    }

    // el-tag 文字大小统一
    .el-tag {
      font-size: 13px;
    }

    // 其他 span 标签文字大小统一
    span {
      font-size: 13px;
    }
  }
}

// 按钮弹窗全屏样式
.button-page-dialog {
  .dialog-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;

    .header-actions {
      display: flex;
      gap: 8px;
    }
  }
}

// Drawer 头部样式
:deep(.el-drawer) {
  .drawer-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 100%;

    .header-actions {
      display: flex;
      gap: 8px;
    }
  }
}

// 按钮弹窗全屏时优化查询栏布局
.button-page-dialog.is-fullscreen {
  :deep(.el-dialog__body) {
    .search-form-wrapper :deep(.el-form-item) {
      margin-bottom: 8px;
      margin-right: 8px;

      .el-form-item__content {
        width: 200px;
      }
    }
  }
}

/* 详情对话框样式 */
.view-dialog {
  :deep(.el-descriptions__label) {
    font-weight: 500;
    color: #606266;
  }

  :deep(.el-descriptions__content) {
    color: #303133;
  }

  :deep(.el-descriptions__body) {
    background-color: #fafafa;
  }
}

</style>
