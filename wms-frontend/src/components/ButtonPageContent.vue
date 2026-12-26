<template>
  <div class="button-page-content" :class="{ 'is-fullscreen': props.isFullscreen }">
    <!-- 查询区域 -->
    <el-card v-if="hasSearchableColumns" shadow="never" class="search-card">
      <div class="search-form-wrapper">
        <el-form :inline="true" :model="searchForm" class="search-form" @submit.prevent>
          <PageSearchFields :columns="normalSearchColumns" :search-form="searchForm"
            :label="getColumnLabelForForm" :options="getDictionaryData" @submit="handleSearch" />
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <el-button class="wms-btn wms-btn--outline" icon="Refresh" :disabled="!!inline" @click="handleRefresh">
            刷新
          </el-button>
          <el-button class="wms-btn wms-btn--solid" icon="Search" type="primary" :disabled="!!inline" @click="handleSearch">
            查询
          </el-button>
          <el-button class="wms-btn wms-btn--outline" icon="RefreshLeft" :disabled="!!inline" @click="handleResetSearch">
            {{ t('common.reset') }}
          </el-button>
        </div>
      </div>
    </el-card>

      <!-- 工具栏按钮 -->
    <PageToolbar v-if="rowActionButtons(toolbarButtons).length > 0" class="toolbar-actions" bar-class="toolbar-actions"
      :buttons="rowActionButtons(toolbarButtons)" :label="getButtonLabel"
      :button-disabled="inlineAddButtonDisabled(-1)"
      @action="handleButtonClick" />

    <div class="button-page-data">
    <!-- 简单页面布局 -->
    <template v-if="pageType === 'simple'">
      <el-form :ref="(form: any) => inlineForms[-1] = form" :model="inlineIndex === -1 ? inlineFormModelFor(inline) : undefined"
        :rules="inlineIndex === -1 ? inlineFormRulesFor(inline) : undefined" :validate-on-rule-change="false" @submit.prevent>
      <InlineAddBar v-if="inline?.adding && inlineIndex === -1" :count="inline.entries?.length || 1"
        :filled-count="filledInlineEntries(inline).length" :saving="inlineSaving"
        @add="addInlineRow" @save="saveInline" @cancel="cancelInline" />
      <el-table
        :data="inlineRows(tableData, -1)" @sort-change="sortMaster"
        :cell-style="cellColorStyle(columns)"
        :border="true"
        :stripe="true"
        v-loading="loading"
        :row-class-name="inlineRowClass"
        @selection-change="handleSelectionChange"
        @row-click="(row: any, column: any) => handleInlineRowClick(row, column)"
        @row-dblclick="(row: any, column: any) => handleInlineDblClick(row, column)"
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
          :prop="col.field" :sortable="!inline && col.isSortable !== false ? 'custom' : false"
          :label="getColumnLabel(col)"
          :width="col.width || undefined"
          align="center"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <InlineEditCell v-if="inlineEditing(row, -1) && inline!.editable.has(col.field)"
              v-model="inlineEntry(row)!.draft[col.field]" :col="col" :remark="inline!.remarks[col.field]"
              :prop="inlineCellProp(inline, inlineEntry(row), col.field)"
              :rules="inlineCellRules(inline, inlineEntry(row), col.field)"
              :options="getDictionaryData(col.field)" />
            <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
            <span v-else>{{ formatCellValue(row, col) }}</span>
          </template>
        </el-table-column>

        <!-- 操作列 -->
        <el-table-column
          v-if="visibleRowButtons.length > 0 || inlineIndex === -1"
          label="操作"
          :width="Math.max(160, visibleRowButtons.length * 80)"
          align="center"
          class-name="dialog-row-actions"
          fixed="right"
        >
          <template #default="{ row }">
            <template v-if="inlineEditing(row, -1)">
              <template v-if="showInlineSaveCancel()">
                <el-button link type="primary" :loading="inlineSaving" @click.stop="saveInline">保存</el-button>
                <el-button link :disabled="inlineSaving" @click.stop="cancelInline">取消</el-button>
              </template>
              <el-button v-else link type="danger" :disabled="inlineSaving" @click.stop="removeInlineRow(row)">移除</el-button>
            </template>
            <el-button v-else :disabled="!!inline"
              v-for="btn in visibleRowButtons"
              :key="btn.buttonCode"
              v-bind="dialogRowButtonProps(btn)"
              :icon="menuButtonIcon(btn)"
              size="small"
              @click="handleRowButtonClick(btn, row)"
            >
              {{ getButtonLabel(btn) }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      </el-form>

      <!-- 分页 -->
      <div v-show="pageConfig.enablePagination === 1" class="pagination-container">
        <el-pagination :disabled="!!inline"
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="PAGE_SIZES"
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
      <el-form :ref="(form: any) => inlineForms[-1] = form" :model="inlineIndex === -1 ? inlineFormModelFor(inline) : undefined"
        :rules="inlineIndex === -1 ? inlineFormRulesFor(inline) : undefined" :validate-on-rule-change="false" @submit.prevent>
      <InlineAddBar v-if="inline?.adding && inlineIndex === -1" :count="inline.entries?.length || 1"
        :filled-count="filledInlineEntries(inline).length" :saving="inlineSaving"
        @add="addInlineRow" @save="saveInline" @cancel="cancelInline" />
      <el-table
        :data="inlineRows(tableData, -1)" @sort-change="sortMaster"
        :cell-style="cellColorStyle(columns)"
        :border="true"
        :stripe="true"
        v-loading="loading"
        :row-class-name="inlineRowClass"
        @selection-change="handleSelectionChange"
        @row-click="handleMasterRowClick"
        @row-dblclick="(row: any, column: any) => handleInlineDblClick(row, column)"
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
          :prop="col.field" :sortable="!inline && col.isSortable !== false ? 'custom' : false"
          :label="getColumnLabel(col)"
          :width="col.width || undefined"
          align="center"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <InlineEditCell v-if="inlineEditing(row, -1) && inline!.editable.has(col.field)"
              v-model="inlineEntry(row)!.draft[col.field]" :col="col" :remark="inline!.remarks[col.field]"
              :prop="inlineCellProp(inline, inlineEntry(row), col.field)"
              :rules="inlineCellRules(inline, inlineEntry(row), col.field)"
              :options="getDictionaryData(col.field)" />
            <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
            <span v-else>{{ formatCellValue(row, col) }}</span>
          </template>
        </el-table-column>

        <!-- 操作列 -->
        <el-table-column
          v-if="visibleRowButtons.length > 0 || inlineIndex === -1"
          label="操作"
          :width="Math.max(160, visibleRowButtons.length * 80)"
          align="center"
          class-name="dialog-row-actions"
          fixed="right"
        >
          <template #default="{ row }">
            <template v-if="inlineEditing(row, -1)">
              <template v-if="showInlineSaveCancel()">
                <el-button link type="primary" :loading="inlineSaving" @click.stop="saveInline">保存</el-button>
                <el-button link :disabled="inlineSaving" @click.stop="cancelInline">取消</el-button>
              </template>
              <el-button v-else link type="danger" :disabled="inlineSaving" @click.stop="removeInlineRow(row)">移除</el-button>
            </template>
            <el-button v-else :disabled="!!inline"
              v-for="btn in visibleRowButtons"
              :key="btn.buttonCode"
              v-bind="dialogRowButtonProps(btn)"
              :icon="menuButtonIcon(btn)"
              size="small"
              @click="handleRowButtonClick(btn, row)"
            >
              {{ getButtonLabel(btn) }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      </el-form>

      <!-- 主表分页 -->
      <el-pagination :disabled="!!inline"
        v-show="pageConfig.enablePagination === 1"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="PAGE_SIZES"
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
          <PageToolbar v-if="rowActionButtons(getDetailTableButtonBarButtons(detailTable)).length > 0"
            class="detail-table-button-bar" bar-class="detail-table-button-bar"
            :buttons="rowActionButtons(getDetailTableButtonBarButtons(detailTable))"
            :label="btn => getDetailTableButtonLabel(btn, Number(dtIndex))"
            :disabled="!hasMasterRowSelection"
            :button-disabled="inlineAddButtonDisabled(Number(dtIndex), !hasMasterRowSelection)"
            @action="btn => handleDetailTableButtonClick(detailTable, btn, Number(dtIndex))" />

          <!-- 从表数据 -->
          <el-form :ref="(form: any) => inlineForms[Number(dtIndex)] = form" :model="inlineIndex === Number(dtIndex) ? inlineFormModelFor(inline) : undefined"
            :rules="inlineIndex === Number(dtIndex) ? inlineFormRulesFor(inline) : undefined" :validate-on-rule-change="false" @submit.prevent>
          <InlineAddBar v-if="inline?.adding && inlineIndex === Number(dtIndex)" :count="inline.entries?.length || 1"
            :filled-count="filledInlineEntries(inline).length" :saving="inlineSaving"
            @add="addInlineRow" @save="saveInline" @cancel="cancelInline" />
          <el-table
            :data="inlineRows(getDetailTableData(detailTable), Number(dtIndex))" @sort-change="sortDetail(Number(dtIndex), $event)"
            :cell-style="cellColorStyle(detailTable.columnList)"
            v-loading="detailTableLoadingMap[Number(dtIndex)]"
            border
            stripe
            class="detail-table"
            :row-class-name="inlineRowClass"
            @selection-change="(rows: any[]) => handleDetailTableSelectionChange(Number(dtIndex), rows)"
            @row-click="(row: any, column: any) => handleInlineRowClick(row, column)"
            @row-dblclick="(row: any, column: any) => handleInlineDblClick(row, column, Number(dtIndex))"
          >
            <el-table-column type="selection" width="55" v-if="detailTable.enableCheckbox === 1 || hasBatchButton(detailTable)" />
            <el-table-column
              v-for="col in getDetailTableDisplayColumns(detailTable)"
              :key="col.field"
              :prop="col.field" :sortable="!inline && col.isSortable !== false ? 'custom' : false"
              :label="getDetailTableColumnLabel(col, Number(dtIndex))"
              :show-overflow-tooltip="detailTable.buttonList?.some(btn => btn.inlineEdit)"
              :width="col.width"
              align="center"
            >
              <template #default="{ row }">
                <InlineEditCell v-if="inlineEditing(row, Number(dtIndex)) && inline!.editable.has(col.field)"
                  v-model="inlineEntry(row)!.draft[col.field]" :col="col" :remark="inline!.remarks[col.field]"
                  :prop="inlineCellProp(inline, inlineEntry(row), col.field)"
                  :rules="inlineCellRules(inline, inlineEntry(row), col.field)"
                  :options="getDictionaryData(col.field, Number(dtIndex))" />
                <span v-else-if="col.controlTypeCode === 'ControlType_Boolean' ">
                  <el-tag :type="row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? 'success' : 'info'">
                    {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? '是' : '否' }}
                  </el-tag>
                </span>
                <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
                <span v-else>{{ formatCellValue(row, col, Number(dtIndex)) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" class-name="dialog-row-actions" width="240" fixed="right" align="center" v-if="visibleDetailRowButtons(detailTable).length > 0 || inlineIndex === Number(dtIndex)">
              <template #default="{ row }">
                <template v-if="inlineEditing(row, Number(dtIndex))">
                  <template v-if="showInlineSaveCancel()">
                    <el-button link type="primary" :loading="inlineSaving" @click.stop="saveInline">保存</el-button>
                    <el-button link :disabled="inlineSaving" @click.stop="cancelInline">取消</el-button>
                  </template>
                  <el-button v-else link type="danger" :disabled="inlineSaving" @click.stop="removeInlineRow(row)">移除</el-button>
                </template>
                <el-button v-else :disabled="!!inline"
                  v-for="btn in visibleDetailRowButtons(detailTable)"
                  :key="btn.buttonCode"
                  v-bind="dialogRowButtonProps(btn)"
                  size="small"
                  @click="handleDetailTableRowButtonClick(detailTable, btn, row, Number(dtIndex))"
                >
                  <el-icon><component :is="menuButtonIcon(btn)" /></el-icon>
                  {{ getDetailTableButtonLabel(btn, Number(dtIndex)) }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          </el-form>

          <!-- 从表分页 -->
          <el-pagination :disabled="!!inline"
            v-if="isDetailTablePaginationEnabled(Number(dtIndex)) && detailTablePagination[Number(dtIndex)]"
            v-model:current-page="detailTablePagination[Number(dtIndex)].current"
            v-model:page-size="detailTablePagination[Number(dtIndex)].size"
            :total="detailTablePagination[Number(dtIndex)].total || 0"
            :page-sizes="PAGE_SIZES"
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
            <template #default="{ node, data }">
              <span class="custom-tree-node" :style="treeStyle?.({ row: data, column: { property: treeProps.label } })">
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
          <PageToolbar v-if="rowActionButtons(getDetailTableButtonBarButtons(detailTablesConfig[0])).length > 0"
            class="detail-table-button-bar" bar-class="detail-table-button-bar"
            :buttons="rowActionButtons(getDetailTableButtonBarButtons(detailTablesConfig[0]))"
            :label="btn => getDetailTableButtonLabel(btn, 0)"
            :disabled="!hasMasterRowSelection"
            :button-disabled="inlineAddButtonDisabled(0, !hasMasterRowSelection)"
            @action="btn => handleDetailTableButtonClick(detailTablesConfig[0], btn, 0)" />

          <!-- 右侧数据表格 -->
          <el-form :ref="(form: any) => inlineForms[0] = form" :model="inlineIndex === 0 ? inlineFormModelFor(inline) : undefined"
            :rules="inlineIndex === 0 ? inlineFormRulesFor(inline) : undefined" :validate-on-rule-change="false" @submit.prevent>
          <InlineAddBar v-if="inline?.adding && inlineIndex === 0" :count="inline.entries?.length || 1"
            :filled-count="filledInlineEntries(inline).length" :saving="inlineSaving"
            @add="addInlineRow" @save="saveInline" @cancel="cancelInline" />
          <el-table
            :data="inlineRows(getDetailTableData(detailTablesConfig[0]), 0)" @sort-change="sortDetail(0, $event)"
            :cell-style="cellColorStyle(detailTablesConfig[0]?.columnList)"
            v-loading="detailTableLoadingMap[0]"
            border
            stripe
            class="detail-table"
            :row-class-name="inlineRowClass"
            @selection-change="(rows: any[]) => handleDetailTableSelectionChange(0, rows)"
            @row-click="(row: any, column: any) => handleInlineRowClick(row, column)"
            @row-dblclick="(row: any, column: any) => handleInlineDblClick(row, column, 0)"
          >
            <el-table-column type="selection" width="55" v-if="detailTablesConfig[0]?.enableCheckbox === 1 || hasBatchButton(detailTablesConfig[0])" />
            <el-table-column
              v-for="col in getDetailTableDisplayColumns(detailTablesConfig[0])"
              :key="col.field"
              :prop="col.field" :sortable="!inline && col.isSortable !== false ? 'custom' : false"
              :label="getDetailTableColumnLabel(col, 0)"
              :show-overflow-tooltip="detailTablesConfig[0].buttonList?.some(btn => btn.inlineEdit)"
              :width="col.width"
              align="center"
            >
              <template #default="{ row }">
                <InlineEditCell v-if="inlineEditing(row, 0) && inline!.editable.has(col.field)"
                  v-model="inlineEntry(row)!.draft[col.field]" :col="col" :remark="inline!.remarks[col.field]"
                  :prop="inlineCellProp(inline, inlineEntry(row), col.field)"
                  :rules="inlineCellRules(inline, inlineEntry(row), col.field)"
                  :options="getDictionaryData(col.field, 0)" />
                <span v-else-if="col.controlTypeCode === 'ControlType_Boolean' ">
                  <el-tag :type="row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? 'success' : 'info'">
                    {{ row[col.field] === 1 || row[col.field] === '1' || row[col.field] === true ? '是' : '否' }}
                  </el-tag>
                </span>
                <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
                <span v-else>{{ formatCellValue(row, col, 0) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" class-name="dialog-row-actions" width="240" fixed="right" align="center" v-if="visibleDetailRowButtons(detailTablesConfig[0]).length > 0 || inlineIndex === 0">
              <template #default="{ row }">
                <template v-if="inlineEditing(row, 0)">
                  <template v-if="showInlineSaveCancel()">
                    <el-button link type="primary" :loading="inlineSaving" @click.stop="saveInline">保存</el-button>
                    <el-button link :disabled="inlineSaving" @click.stop="cancelInline">取消</el-button>
                  </template>
                  <el-button v-else link type="danger" :disabled="inlineSaving" @click.stop="removeInlineRow(row)">移除</el-button>
                </template>
                <el-button v-else :disabled="!!inline"
                  v-for="btn in visibleDetailRowButtons(detailTablesConfig[0])"
                  :key="btn.buttonCode"
                  v-bind="dialogRowButtonProps(btn)"
                  size="small"
                  @click="handleDetailTableRowButtonClick(detailTablesConfig[0], btn, row, 0)"
                >
                  <el-icon><component :is="menuButtonIcon(btn)" /></el-icon>
                  {{ getDetailTableButtonLabel(btn, 0) }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          </el-form>

          <!-- 右侧分页 -->
          <el-pagination :disabled="!!inline"
            v-if="isDetailTablePaginationEnabled(0) && detailTablePagination[0]"
            v-model:current-page="detailTablePagination[0].current"
            v-model:page-size="detailTablePagination[0].size"
            :total="detailTablePagination[0].total || 0"
            :page-sizes="PAGE_SIZES"
            layout="sizes, prev, pager, next, total"
            @size-change="(size: number) => handleDetailSizeChange(0, size)"
            @current-change="(page: number) => handleDetailPageChange(0, page)"
            background
            style="margin-top: 12px; justify-content: flex-end;"
          />
        </el-card>
      </el-col>
    </el-row>

    </div>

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
        <DialogFormFields :form-columns="formColumns" :edit-form="editForm" :dialog-mode="dialogMode"
          :get-column-label-for-form="getColumnLabelForForm" :get-dictionary-data="getEditDialogOptions" />
      </el-form>
      <template #footer>
        <el-button icon="Close" @click="handleCancelEditDialog">取消</el-button>
        <el-button icon="Check" v-if="dialogMode !== 'view'" type="primary" @click="handleSaveEdit">确定</el-button>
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
        <DialogFormFields :form-columns="getDetailTableFormColumns(detailTablesConfig[currentDetailTableIndex])"
          :edit-form="detailEditForm" :dialog-mode="detailDialogMode"
          :get-column-label-for-form="col => getDetailTableColumnLabel(col, currentDetailTableIndex)"
          :get-dictionary-data="getDetailEditDialogOptions" />
      </el-form>
      <template #footer>
        <el-button icon="Close" @click="showDetailEditDialog = false">取消</el-button>
        <el-button icon="Check" v-if="detailDialogMode !== 'view'" type="primary" @click="handleDetailSaveEdit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 自定义弹窗 -->
    <el-dialog
      v-if="customDialogConfig"
      class="button-page-dialog"
      append-to-body
      v-model="showCustomDialog"
      :title="customDialogConfig.pageTitle || '自定义弹窗'"
      :width="customDialogConfig.pageWidth || '60%'"
      :fullscreen="customDialogConfig.fullscreen || false"
      :destroy-on-close="true"
      :close-on-click-modal="false"
    >
      <ButtonPageContent
        v-if="showCustomDialog"
        :page-config="customDialogConfig"
        :parent-data="customDialogData"
        :is-fullscreen="customDialogConfig.fullscreen || false"
        @close="showCustomDialog = false"
      />
    </el-dialog>

    <ButtonFormDialog v-model="operationVisible" :config="operationConfig"
      :parent-data="props.parentData"
      :submitting="operationBusy" @submit="submitOperation" />
  </div>
  <el-dialog v-if="batch" :model-value="true" title="批量编辑" width="440px" append-to-body
    :before-close="() => { if (!batchBusy) batch = undefined }">
    <p>将统一修改已选的 {{ batch.rows.length }} 行</p>
    <el-select v-model="batch.field" value-key="field" @change="batch.value = null">
      <el-option v-for="col in batch.fields" :key="col.field" :value="col" :label="col.columnName || col.field" />
    </el-select>
    <InlineEditCell :key="batch.field.field" v-model="batch.value" :col="batch.field"
      :options="getDictionaryData(batch.field.field, batch.index)" />
    <template #footer>
      <el-button icon="Close" :disabled="batchBusy" @click="batch = undefined">取消</el-button>
      <el-button icon="Check" type="primary" :loading="batchBusy" @click="submitBatch">确认修改</el-button>
    </template>
  </el-dialog>
  <PageExportDialog ref="exportDialog" :get-dictionary-data="getDictionaryData" />
</template>

<script setup lang="ts">
import { inlineFailure, showFailure } from '@/utils/requestError'
import PageSearchFields from '@/modules/system/components/PageSearchFields.vue'
import DialogFormFields from '@/modules/system/components/DialogFormFields.vue'
import { dialogEditRow, dialogFormRules } from '@/modules/system/composables/dialogForm'
import InlineEditCell from '@/modules/system/components/InlineEditCell.vue'
import InlineAddBar from '@/modules/system/components/InlineAddBar.vue'
import ColorValue from '@/modules/system/components/ColorValue.vue'
import { validateColumn } from '@/modules/system/composables/columnValidation'
import { cellColorStyle } from '@/modules/system/cellColor'
import { dialogRowButtonProps, menuButtonIcon } from '@/modules/system/menuButtonStyle'
import PageToolbar from '@/modules/system/components/PageToolbar.vue'
import { useButtonOperation } from '@/modules/system/composables/useButtonOperation'
import { createButtonAction } from '@/modules/system/composables/buttonAction'
import { hasButtonApi, hasButtonSql, hasButtonStoredProcedure } from '@/modules/system/composables/buttonApi'
import PageExportDialog from '@/modules/system/components/PageExportDialog.vue'
import { detailScope, exportKey } from '@/modules/system/composables/exportScope'
import { queryPage } from '@/modules/system/composables/pageData'
import { DEFAULT_PAGE_SIZE, PAGE_SIZES } from '@/modules/system/composables/pageSize'
import { appendInlineAddRow, canLeaveInlineEdit, createInlineBusyNotice, createInlineEdit, filledInlineEntries, findInlineEntry, inlineCellProp, inlineCellRules, inlineEditRows, inlineFormModelFor, inlineFormRulesFor, inlineParams, isInlineDraftChanged, removeInlineAddEntry, resolveInlineDblClick, resolveInlineRowClick, rowActionButtons, saveInlineAddEntries } from '@/modules/system/composables/inlineEdit'
import { ref, computed, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/store/modules/user'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageFilters } from '@/modules/system/composables/pageFilters'
import { parseFormFields, useDetailTable } from '@/modules/system/composables/useDetailTable'
import { usePageOptions } from '@/modules/system/composables/usePageOptions'
import { tableSort, type SortChange } from '@/modules/system/composables/tableSort'
import { useDetailRows } from '@/modules/system/composables/useDetailRows'
import { menuApi } from '@/modules/system/api/menu'
import type { ButtonPageConfig, ButtonConfig } from '@/modules/system/api/menu'
import { useLocaleStore } from '@/store/modules/locale'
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
const { t } = useI18n()
const route = useRoute()

// 引入 locale store
const localeStore = useLocaleStore()
const { getI18nText } = localeStore

// 响应式数据
const loading = ref(false)
const tableData = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(props.pageConfig.defaultPageSize || DEFAULT_PAGE_SIZE)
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

// 当前选中的主表行
const selectedMasterRow = ref<any>(null)

// 树表关联相关
const treeData = ref<any[]>([])
const selectedTreeNode = ref<any>(null)
const treeLoading = ref(false)
const treeRef = ref()

// 从表激活Tab索引
const activeDetailTabIndex = ref('0')

// 页面配置（用于模板中访问）
const pageConfig = computed(() => props.pageConfig)

// 页面类型
const pageType = computed(() => props.pageConfig.pageType || 'simple')

// 列配置（用于表格显示）
const columns = computed(() => {
  return props.pageConfig.columnList || []
})
const treeStyle = computed(() => cellColorStyle(columns.value))

// 表单字段配置（只使用按钮的 formFields）
const formColumns = computed(() => parseFormFields(currentButton.value?.formFields))

const editFormRules = computed(() => dialogFormRules(formColumns.value))

// 可见列（过滤隐藏列）
const visibleColumns = computed(() => {
  return columns.value.filter((col: any) => !col.isHidden)
})

// 按钮配置（按当前用户按钮权限过滤，避免无权按钮在弹窗内误显示）
const userStore = useUserStore()
const allButtons = computed(() => {
  return (props.pageConfig.buttonList || []).filter(btn =>
    btn.typeCode !== 'ButtonType_ViewButton' && (!btn.id || userStore.hasButtonPermission(String(btn.id)))
  )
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
const visibleRowButtons = computed(() => rowActionButtons(rowButtons.value))
function visibleDetailRowButtons(detailTable: any) {
  return rowActionButtons(getDetailTableRowButtons(detailTable))
}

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

// 获取列标签（用于表单，支持多语言）
// 获取列标签（用于表单，支持多语言）
const getColumnLabelForForm = (col: any) => {
  const label = getColumnLabel(col)
  // 如果标签为空，返回字段名作为备选
  if (!label || label.trim() === '') {
    return col.field || '未命名'
  }
  return label
}

// ==================== 主从表/树表关联计算属性 ====================

// 从表配置列表
const detailTablesConfig = computed(() => {
  return props.pageConfig.detailTables || []
})

const {
  rows: detailTableDataMap, loading: detailTableLoadingMap, selection: detailTableSelection,
  pagination: detailTablePagination, sorts: detailSorts, reset: resetDetailRows, load: loadDetailTableData,
  loadAll: loadAllDetails, changeSort: sortDetail, changePage: handleDetailPageChange, changeSize: handleDetailSizeChange
} = useDetailRows({
  tables: detailTablesConfig, menuId: () => getCurrentMenuId(),
  parent: () => currentPageType.value === 'tree_table' ? selectedTreeNode.value : selectedMasterRow.value,
  dialog: () => ({ parentButtonCode: props.buttonCode, locale: localeStore.locale })
})

const {
  preload: preloadDataSources, loadButton: loadButtonDataSources,
  options: getDictionaryData, buttonOptions: getButtonDictionaryData,
  format: formatCellValue
} = usePageOptions(() => ({
  menuId: getCurrentMenuId(), parentButtonCode: props.buttonCode, parentData: props.parentData, dialog: true,
  main: columns.value, details: detailTablesConfig.value
}))

const getEditDialogOptions = (field: string) => getButtonDictionaryData(
  currentButton.value?.buttonCode || currentButton.value?.typeCode,
  field
)
const getDetailEditDialogOptions = (field: string) => getButtonDictionaryData(
  currentDetailButton.value?.buttonCode || currentDetailButton.value?.typeCode,
  field,
  currentDetailTableIndex.value >= 0 ? currentDetailTableIndex.value : undefined
)

watch(showEditDialog, (visible) => {
  if (!visible || !currentButton.value) return
  void loadButtonDataSources(currentButton.value)
})

watch(showDetailEditDialog, (visible) => {
  if (!visible || !currentDetailButton.value || currentDetailTableIndex.value < 0) return
  void loadButtonDataSources(currentDetailButton.value, currentDetailTableIndex.value)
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

function reloadMaster() {
  if (inline.value) return
  selectedRows.value = []
  selectedMasterRow.value = null
  resetDetailRows()
  void refreshData()
}

// 查询
const handleSearch = () => {
  currentPage.value = 1
  reloadMaster()
}

const handleResetSearch = () => {
  if (inline.value) return
  searchForm.value = {}
  currentPage.value = 1
  reloadMaster()
}

// 按当前查询条件刷新最新数据
const handleRefresh = () => {
  reloadMaster()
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

  Object.assign(params, pageFilters(searchForm.value, columns.value))

  return params
}

// 加载数据
const exportDialog = ref<InstanceType<typeof PageExportDialog>>()
let pageVersion = 0
const loadData = async () => {
  if (inline.value) return
  const version = ++pageVersion
  loading.value = true
  try {
    const params = buildQueryParams()

    const responseData = await queryPage({
      menuId: getCurrentMenuId(),
      parentButtonCode: props.buttonCode,
      pageNum: currentPage.value,
      pageSize: pageSize.value || DEFAULT_PAGE_SIZE,
      params: params, // 使用数据映射构建的参数
      sortField: masterSort.value?.sortField || props.pageConfig.sortField,
      sortOrder: masterSort.value?.sortOrder || (props.pageConfig.sortOrder || 'asc').toUpperCase() as any,
      locale: localeStore.locale, // 传递当前语言
      i18nConfig: props.i18nConfig && props.buttonCode ? JSON.stringify({
        buttons: {
          [props.buttonCode]: props.i18nConfig.buttons?.[props.buttonCode]
        }
      }) : undefined // 传递弹窗按钮的 i18n 配置（转换为 JSON 字符串）
    })

    if (version !== pageVersion) return
    tableData.value = responseData.records
    total.value = responseData.total

    // 主从表页面：打开弹窗时默认不加载从表数据
    // 从表数据仅在用户单击主表行时加载（由 handleMasterRowClick 处理）
  } catch (error: any) {
    if (version === pageVersion) showFailure(error, '加载数据失败')
  } finally {
    if (version === pageVersion) loading.value = false
  }
}
// 加载树表数据（左侧树）
let treeVersion = 0
const loadTreeData = async () => {
  if (inline.value) return
  if (currentPageType.value !== 'tree_table') return
  if (!props.pageConfig.sqlText) return

  treeLoading.value = true
  const version = ++treeVersion
  try {
    const response = await menuApi.queryDynamicData({
      menuId: getCurrentMenuId(),
      parentButtonCode: props.buttonCode,
      pageNum: 1,
      pageSize: 200,
      locale: localeStore.locale
    })

    const responseData = (response as any).data || response
    const records = responseData.records || responseData || []

    // 构建树形结构
    if (version !== treeVersion) return
    treeData.value = buildTreeStructure(records)
  } catch (error: any) {
    if (version !== treeVersion) return
    console.error('[ButtonPageContent] 加载树数据失败:', error)
    showFailure(error, '加载树数据失败')
  } finally {
    if (version === treeVersion) treeLoading.value = false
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
  if (!leaveInlineEditIfClean()) return
  resetDetailRows()
  selectedTreeNode.value = node
  // 加载从表数据（右侧列表）
  if (hasDetailTables.value) {
    loadDetailTableData(0)
  }
}

// 处理主表行点击（主从表页面）
const handleMasterRowClick = (row: any, column?: any) => {
  if (!settleInlineRowClick(row, column)) return
  resetDetailRows()
  selectedMasterRow.value = row
  void loadAllDetails()
}


// ==================== 从表相关方法 ====================

// 获取从表标签
const getDetailTableLabel = (detailTable: any, dtIndex: number) => {
  return detailTable.tableLabel || `从表${dtIndex + 1}`
}

const {
  getDetailTableData, getDetailTableDisplayColumns, getDetailTableButtonBarButtons, getDetailTableRowButtons
} = useDetailTable({
  tables: detailTablesConfig,
  rows: detailTableDataMap,
  canUse: userStore.hasButtonPermission,
  inlineContext: true
})

const detailFormFields = computed(() => parseFormFields(currentDetailButton.value?.formFields))
const getDetailTableFormColumns = (_detailTable: any) => detailFormFields.value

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

// 判断从表是否启用分页
const isDetailTablePaginationEnabled = (dtIndex: number) => {
  const detailTable = detailTablesConfig.value[dtIndex]
  return detailTable?.enablePagination === 1
}

// 处理从表选择变化
const handleDetailTableSelectionChange = (dtIndex: number, rows: any[]) => {
  detailTableSelection.value[dtIndex] = rows
}

// 处理从表按钮栏按钮点击
const inline = ref<ReturnType<typeof createInlineEdit>>()
const inlineSaving = ref(false)
const inlineForms: Record<number, import('element-plus').FormInstance | undefined> = {}
const inlineIndex = computed(() => inline.value ? inline.value.detail?.detailTableIndex ?? -1 : undefined)
const noticeInlineBusy = createInlineBusyNotice()

function warnInlineBusy() {
  if (noticeInlineBusy()) ElMessage.warning('请先保存或取消当前行')
}

function inlineLeaveOptions(row: any, column: any) {
  const edit = inline.value
  return {
    editing: !!edit,
    editingRow: edit ? (findInlineEntry(edit, row)?.row ?? edit.row) : undefined,
    row,
    column,
    dirty: edit ? isInlineDraftChanged(edit) : false,
    adding: !!edit?.adding,
    saving: inlineSaving.value,
    edit
  }
}

function inlineEntry(row: any) {
  return inline.value ? findInlineEntry(inline.value, row) : null
}

function inlineEditing(row: any, index: number) {
  return !!inline.value && inlineIndex.value === index && !!inlineEntry(row)
}

function showInlineSaveCancel() {
  return !inline.value?.adding || (inline.value.entries?.length ?? 1) <= 1
}

function inlineAddButtonDisabled(index: number, extraDisabled = false) {
  if (!inline.value?.adding) return extraDisabled ? () => true : undefined
  return (btn: ButtonConfig) => extraDisabled || !(inlineIndex.value === index
    && btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit && inline.value?.button.buttonCode === btn.buttonCode)
}

function inlineAddCheckZeroTotal(button: ButtonConfig) {
  const sql = button.sqlText?.trim().replace(/;$/, '')
  return !hasButtonApi(button) && !hasButtonStoredProcedure(button) && !!sql && !sql.includes(';')
}

async function reloadInlineTable(detail?: { detailTableIndex: number }) {
  if (detail) await loadDetailTableData(detail.detailTableIndex)
  else {
    selectedMasterRow.value = null
    resetDetailRows()
    await loadData()
  }
}

async function cancelInline() {
  const edit = inline.value
  if (!edit || inlineSaving.value) return
  const needReload = !!edit.partialSaved
  const detail = edit.detail
  inline.value = undefined
  if (needReload) await reloadInlineTable(detail)
}

function addInlineRow() {
  if (!inline.value?.adding || inlineSaving.value) return
  appendInlineAddRow(inline.value)
}

function removeInlineRow(row: any) {
  const edit = inline.value
  if (!edit?.adding || inlineSaving.value) return
  if (removeInlineAddEntry(edit, row)) {
    cancelInline()
    return
  }
  inlineForms[inlineIndex.value!]?.clearValidate()
}

async function validateFilledInline(form: import('element-plus').FormInstance, edit: NonNullable<typeof inline.value>) {
  form.clearValidate()
  const filled = filledInlineEntries(edit)
  if (!filled.length) {
    ElMessage.warning('没有可保存的数据，请至少填写一行')
    return null
  }
  const paths = filled.flatMap(entry => [...edit.editable].map(field => inlineCellProp(edit, entry, field)))
  try {
    const result = await form.validateField(paths)
    if (result === false) return null
  } catch {
    return null
  }
  return filled
}

function settleInlineRowClick(row: any, column: any) {
  const result = resolveInlineRowClick(inlineLeaveOptions(row, column))
  if (result.action === 'busy') {
    warnInlineBusy()
    return false
  }
  if (result.action === 'keep') return false
  if (result.action === 'cancel') cancelInline()
  return true
}

function leaveInlineEditIfClean() {
  if (!inline.value) return true
  if (!canLeaveInlineEdit(inline.value, inlineSaving.value)) {
    warnInlineBusy()
    return false
  }
  inline.value = undefined
  return true
}

function handleInlineRowClick(row: any, column: any) {
  settleInlineRowClick(row, column)
}

function inlineRows(rows: any[], index: number) {
  return inline.value?.adding && inlineIndex.value === index ? [...inlineEditRows(inline.value), ...rows] : rows
}

function inlineRowClass({ row }: { row: any }) {
  return inline.value && findInlineEntry(inline.value, row) ? 'inline-editing-row' : ''
}

function handleInlineDblClick(row: any, column: any, index?: number) {
  const table = index == null ? undefined : detailTablesConfig.value[index]
  if (index != null && !table) return
  const buttons = table
    ? [...getDetailTableRowButtons(table), ...getDetailTableButtonBarButtons(table)]
    : [...rowButtons.value, ...toolbarButtons.value]
  const edit = inline.value
  const result = resolveInlineDblClick({
    buttons, column, row, editing: !!edit, editingRow: edit ? (findInlineEntry(edit, row)?.row ?? edit.row) : undefined,
    loading: loading.value || (index != null && detailTableLoadingMap.value[index]),
    canUse: id => userStore.hasButtonPermission(id),
    dirty: edit ? isInlineDraftChanged(edit) : false,
    adding: !!edit?.adding,
    saving: inlineSaving.value
  })
  if (result.action === 'busy') {
    warnInlineBusy()
    return
  }
  if (result.action === 'edit') startInline(result.button, row, index)
}

function startInline(btn: ButtonConfig, row?: any, index?: number) {
  if (inline.value?.adding && btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit
      && inline.value.button.buttonCode === btn.buttonCode && (inline.value.detail?.detailTableIndex ?? -1) === (index ?? -1)) {
    appendInlineAddRow(inline.value)
    return true
  }
  if (inline.value && inline.value.row !== row) {
    if (!leaveInlineEditIfClean()) return true
  }
  if (inline.value) return true
  if (!btn.inlineEdit || !['ButtonType_AddButton', 'ButtonType_EditButton'].includes(btn.typeCode)) return false
  if (loading.value || (index != null && detailTableLoadingMap.value[index])) return true
  const table = index == null ? undefined : detailTablesConfig.value[index]
  const selected = index == null ? selectedRows.value : detailTableSelection.value[index] || []
  if (!row && btn.typeCode === 'ButtonType_EditButton' && selected.length !== 1) {
    ElMessage.warning('请选择一行数据')
    return true
  }
  try {
    const parent = currentPageType.value === 'tree_table' ? selectedTreeNode.value : selectedMasterRow.value
    inline.value = createInlineEdit(btn, table?.columnList || columns.value, row || selected[0], getCurrentMenuId(),
      index == null ? undefined : { detailTableIndex: index, dataMapping: table?.dataMapping || [] }, parent)
  } catch (error) {
    ElMessage.warning((error as Error).message)
  }
  return true
}

async function saveInline() {
  const edit = inline.value
  if (!edit || inlineSaving.value) return
  inlineSaving.value = true
  try {
    const form = inlineForms[inlineIndex.value!]
    if (!form) return
    if (edit.adding) {
      if (!await validateFilledInline(form, edit) || inline.value !== edit) return
      const result = await saveInlineAddEntries({
        edit,
        execute: params => executeButtonAction(edit.button, params, edit.menuId, edit.detail),
        checkZeroTotal: inlineAddCheckZeroTotal(edit.button),
        isStillActive: () => inline.value === edit,
        errorText: error => (error as Error)?.message || '保存失败'
      })
      if (result.status === 'stale' || inline.value !== edit) return
      if (result.status === 'empty') {
        ElMessage.warning('没有可保存的数据，请至少填写一行')
        return
      }
      if (result.status === 'success') {
        inline.value = undefined
        ElMessage.success(result.saved === 1 && result.skipped === 0 ? '保存成功'
          : result.skipped > 0 ? `已保存 ${result.saved} 条，跳过 ${result.skipped} 条空行`
          : `已保存 ${result.saved} 条`)
        await reloadInlineTable(edit.detail)
        return
      }
      if (result.error instanceof Error) inlineFailure(result.error)
      ElMessage.error({
        message: result.saved > 0
          ? `已保存 ${result.saved} 条，第 ${result.failedRow} 行保存失败：${result.message}`
          : `第 ${result.failedRow} 行保存失败：${result.message}`,
        showClose: true,
        duration: 5000
      })
      return
    }
    if (!await form.validate().catch(() => false)) return
    await executeButtonAction(edit.button, inlineParams(edit), edit.menuId, edit.detail)
    inline.value = undefined
    ElMessage.success('保存成功')
    await reloadInlineTable(edit.detail)
  } catch (error) {
    ElMessage.error((error as Error).message || '保存失败')
  } finally {
    inlineSaving.value = false
  }
}

const handleDetailTableButtonClick = (detailTable: any, btn: any, dtIndex: number) => {
  if (startInline(btn, undefined, dtIndex)) return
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
    handleDetailTableExport(detailTable, dtIndex, btn)
    return
  }

  // 处理批量编辑按钮
  if (btn.typeCode === 'ButtonType_BatchEditButton') {
    const selectedRows = detailTableSelection.value[dtIndex] || []
    if (selectedRows.length === 0) {
      ElMessage.warning('请先选择要批量操作的数据')
      return
    }
    openBatch(detailTable, dtIndex, btn, selectedRows)
    return
  }

  // 处理删除/软删除按钮
  if (btn.typeCode === 'ButtonType_DeleteButton') {
    const selected = detailTableSelection.value[dtIndex] || []
    if (selected.length === 0) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }
    void handleDetailTableDelete(detailTable, btn, dtIndex, selected)
    return
  }

  if (btn.typeCode === 'ButtonType_SoftDeleteButton') {
    const selected = detailTableSelection.value[dtIndex] || []
    if (selected.length === 0) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }
    void handleDetailTableSoftDelete(detailTable, btn, dtIndex, selected)
    return
  }

  // 处理自定义操作按钮
  if (btn.typeCode === 'ButtonType_OperationButton') {
    void handleOperationButtonClick(btn, dtIndex)
    return
  }

  // 处理自定义弹窗按钮
  if (btn.typeCode === 'ButtonType_CustomDialog' && btn.pageConfig) {
    // 获取当前主表行数据用于数据映射
    const parentRow = selectedMasterRow.value || (selectedRows.value.length > 0 ? selectedRows.value[0] : null)
    openCustomDialog(btn.pageConfig, parentRow)
    return
  }

  ElMessage.info(`从表按钮操作：${btn.buttonName || btn.buttonCode}`)
}

// 处理从表行按钮点击
const handleDetailTableRowButtonClick = (detailTable: any, btn: any, row: any, dtIndex: number) => {
  if (startInline(btn, row, dtIndex)) return
  if (btn.typeCode === 'ButtonType_ExportButton') return handleDetailTableExport(detailTable, dtIndex, btn, row)
  // 处理自定义弹窗按钮
  if (btn.typeCode === 'ButtonType_CustomDialog' && btn.pageConfig) {
    // 传递从表行数据用于数据映射
    openCustomDialog(btn.pageConfig, row)
    return
  }

  // 处理编辑按钮
  if (btn.typeCode === 'ButtonType_EditButton') {
    openDetailEditDialog(detailTable, dtIndex, 'edit', row, btn)
    return
  }

  // 处理删除按钮
  if (btn.typeCode === 'ButtonType_DeleteButton') {
    const selected = detailTableSelection.value[dtIndex] || []
    void handleDetailTableDelete(detailTable, btn, dtIndex, selected.length > 0 ? selected : [row])
    return
  }

  // 处理软删除按钮
  if (btn.typeCode === 'ButtonType_SoftDeleteButton') {
    const selected = detailTableSelection.value[dtIndex] || []
    void handleDetailTableSoftDelete(detailTable, btn, dtIndex, selected.length > 0 ? selected : [row])
    return
  }

  // 处理自定义操作按钮
  if (btn.typeCode === 'ButtonType_OperationButton') {
    void handleOperationButtonClick(btn, dtIndex, row)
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
      } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
  detailEditFormRules.value = dialogFormRules(getDetailTableFormColumns(detailTable))

  showDetailEditDialog.value = true
}

/**
 * 处理从表删除
 */
const handleDetailTableDelete = async (detailTable: any, btn: ButtonConfig, dtIndex: number, rows: any[]) => {
  const targets = [...rows]
  if (targets.length === 0) {
    ElMessage.warning('请先选择要删除的数据')
    return
  }
  if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
    ElMessage.error('未配置删除API或SQL或存储过程')
    return
  }
  const menuId = getCurrentMenuId()
  if (!menuId) {
    ElMessage.error(t('message.loadDataFailed'))
    return
  }
  try {
    const label = detailTable.tableLabel || '数据'
    const message = targets.length > 1 ? `确定要删除选中的 ${targets.length} 条${label}吗？` : `确定要删除这条${label}吗？`
    await ElMessageBox.confirm(message, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await executeDeleteAction(btn, targets, menuId, {
      detailTableIndex: dtIndex,
      dataMapping: detailTable.dataMapping || []
    })
    ElMessage.success('删除成功')

    detailTableSelection.value[dtIndex] = []
    await loadDetailTableData(dtIndex)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('[ButtonPageContent] 从表删除失败:', error)
      showFailure(error, '删除失败')
    }
  }
}

/**
 * 处理从表软删除
 */
const handleDetailTableSoftDelete = async (detailTable: any, btn: ButtonConfig, dtIndex: number, rows: any[]) => {
  const targets = [...rows]
  if (targets.length === 0) {
    ElMessage.warning('请先选择要删除的数据')
    return
  }
  if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
    ElMessage.error('未配置软删除API或SQL或存储过程')
    return
  }
  const menuId = getCurrentMenuId()
  if (!menuId) {
    ElMessage.error(t('message.loadDataFailed'))
    return
  }
  try {
    const label = detailTable.tableLabel || '数据'
    const message = targets.length > 1 ? `确定要软删除选中的 ${targets.length} 条${label}吗？` : `确定要软删除这条${label}吗？`
    await ElMessageBox.confirm(message, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await executeDeleteAction(btn, targets, menuId, {
      detailTableIndex: dtIndex,
      dataMapping: detailTable.dataMapping || []
    })
    ElMessage.success('软删除成功')

    detailTableSelection.value[dtIndex] = []
    await loadDetailTableData(dtIndex)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      console.error('[ButtonPageContent] 从表软删除失败:', error)
      showFailure(error, '软删除失败')
    }
  }
}

/**
 * 处理从表导出
 */
function detailParent() {
  const row = currentPageType.value === 'tree_table' ? selectedTreeNode.value : selectedMasterRow.value
  return { ...row, ...row?.data }
}

function handleDetailTableExport(table: any, index: number, btn: any, row?: any) {
  if (detailTableLoadingMap.value[index]) return
  const page = detailTablePagination.value[index]
  exportDialog.value?.open(btn, detailScope(table, index, detailParent(), {
    menuId: getCurrentMenuId(), parentButtonCode: props.buttonCode,
    rows: detailTableDataMap.value[index] || [], selected: row ? [row] : detailTableSelection.value[index] || [],
    current: page?.current || 1, size: page?.size || DEFAULT_PAGE_SIZE, ...detailSorts.value[index]
  }))
}

function openMasterExport(btn: ButtonConfig, row?: any) {
  if (loading.value) return
  exportDialog.value?.open(btn, {
    menuId: getCurrentMenuId(), parentButtonCode: props.buttonCode, params: buildQueryParams(),
    pageName: props.pageConfig.pageTitle || '导出', primaryKey: exportKey(props.pageConfig.columnList),
    current: currentPage.value, size: pageSize.value, detailCount: detailTablesConfig.value.length,
    rows: tableData.value, selected: row ? [row] : selectedRows.value,
    sortField: masterSort.value?.sortField || props.pageConfig.sortField,
    sortOrder: masterSort.value?.sortOrder || props.pageConfig.sortOrder
  })
}

const batch = ref<any>()
const batchBusy = ref(false)

const hasBatchButton = (table: any) => table?.buttonList?.some((b: any) => b.typeCode === 'ButtonType_BatchEditButton')

function openBatch(table: any, index: number, btn: any, rows: any[]) {
  const key = table.columnList?.find((col: any) => col.isPrimaryKey)?.field || 'id'
  const assignments = String(btn.sqlText || btn.url || '').split(/\bwhere\b/i)[0]
  const parameters = new Set(Array.from(assignments.matchAll(/#\{(\w+)\}/g), match => match[1]))
  const fields = (table.columnList || []).filter((col: any) =>
    parameters.has(col.field) &&
    col.field !== key && !col.isReadonly && !col.isHidden && col.controlTypeCode !== 'ControlType_Password'
    && !table.dataMapping?.some((m: any) => m.targetField === col.field))
  if (!fields.length || rows.some(row => row[key] == null)) return ElMessage.warning('请检查主键及可编辑列配置')
  batch.value = { index, btn, rows: [...rows], parent: detailParent(), fields, field: fields[0], value: null }
}

async function submitBatch() {
  if (batchBusy.value) return
  const { index, btn, rows, parent, field, value } = batch.value
  try {
    validateColumn(field, value)
  } catch (error: any) { return ElMessage.warning(error.message) }
  if (value == null) return ElMessage.warning('请输入新值')
  batchBusy.value = true
  try {
    await menuApi.updateDetailBatch(rows.map((row: any) => ({
      menuId: getCurrentMenuId(), parentButtonCode: props.buttonCode, detailTableIndex: index,
      buttonCode: btn.buttonCode, parentData: parent,
      params: { ...row, [field.field]: Array.isArray(value) ? value.join(',') : value }
    })))
    batch.value = undefined
    ElMessage.success('已更新 ' + rows.length + ' 行')
    await loadDetailTableData(index)
  } finally { batchBusy.value = false }
}

/**
 * 打开自定义弹窗
 * @param pageConfig 弹窗页面配置
 * @param rowData 父页面行数据（用于数据映射）
 */
const openCustomDialog = (pageConfig: any, rowData: any = null) => {
  // 应用数据映射
  if (pageConfig.dataMapping && rowData) {
    const mappedData: Record<string, any> = {}
    let mappings: any[] = []
    try {
      // 尝试解析 JSON 字符串
      mappings = typeof pageConfig.dataMapping === 'string'
        ? JSON.parse(pageConfig.dataMapping)
        : pageConfig.dataMapping
    } catch (e) {
      console.error('[ButtonPageContent] dataMapping 解析失败:', e)
      mappings = []
    }

    mappings.forEach((mapping: any) => {
      const { sourceField, targetField } = mapping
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

      if (sourceValue !== undefined && sourceValue !== null) {
        mappedData[targetField] = sourceValue
      }
    })
    customDialogData.value = mappedData
  } else {
    customDialogData.value = {}
  }

  // 设置弹窗配置
  // 确保 pageConfig 有 pageType，如果没有则默认为 simple
  const finalPageConfig = {
    ...pageConfig,
    pageType: pageConfig.pageType || 'simple'
  }

  customDialogConfig.value = finalPageConfig
  showCustomDialog.value = true
}

// ==================== 按钮操作辅助函数 ====================

/**
 * 判断按钮是否支持批量操作（使用 IN 子句）
 * 统一使用 IN 子句，不管是单选还是多选，简化逻辑
 * @param btn 按钮配置
 * @returns 是否支持批量操作
 */
const supportsBatchOperation = (btn: any): boolean => {
  // 只有使用 ${ids} 占位符的 SQL 删除/软删除按钮支持单次批量执行
  if (!hasButtonSql(btn)) return false
  if (btn.buttonConfigType === 'api') return false
  if (btn.buttonConfigType === 'procedure') return false
  if (btn.typeCode !== 'ButtonType_DeleteButton' && btn.typeCode !== 'ButtonType_SoftDeleteButton') return false

  return /\$\{ids\}/i.test(String(btn.sqlText || btn.url || ''))
}

/**
 * 统一执行删除/软删除操作：
 * - 支持 ${ids} 的 SQL、API、存储过程或单行删除时一次性提交；
 * - 多行且 SQL 仅使用单值占位符（如 #{id}）时逐行提交。
 */
const executeDeleteAction = async (
  btn: any,
  rows: any[],
  menuId: string,
  detail?: { detailTableIndex: number; dataMapping: any[] }
) => {
  if (supportsBatchOperation(btn) || hasButtonApi(btn) || hasButtonStoredProcedure(btn) || rows.length <= 1) {
    return await executeButtonAction(btn, rows, menuId, detail)
  }
  for (const item of rows) {
    await executeButtonAction(btn, detail ? item : ensurePrimaryKeyAsString(item), menuId, detail)
  }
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

const convertRowDataForEdit = (row: any) => dialogEditRow(row, formColumns.value)

const convertDetailRowDataForEdit = (row: any, dtIndex: number) => {
  const table = detailTablesConfig.value[dtIndex]
  return table ? dialogEditRow(row, getDetailTableFormColumns(table), true) : row
}

const executeButtonAction = createButtonAction(() => ({
  columns: props.pageConfig.columnList,
  details: detailTablesConfig.value,
  buttonFieldMapping: (props.pageConfig as any).buttonFieldMapping,
  master: selectedMasterRow.value,
  tree: selectedTreeNode.value,
  dialog: {
    menuId: getCurrentMenuId,
    buttonCode: props.buttonCode,
    parent: props.parentData,
    treeTable: currentPageType.value === 'tree_table'
  }
}))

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
const masterSort = ref<ReturnType<typeof tableSort>>()
function sortMaster(event: SortChange) {
  masterSort.value = tableSort(event)
  currentPage.value = 1
  reloadMaster()
}

const handleSizeChange = (size: number) => {
  pageSize.value = size
  reloadMaster()
}

const handleCurrentChange = (page: number) => {
  currentPage.value = page
  reloadMaster()
}

const {
  visible: operationVisible, config: operationConfig, busy: operationBusy,
  start: startOperation, submit: submitOperation
} = useButtonOperation({
  t: (key, params) => params ? t(key, params) : t(key),
  execute: (...args) => executeButtonAction(...args),
  menuId: getCurrentMenuId
})

function handleOperationButtonClick(btn: ButtonConfig, index?: number, row?: any) {
  const selected = index == null ? selectedRows.value : detailTableSelection.value[index] || []
  const selectedData = btn.selectionMode === 'none' ? []
    : selected.length ? selected
    : row ? [row] : []
  const scopeCols = index == null ? props.pageConfig?.columnList : detailTablesConfig.value[index]?.columnList
  const primaryKey = scopeCols?.find((col: any) => col.isPrimaryKey === true)?.field || 'id'
  return startOperation({
    button: btn,
    selectedData,
    title: btn.formDialogTitle || `操作 - ${getButtonLabel(btn)}`,
    parentButtonCode: props.buttonCode,
    detailTableIndex: index,
    dataMapping: index == null ? undefined : detailTablesConfig.value[index]?.dataMapping,
    primaryKey,
    confirm: btn.formDialogTitle ? () => ElMessageBox.confirm(
      btn.formDialogTitle!, getButtonLabel(btn), { type: 'warning' }
    ).then(() => true, () => false) : undefined,
    refresh: () => index == null ? refreshData() : loadDetailTableData(index)
  })
}

// ==================== 工具栏按钮点击

const handleButtonClick = async (btn: ButtonConfig) => {
  if (startInline(btn)) return
  // 设置当前操作的按钮
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_ExportButton':
      return openMasterExport(btn)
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
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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

        await executeDeleteAction(btn, selectedRows.value, menuId)

        ElMessage.success('删除成功')
        reloadMaster()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          showFailure(error, '操作失败')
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

        await executeDeleteAction(btn, selectedRows.value, menuId)

        ElMessage.success('软删除成功')
        reloadMaster()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          showFailure(error, '操作失败')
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
  if (startInline(btn, row)) return
  if (btn.typeCode === 'ButtonType_ExportButton') return openMasterExport(btn, row)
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
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
          editForm.value[col.field] = []
        } else {
          editForm.value[col.field] = ''
        }
      })
      // 再用实际数据覆盖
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

        await executeDeleteAction(btn, rowsToDelete, menuId)

        ElMessage.success(`成功删除 ${rowsToDelete.length} 条数据`)
        reloadMaster()
      } catch (error: any) {
        showFailure(error, '删除失败')
      }
      break

    case 'ButtonType_SoftDeleteButton': {
      const rowsToSoftDelete = selectedRows.value.length > 0 ? selectedRows.value : [row]

      try {
        await ElMessageBox.confirm(`确定要软删除选中的 ${rowsToSoftDelete.length} 条数据吗？`, '操作确认', {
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
          ElMessage.error('未配置软删除API或SQL或存储过程')
          return
        }

        await executeDeleteAction(btn, rowsToSoftDelete, menuId)

        ElMessage.success(`成功软删除 ${rowsToSoftDelete.length} 条数据`)
        reloadMaster()
      } catch (error: any) {
        showFailure(error, '软删除失败')
      }
      break
    }

    case 'ButtonType_OperationButton':
      await handleOperationButtonClick(btn, undefined, row)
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
  await preloadDataSources()
  await refreshData()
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
      await loadAllDetails()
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
      if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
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
      showFailure(error, '操作失败')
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
      if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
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
      showFailure(error, '操作失败')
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

.button-page-content :deep(.inline-editing-row) {
  position: relative;
  z-index: 2;
}

.button-page-content :deep(.inline-editing-row > td.el-table__cell) {
  overflow: visible;
}

.button-page-content :deep(.inline-editing-row .cell) {
  display: flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.button-page-content :deep(.inline-editing-row .cell:has(.inline-edit-cell)) {
  overflow: visible;
}

.button-page-content :deep(td.dialog-row-actions .cell) {
  display: flex;
  flex-flow: row nowrap;
  align-items: center;
  justify-content: safe center;
  gap: 12px;
  padding-inline: 6px;
  overflow-x: auto;

  .el-button {
    flex: none;
    margin-left: 0;
  }

  .el-button.is-link {
    padding-inline: 0;
    white-space: nowrap;
  }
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
    flex: 1;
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
