<template>
  <div class="system-data-page">
    <el-result v-if="configFailed" icon="error" :title="t('message.loadConfigFailed')">
      <template #extra>
        <el-button icon="Refresh" type="primary" @click="initializePage()">{{ t('workbench.retry') }}</el-button>
      </template>
    </el-result>
    <!-- 骨架屏加载状态 -->
    <div v-else-if="!menuConfig" class="loading-skeleton">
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
    <template v-else-if="menuConfig.pageType === 'tabs'">
      <el-tabs v-if="childMenus.length" class="combined-tabs" :key="props.menuId" type="border-card">
        <el-tab-pane v-for="child in childMenus" :key="child.id" :label="child.pageName" lazy>
          <SystemDataPage :menu-id="String(child.id)" :open-export-tasks="props.openExportTasks" />
        </el-tab-pane>
      </el-tabs>
      <el-empty v-else :description="sysText('没有可访问的子菜单')" />
    </template>
    <RecordEditor v-else-if="isEditor" :key="getMenuId()" :menu-id="getMenuId() || ''"
      :config="menuConfig" :options="getDictionaryData" />
    <div v-else class="page-content workspace-list" :class="{ horizontal, 'tree-page': isTreePage, 'tree-details': treeDetails }"
      :style="{ '--split': splitRatio + '%' }">
      <div v-if="horizontal" class="splitter" @pointerdown="startSplit" @pointermove="moveSplit" />
      <!-- 查询和按钮区域（树表关联页面不显示） -->
      <el-card v-if="!isTreePage && (searchableColumns.length || buttonBarButtons.length > 0)" shadow="never" class="search-card">
        <div class="search-form-wrapper">
          <el-form :inline="true" :model="searchForm" class="search-form" @submit.prevent>
            <PageSearchFields :columns="normalSearchColumns" :search-form="searchForm"
              :label="getColumnLabelForForm" :options="getDictionaryData" @submit="handleSearch" />
          </el-form>

          <!-- 右侧按钮组 -->
          <div class="search-actions">
            <!-- 查询和刷新按钮 -->
            <el-button data-agent-refresh class="wms-btn wms-btn--outline" @click="handleRefresh">
              <el-icon><Refresh /></el-icon>
              {{ t('common.refresh') }}
            </el-button>
            <el-button class="wms-btn wms-btn--solid" type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              {{ t('common.search') }}
            </el-button>
            <el-button class="wms-btn wms-btn--outline" @click="handleResetSearch">
              <el-icon><RefreshLeft /></el-icon>
              {{ t('common.reset') }}
            </el-button>
            <!-- 高级查询按钮 -->
            <el-button
              v-if="advancedSearchColumns.length"
              class="wms-btn"
              :class="showAdvancedSearch ? 'wms-btn--business' : 'wms-btn--outline'"
              :aria-expanded="showAdvancedSearch"
              @click="toggleAdvancedSearch"
            >
              <el-icon><Operation /></el-icon>
              {{ t('common.advancedSearch') || '高级查询' }}
              <el-badge v-if="filledAdvancedCount" :value="filledAdvancedCount" class="advanced-badge" />
            </el-button>
          </div>
        </div>

        <!-- 按钮栏（显示在查询条件下方） -->
        <PageToolbar v-if="rowActionButtons(buttonBarButtons).length > 0" class="button-bar" bar-class="button-bar"
          :buttons="rowActionButtons(buttonBarButtons)" :label="getButtonLabel" :disabled="!!inlineEdit"
          :button-disabled="inlineAddButtonDisabled()"
          @action="handleButtonClick" />
      </el-card>

      <!-- 高级查询抽屉 -->
      <el-drawer
        v-model="showAdvancedSearch"
        :title="t('common.advancedSearch') || '高级查询'"
        direction="rtl"
        :size="400"
      >
        <el-form :model="searchForm" label-width="100px" @submit.prevent="handleAdvancedSearchConfirm">
          <PageSearchFields :columns="advancedSearchColumns" :search-form="searchForm" advanced
            :label="getColumnLabelForForm" :options="getDictionaryData" @submit="handleAdvancedSearchConfirm" />
        </el-form>
        <template #footer>
          <el-button class="wms-btn wms-btn--outline" icon="RefreshLeft" @click="handleAdvancedSearchReset">{{ t('common.reset') }}</el-button>
          <el-button class="wms-btn wms-btn--outline" icon="Close" @click="showAdvancedSearch = false">{{ t('common.cancel') || '取消' }}</el-button>
          <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" @click="handleAdvancedSearchConfirm">{{ t('common.confirm') || '确定' }}</el-button>
        </template>
      </el-drawer>

    <!-- 数据表格（树表关联页面不显示） -->
    <RuleSummary v-if="agentEnabled && !loading && menuConfig.pageType === 'simple'" :columns="menuConfig.columnList || []"
      :rows="tableData" :selected="selectedRows" />
    <el-card v-if="!isTreePage" shadow="never" class="table-card">
      <ActiveSearchChips :columns="advancedSearchColumns" :search-form="searchForm"
        :label="getColumnLabelForForm" :options="getDictionaryData"
        @remove="removeSearchField" @clear-all="handleAdvancedSearchReset" />
      <TableViewToolbar :columns="displayColumns" :selected-rows="selectedRows" :density="masterPref.density"
        :hidden-fields="masterPref.hiddenFields" :fixed-left-fields="masterPref.fixedLeftFields"
        :label="getColumnLabel" @clear-selection="clearMasterTableSelection"
        @update:density="density => updateMasterPref({ density })"
        @update:hidden-fields="hiddenFields => updateMasterPref({ hiddenFields })"
        @update:fixed-left-fields="fixedLeftFields => updateMasterPref({ fixedLeftFields })"
        @reset="resetMasterPref" />
      <el-form class="table-region" ref="inlineForm" :model="inlineFormModel(undefined)" :rules="inlineFormRules(undefined)" :disabled="inlineSaving" @submit.prevent>
      <InlineAddBar v-if="inlineEdit?.adding && !inlineEdit.detail" :count="inlineEdit.entries?.length || 1"
        :filled-count="filledInlineEntries(inlineEdit).length" :saving="inlineSaving"
        @add="addInlineRow" @save="saveInlineEdit" @cancel="cancelInlineEdit" />
      <PageDataTable ref="masterTableRef" @sort-change="sortMaster" :rows="addingRows && addingRows.index === undefined ? addingRows.rows : tableData"
        :columns="masterVisibleColumns" :color-columns="menuConfig.columnList" :buttons="rowButtons" :loading="loading"
        :checkbox="hasBatchOperation" :selectable="canSelectRow"
        :column-label="getColumnLabel" :button-label="getButtonLabel"
        :options="getDictionaryData" :dictionary-label="getDictionaryLabel"
        :edit="inlineEdit" :saving="inlineSaving" @save="saveInlineEdit" @cancel="cancelInlineEdit" @remove="removeInlineRow"
        :density="masterPref.density" :column-widths="masterPref.columnWidths" :fixed-left-fields="masterPref.fixedLeftFields"
        @action="handleRowButtonClick" @header-dragend="onMasterColumnResize"
        :row-key="isGrid ? gridRowKey : undefined"
        :tree-props="isGrid ? { children: '__gridChildren' } : undefined"
        :default-expand-all="isGrid && menuConfig.layout?.expandAll"
        @row-click="handleRowClick"
        @row-dblclick="handleRowDblClick"
        @selection-change="handleSelectionChange"
        @row-contextmenu="handleTableContextMenu"
      >
        <template #value="{ col, row }">
            <!-- 文件上传类型，显示下载链接 -->
            <div v-if="col.controlTypeCode === 'ControlType_FileUpload' && row[col.field]" class="file-link">
              <el-button type="primary" link size="small" @click="downloadFile(row[col.field])">
                <el-icon><Download /></el-icon>
                {{ getFileNameFromUrl(row[col.field]) }}
              </el-button>
            </div>
            <!-- 图片上传类型，显示预览 -->
            <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload' && row[col.field]" class="image-preview">
              <el-image
                :src="authedSrc(row[col.field])"
                :preview-src-list="[authedSrc(row[col.field])]"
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
            <span v-else class="table-cell-text">{{ displayDateTime(row[col.field]) }}</span>
          </template>
      </PageDataTable>
      </el-form>

      <!-- 分页 -->
      <el-pagination
        v-if="isMasterTablePaginationEnabled"
        :disabled="!!inlineEdit"
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="PAGE_SIZES"
        layout="sizes, prev, pager, next, total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        background
      />
    </el-card>

    <!-- 树表关联页面布局 -->
    <el-row v-if="isTreePage" :gutter="6" class="tree-table-layout"
      :class="{ 'flow-layout': isFlowPage }" :style="{ '--tree-width': flowTreeWidth }">
      <!-- 左侧树 -->
      <el-col :span="4" class="tree-column">
        <PageTreePanel :wrap-labels="isFlowPage" :selected-id="selectedTreeNode?.id" :title="leftTreeConfig?.tableLabel" :config="leftTreeConfig?.treeConfig"
          :columns="menuConfig.columnList"
          :header-height="rightSearchHeight" :tree-data="treeData" :tree-loading="treeLoading"
          @select="handleTreeNodeClick" @context="handleTreeNodeContextMenu" />
      </el-col>

      <div v-if="isFlowPage" class="tree-splitter" title="左右拖动调整树宽度，双击恢复默认宽度"
        @pointerdown.prevent="startSplit" @pointermove="resizeFlowTree" @dblclick="flowTreeWidth = undefined" />

      <!-- 右侧列表 -->
      <el-col :span="20" class="list-column">
        <el-card shadow="never" class="table-card">
          <!-- 查询和按钮区域 -->
          <div class="search-form-wrapper" ref="rightSearchFormContainerRef" v-if="rightSearchableColumns.length || rowActionButtons(rightButtonBarButtons).length > 0">
            <el-form :inline="true" :model="rightSearchForm" class="search-form" @submit.prevent>
              <PageSearchFields :columns="rightNormalSearchColumns" :search-form="rightSearchForm"
                :label="getColumnLabelForForm" :options="getDictionaryData" @submit="handleRightSearch" />
            </el-form>

            <!-- 右侧按钮组 -->
            <div class="search-actions">
              <!-- 查询和刷新按钮 -->
              <el-button class="wms-btn wms-btn--outline" @click="handleRightRefresh">
                <el-icon><Refresh /></el-icon>
                {{ t('common.refresh') }}
              </el-button>
              <el-button class="wms-btn wms-btn--solid" type="primary" @click="handleRightSearch">
                <el-icon><Search /></el-icon>
                {{ t('common.search') }}
              </el-button>
              <el-button class="wms-btn wms-btn--outline" @click="handleRightResetSearch">
                <el-icon><RefreshLeft /></el-icon>
                {{ t('common.reset') }}
              </el-button>
            </div>
          </div>

          <!-- 按钮栏（显示在查询条件下方） -->
          <PageToolbar v-if="isFlowPage || rowActionButtons(rightButtonBarButtons).length > 0" class="button-bar" bar-class="button-bar"
            :buttons="rowActionButtons(rightButtonBarButtons)" :label="getButtonLabel" :disabled="!!inlineEdit"
            :button-disabled="inlineAddButtonDisabled(0)"
            @action="handleRightButtonClick">
            <template #prefix>
              <el-radio-group v-if="isFlowPage" :model-value="showFlow" @change="toggleFlow"
                :disabled="!!inlineEdit || !!addingRows || savingFlow">
                <el-radio-button :value="false">{{ sysText('表格') }}</el-radio-button>
                <el-radio-button :value="true">{{ sysText('流程图') }}</el-radio-button>
              </el-radio-group>
            </template>
          </PageToolbar>

          <!-- 数据表格 -->
          <TreeFlowGraph v-if="isFlowPage && showFlow && menuConfig.flowConfig" v-loading="rightTableLoading"
            :rows="rightTableData" :config="menuConfig.flowConfig" :columns="rightTreeConfig?.columnList || []"
            :column-label="col => getDetailTableColumnLabel(col, 0)" :format-value="(row, col) => detailDisplayValue(row, col, 0)"
            :saving="savingFlow" :can-save="!!flowButton" @select="selectFlowNode" @save="saveFlow" />
          <el-form v-else class="right-table-form" :ref="(el: any) => setDetailForm(0, el)" :model="inlineFormModel(0)" :rules="inlineFormRules(0)" :disabled="inlineSaving" @submit.prevent>
          <InlineAddBar v-if="inlineEdit?.adding && inlineEdit.detail?.detailTableIndex === 0" :count="inlineEdit.entries?.length || 1"
            :filled-count="filledInlineEntries(inlineEdit).length" :saving="inlineSaving"
            @add="addInlineRow" @save="saveInlineEdit" @cancel="cancelInlineEdit" />
          <TableViewToolbar :columns="rightDisplayColumns" :selected-rows="rightSelectedRows" :density="rightPref.density"
            :hidden-fields="rightPref.hiddenFields" :fixed-left-fields="rightPref.fixedLeftFields"
            :label="getColumnLabel" @clear-selection="clearRightTableSelection"
            @update:density="density => updateRightPref({ density })"
            @update:hidden-fields="hiddenFields => updateRightPref({ hiddenFields })"
            @update:fixed-left-fields="fixedLeftFields => updateRightPref({ fixedLeftFields })"
            @reset="resetRightPref" />
          <PageDataTable ref="rightTableRef" @sort-change="sortRight" :index="0" :rows="addingRows?.index === 0 ? addingRows.rows : rightTableData"
            :columns="rightVisibleColumns" :color-columns="rightTreeConfig?.columnList" :buttons="rightRowButtons" :loading="rightTableLoading"
            :checkbox="hasRightBatchOperation" :selectable="canSelectRow"
            :column-label="getColumnLabel" :button-label="getButtonLabel"
            :options="getDictionaryData" :dictionary-label="getDictionaryLabel"
            :edit="inlineEdit" :saving="inlineSaving" @save="saveInlineEdit" @cancel="cancelInlineEdit" @remove="removeInlineRow"
            :density="rightPref.density" :column-widths="rightPref.columnWidths" :fixed-left-fields="rightPref.fixedLeftFields"
            @action="handleRightRowButtonClick" @row-click="handleRightRowClick" @header-dragend="onRightColumnResize"
            @row-dblclick="handleRightTableRowDblClick" @selection-change="handleRightSelectionChange" />
          </el-form>

          <!-- 分页 -->
          <el-pagination
            :disabled="!!inlineEdit" v-if="isRightTablePaginationEnabled && !showFlow"
            v-model:current-page="rightPagination.current"
            v-model:page-size="rightPagination.size"
            :total="rightPagination.total"
            :page-sizes="PAGE_SIZES"
            layout="sizes, prev, pager, next, total"
            @size-change="handleRightSizeChange"
            @current-change="handleRightCurrentChange"
            background
          />
        </el-card>
      </el-col>
    </el-row>

    <!-- 从表区域 (主从表页面) - 使用Tab控件 -->
    <el-tabs v-if="(menuConfig.pageType === 'master_detail' && detailTablesConfig.length) || treeDetails" v-model="activeDetailTabIndex" type="border-card" class="detail-tables-tabs">
      <el-tab-pane
        v-for="(detailTable, dtIndex) in visibleDetails"
        :key="dtIndex"
        :label="getDetailTableLabel(detailTable, Number(dtIndex))"
        :name="String(dtIndex)"
        :disabled="!!inlineEdit && inlineEdit.detail?.detailTableIndex !== Number(dtIndex)"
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
          :disabled="!!inlineEdit"
          :button-disabled="inlineAddButtonDisabled(Number(dtIndex))"
          @action="btn => handleDetailTableButtonClick(detailTable, btn, Number(dtIndex))" />

        <!-- 从表数据 -->
        <el-form class="table-region" :ref="(el: any) => setDetailForm(Number(dtIndex), el)" :model="inlineFormModel(Number(dtIndex))" :rules="inlineFormRules(Number(dtIndex))" :disabled="inlineSaving" @submit.prevent>
        <InlineAddBar v-if="inlineEdit?.adding && inlineEdit.detail?.detailTableIndex === Number(dtIndex)" :count="inlineEdit.entries?.length || 1"
          :filled-count="filledInlineEntries(inlineEdit).length" :saving="inlineSaving"
          @add="addInlineRow" @save="saveInlineEdit" @cancel="cancelInlineEdit" />
        <PageDataTable @sort-change="sortDetail(Number(dtIndex), $event)" class="detail-table" detail :truncate="detailTable.buttonList?.some((btn: any) => btn.inlineEdit)" :index="Number(dtIndex)"
          :rows="addingRows?.index === Number(dtIndex) ? addingRows.rows : getDetailTableData(detailTable)"
          :columns="getDetailTableDisplayColumns(detailTable)" :color-columns="detailTable.columnList"
          :buttons="getDetailTableRowButtons(detailTable)"
          :loading="detailTableLoading[Number(dtIndex)]" :checkbox="detailTable.enableCheckbox === 1"
          :column-label="col => getDetailTableColumnLabel(col, Number(dtIndex))"
          :button-label="btn => getDetailTableButtonLabel(btn, Number(dtIndex))"
          :options="getDictionaryData" :selectable="canSelectRow" :edit="inlineEdit" :saving="inlineSaving"
          @save="saveInlineEdit" @cancel="cancelInlineEdit" @remove="removeInlineRow"
          @action="(btn, row) => handleDetailTableRowButtonClick(detailTable, btn, row, Number(dtIndex))"
          @current-change="(row: any) => detailCurrentRows[Number(dtIndex)] = row"
          @selection-change="(rows: any[]) => handleDetailTableSelectionChange(Number(dtIndex), rows)"
          @row-contextmenu="(row: any, column: any, event: MouseEvent) => handleDetailTableContextMenu(detailTable, Number(dtIndex), row, column, event)"
          @row-click="(row: any, column: any) => handleDetailTableRowClick(row, column)"
          @row-dblclick="(row: any, column: any) => handleDetailTableRowDblClick(detailTable, row, Number(dtIndex), column)"
        />
        </el-form>

        <!-- 从表分页 -->
        <el-pagination
          :disabled="!!inlineEdit" v-if="isDetailTablePaginationEnabled(Number(dtIndex)) && detailTablePagination[Number(dtIndex)]"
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
        <PageEditFields :columns="editColumns" :edit-form="editForm" :dialog-mode="dialogMode"
          :label="getColumnLabelForForm" :options="getEditDialogOptions" :uploads="uploads" />
      </el-form>
      <template #footer>
        <el-button class="wms-btn wms-btn--outline" icon="Close" @click="handleCancelEditDialog">{{ t('common.cancel') }}</el-button>
        <el-button class="wms-btn wms-btn--solid" icon="Check"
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
      width="min(720px, 94vw)"
      align-center
      :close-on-click-modal="false"
    >
      <RecordDetails :columns="viewColumns" :row="viewFormData" :label="getColumnLabelForForm">
        <template #default="{ col }">
          <!-- 布尔值显示 -->
          <span v-if="col.controlTypeCode === 'ControlType_Boolean' ">
            {{ viewFormData[col.field] === 1 || viewFormData[col.field] === '1' || viewFormData[col.field] === true ? t('common.yes') : t('common.no') }}
          </span>
          <!-- 下拉框类型且配置了数据源，使用字典映射显示 -->
          <span v-else-if="(col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource">
            {{ getDictionaryLabel(col.field, viewFormData[col.field]) }}
          </span>
          <!-- 多选下拉框 / 树形多选类型，显示为逗号分隔的文本 -->
          <span v-else-if="(col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource">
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
              :src="authedSrc(viewFormData[col.field])"
              :preview-src-list="[authedSrc(viewFormData[col.field])]"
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
          <!-- 颜色显示 -->
          <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="viewFormData[col.field]" />
          <!-- 默认文本显示 -->
          <span v-else>{{ displayDateTime(viewFormData[col.field]) }}</span>
        </template>
      </RecordDetails>
      <template #footer>
        <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" @click="showViewDialog = false">{{ t('common.confirm') || '确认' }}</el-button>
      </template>
    </el-dialog>

    <!-- 从表详情查看对话框 -->
    <el-dialog
      v-model="showDetailViewDialog"
      :title="detailViewDialogTitle"
      width="min(720px, 94vw)"
      align-center
      :close-on-click-modal="false"
    >
      <RecordDetails :columns="detailViewColumns" :row="detailViewFormData" :label="col => getDetailTableColumnLabel(col, detailViewTableIndex)">
        <template #default="{ col }">
          <ColorValue v-if="col.controlTypeCode === 'ControlType_Color'" :value="detailViewFormData[col.field]" />
          <span v-else>{{ detailDisplayValue(detailViewFormData, col, detailViewTableIndex) }}</span>
        </template>
      </RecordDetails>
      <template #footer>
        <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" @click="showDetailViewDialog = false">{{ t('common.confirm') || '确认' }}</el-button>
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
        <PageEditFields :columns="getCurrentDetailTableColumns" :edit-form="detailEditForm"
          :dialog-mode="detailDialogMode" :detail-index="currentDetailTableIndex"
          :label="col => getDetailTableColumnLabel(col, currentDetailTableIndex)"
          :options="getDetailEditDialogOptions" :uploads="uploads" />
      </el-form>
      <template #footer>
        <el-button class="wms-btn wms-btn--outline" icon="Close" @click="detailEditDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" @click="handleSaveDetailEdit" v-if="detailDialogMode !== 'view'">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>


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

    <ButtonFormDialog v-model="operationVisible" :config="operationConfig"
      :submitting="operationBusy" @submit="submitOperation" />

    <PageContextMenu v-if="contextMenuVisible" :position="contextMenuPosition"
      :buttons="contextMenuButtons" :label="getButtonLabel" :quick-actions="contextMenuQuickActions"
      @select="handleContextMenuClick" @quick-action="handleContextQuickAction" />
    <template v-for="(table, index) in detailTablesConfig" :key="index">
      <PageContextMenu v-if="detailContextMenuVisible[index]" :position="detailContextMenuPosition[index]"
        :buttons="getDetailTableContextMenuButtons(table)" :label="btn => getDetailTableButtonLabel(btn, index)"
        @select="btn => handleDetailContextMenuClick(table, index, btn)" />
    </template>
    <PageContextMenu v-if="treeContextMenuVisible" :position="treeContextMenuPosition"
      :buttons="treeContextMenuButtons" :label="getButtonLabel" @select="handleTreeContextMenuClick" />

    <PageExportDialog ref="exportDialog"
      :get-dictionary-data="getDictionaryData" :open-export-tasks="props.openExportTasks" />
    <PageImportDialog ref="importDialog" @imported="handleImportSuccess" />
  </div>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { inlineFailure, showFailure } from '@/utils/requestError'
import { displayDateTime } from '@/utils/displayDateTime'
import PageEditFields from '@/modules/system/components/PageEditFields.vue'
import PageSearchFields from '@/modules/system/components/PageSearchFields.vue'
import ActiveSearchChips from '@/modules/system/components/ActiveSearchChips.vue'
import TableViewToolbar from '@/modules/system/components/TableViewToolbar.vue'
import PageDataTable from '@/modules/system/components/PageDataTable.vue'
import InlineAddBar from '@/modules/system/components/InlineAddBar.vue'
import PageTreePanel from '@/modules/system/components/PageTreePanel.vue'
import PageContextMenu from '@/modules/system/components/PageContextMenu.vue'
import { agentEnabled } from '@/modules/agent/enabled'
import { registerActionPage } from '@/modules/agent/actionTarget'
import { queryTargetsKey, createQueryTarget } from '@/modules/agent/queryAssistant'
import { proposeFilters } from '@/modules/agent/agent'
import RuleSummary from '@/modules/agent/RuleSummary.vue'
import PageToolbar from '@/modules/system/components/PageToolbar.vue'
import RecordEditor from '@/modules/system/components/RecordEditor.vue'
import { collectGridRows, gridTree } from '@/modules/system/composables/pageLayout'
import RecordDetails from '@/modules/system/components/RecordDetails.vue'
import ColorValue from '@/modules/system/components/ColorValue.vue'
import TreeFlowGraph from '@/components/TreeFlowGraph.vue'
import { operationMessage, useButtonOperation } from '@/modules/system/composables/useButtonOperation'
import { buttonFormRules } from '@/modules/system/composables/buttonFormRules'
import { createButtonAction } from '@/modules/system/composables/buttonAction'
import { hasButtonApi, hasButtonSql, hasButtonStoredProcedure } from '@/modules/system/composables/buttonApi'
import { queryPage } from '@/modules/system/composables/pageData'
import { DEFAULT_PAGE_SIZE, PAGE_SIZES } from '@/modules/system/composables/pageSize'
import { usePageTableConfig } from '@/modules/system/composables/usePageTableConfig'
import { usePageLayout } from '@/modules/system/composables/usePageLayout'
import { useTreeFlow } from '@/modules/system/composables/useTreeFlow'
import { inject, provide, ref, reactive, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { detailScope, exportKey } from '@/modules/system/composables/exportScope'
import PageExportDialog from '@/modules/system/components/PageExportDialog.vue'
import PageImportDialog from '@/modules/system/components/PageImportDialog.vue'
import { menuApi, type Menu, type ColumnConfig, type DynamicQueryParams } from '@/modules/system/api/menu'
import { detailActionRows } from '@/utils/detailOptions'
import { buildParentData, pageFilters } from '@/modules/system/composables/pageFilters'
import { copyText } from '@/utils/clipboard'
import {
  applyTablePreference, defaultTablePreference, loadTablePreference, saveTablePreference,
  type TablePreference
} from '@/modules/system/composables/tablePreference'
import { appendInlineAddRow, canLeaveInlineEdit, createInlineBusyNotice, createInlineEdit, filledInlineEntries, findInlineEntry, inlineCellProp, inlineEditRows, inlineFormModelFor, inlineFormRulesFor, inlineParams, isInlineDraftChanged, removeInlineAddEntry, resolveInlineDblClick, resolveInlineRowClick, rowActionButtons, saveInlineAddEntries } from '@/modules/system/composables/inlineEdit'
import { parseFormFields, useDetailTable } from '@/modules/system/composables/useDetailTable'
import { checkButtonPageOpenCondition } from '@/modules/system/composables/buttonPageCondition'
import { usePageOptions } from '@/modules/system/composables/usePageOptions'
import { tableSort, type SortChange } from '@/modules/system/composables/tableSort'
import { useDetailRows, normalizeRows } from '@/modules/system/composables/useDetailRows'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'
import { useI18n } from 'vue-i18n'
import { usePageUploads } from '@/modules/system/composables/usePageUploads'
import { authedSrc, useAuthedMediaScope } from '@/utils/authedMedia'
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
const { isTreePage, isGrid, isEditor, horizontal, splitRatio, startSplit, moveSplit, childMenus } =
  usePageLayout(menuConfig, () => userStore.menusList || [], () => getMenuId(), () => !!detailTablesConfig.value.length)
const flowTreeWidth = ref<string>()
function resizeFlowTree(event: PointerEvent) {
  const bar = event.currentTarget as HTMLElement
  if (!bar.hasPointerCapture(event.pointerId)) return
  const left = bar.parentElement!.getBoundingClientRect().left
  flowTreeWidth.value = `${event.clientX - left - bar.offsetWidth / 2}px`
}

let rightRequest = 0
const tableData = ref<any[]>([])
const inlineForm = ref<FormInstance>()
const detailForms = new Map<number, FormInstance>()
function setDetailForm(index: number, form: any) {
  if (form) detailForms.set(index, form)
  else detailForms.delete(index)
}
const inlineEdit = ref<ReturnType<typeof createInlineEdit> | null>(null)
const inlineSaving = ref(false)
const noticeInlineBusy = createInlineBusyNotice()

function warnInlineBusy() {
  if (noticeInlineBusy()) ElMessage.warning(sysText('请先保存或取消当前行'))
}

function inlineLeaveOptions(row: any, column: any) {
  const edit = inlineEdit.value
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

function inlineTableIndex(index?: number) {
  return inlineEdit.value?.detail?.detailTableIndex === index
}

function inlineFormModel(index?: number) {
  return inlineTableIndex(index) ? inlineFormModelFor(inlineEdit.value) : undefined
}

function inlineFormRules(index?: number) {
  return inlineTableIndex(index) ? inlineFormRulesFor(inlineEdit.value) : undefined
}

function inlineAddButtonDisabled(index?: number) {
  if (!inlineEdit.value?.adding) return undefined
  return (btn: { typeCode?: string; inlineEdit?: boolean; buttonCode?: string }) =>
    !(inlineTableIndex(index) && btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit && inlineEdit.value?.button.buttonCode === btn.buttonCode)
}

function gridRowKey(row: any) {
  return row.__inlineKey || row[menuConfig.value?.layout?.idField || 'id']
}

function inlineAddCheckZeroTotal(button: { sqlText?: string }) {
  const sql = button.sqlText?.trim().replace(/;$/, '')
  return !hasButtonApi(button as any) && !hasButtonStoredProcedure(button as any) && !!sql && !sql.includes(';')
}

async function reloadInlineTable(detail?: { detailTableIndex: number }) {
  if (!detail) await getPageData()
  else if (isTreePage.value && detail.detailTableIndex === 0) await loadRightTableData()
  else await loadDetailTableData()
}

async function validateFilledInline(form: FormInstance, edit: NonNullable<typeof inlineEdit.value>) {
  form.clearValidate()
  const filled = filledInlineEntries(edit)
  if (!filled.length) {
    ElMessage.warning(sysText('没有可保存的数据，请至少填写一行'))
    return null
  }
  const paths = filled.flatMap(entry => [...edit.editable].map(field => inlineCellProp(edit, entry, field)!).filter(Boolean))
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
  if (result.action === 'cancel') cancelInlineEdit()
  return true
}

function leaveInlineEditIfClean() {
  if (!inlineEdit.value) return true
  if (!canLeaveInlineEdit(inlineEdit.value, inlineSaving.value)) {
    warnInlineBusy()
    return false
  }
  inlineEdit.value = null
  return true
}

async function cancelInlineEdit() {
  const edit = inlineEdit.value
  if (!edit || inlineSaving.value) return
  const needReload = !!edit.partialSaved
  const detail = edit.detail
  inlineEdit.value = null
  if (needReload) await reloadInlineTable(detail)
}

function addInlineRow() {
  if (!inlineEdit.value?.adding || inlineSaving.value) return
  appendInlineAddRow(inlineEdit.value)
}

function removeInlineRow(row: any) {
  const edit = inlineEdit.value
  if (!edit?.adding || inlineSaving.value) return
  if (removeInlineAddEntry(edit, row)) {
    cancelInlineEdit()
    return
  }
  const form = edit.detail ? detailForms.get(edit.detail.detailTableIndex) : inlineForm.value
  form?.clearValidate()
}

// 临时行只参与当前表格的渲染，不进入查询结果、分页或导出数据。
const addingRows = computed(() => {
  const edit = inlineEdit.value
  if (!edit?.adding) return null
  const index = edit.detail?.detailTableIndex
  const records = index === undefined ? tableData.value
    : isTreePage.value && index === 0 ? rightTableData.value : detailTablesData.value[index] || []
  return { index, rows: [...inlineEditRows(edit), ...records] }
})

const canSelectRow = (row: any) => !inlineEdit.value?.adding || !inlineEditRows(inlineEdit.value).includes(row)

function startInlineEdit(btn: any, row: any, index?: number) {
  const menuId = getMenuId() || findMenuByUrl(userStore.menusList || [], route.path)?.id
  if (!menuId) return ElMessage.error(t('message.loadDataFailed'))
  if (loading.value) return
  if (inlineEdit.value?.adding && btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit
      && inlineEdit.value.button.buttonCode === btn.buttonCode && inlineEdit.value.detail?.detailTableIndex === index) {
    appendInlineAddRow(inlineEdit.value)
    return
  }
  if (inlineEdit.value && inlineEdit.value.row !== row && !leaveInlineEditIfClean()) return
  if (inlineEdit.value) return
  try {
    const table = index === undefined ? menuConfig.value : menuConfig.value.detailTables[index]
    if (index !== undefined && (rightTableLoading.value || detailTableLoading.value[index])) return
    const detail = index === undefined ? undefined : { detailTableIndex: index, dataMapping: table.dataMapping || [] }
    const parent = isTreePage.value && index === 0 ? selectedTreeNode.value : currentMasterRow.value
    inlineEdit.value = createInlineEdit(btn, table.columnList || [], row, String(menuId), detail, parent)
  } catch (error: any) {
    ElMessage.warning(error.message)
  }
}

async function saveInlineEdit() {
  const edit = inlineEdit.value
  if (!edit || inlineSaving.value) return
  const form = edit.detail ? detailForms.get(edit.detail.detailTableIndex) : inlineForm.value
  if (!form) return
  inlineSaving.value = true
  try {
    if (edit.adding) {
      if (!await validateFilledInline(form, edit) || inlineEdit.value !== edit) return
      const result = await saveInlineAddEntries({
        edit,
        execute: params => executeButtonAction(edit.button, params, edit.menuId, edit.detail),
        checkZeroTotal: inlineAddCheckZeroTotal(edit.button),
        isStillActive: () => inlineEdit.value === edit,
        errorText: error => error instanceof Error ? error.message : String(error?.message || error || t('message.operationFailed'))
      })
      if (result.status === 'stale' || inlineEdit.value !== edit) return
      if (result.status === 'empty') {
        ElMessage.warning(sysText('没有可保存的数据，请至少填写一行'))
        return
      }
      if (result.status === 'success') {
        inlineEdit.value = null
        if (result.saved === 1 && result.skipped === 0) ElMessage.success(t('message.saveSuccess'))
        else if (result.skipped > 0) ElMessage.success(sysText('已保存 {0} 条，跳过 {1} 条空行', result.saved, result.skipped))
        else ElMessage.success(sysText('已保存 {0} 条', result.saved))
        await reloadInlineTable(edit.detail)
        return
      }
      if (result.error instanceof Error) inlineFailure(result.error)
      ElMessage.error({
        message: result.saved > 0
          ? sysText('已保存 {0} 条，第 {1} 行保存失败：{2}', result.saved, result.failedRow, result.message)
          : sysText('第 {0} 行保存失败：{1}', result.failedRow, result.message),
        showClose: true,
        duration: 5000
      })
      return
    }
    if (!await form.validate().catch(() => false) || inlineEdit.value !== edit) return
    const params = inlineParams(edit)
    if (![...edit.editable].some(name => params[name] !== edit.original[name])) {
      inlineEdit.value = null
      return
    }
    const result = await executeButtonAction(edit.button, params, edit.menuId, edit.detail)
    if (inlineEdit.value !== edit) return
    // 多语句脚本和存储过程返回的 total 并非更新行数。
    const sql = edit.button.sqlText?.trim().replace(/;$/, '')
    if (!hasButtonApi(edit.button) && !hasButtonStoredProcedure(edit.button) && sql && !sql.includes(';') && Number(result?.total) === 0) {
      ElMessage.warning(sysText('未更新数据，请检查记录是否已变更'))
      return
    }
    inlineEdit.value = null
    ElMessage.success(t('message.saveSuccess'))
    await reloadInlineTable(edit.detail)
  } catch (error: any) {
    showFailure(error, t('message.operationFailed'))
  } finally {
    inlineSaving.value = false
  }
}
const selectedRows = ref<any[]>([])
const masterTableRef = ref<{ clearSelection?: () => void }>()
const rightTableRef = ref<{ clearSelection?: () => void }>()
const masterPref = ref<TablePreference>(defaultTablePreference())
const rightPref = ref<TablePreference>(defaultTablePreference())
const currentRow = ref<any>(null) // 当前点击的行（用于工具栏操作按钮）
const isInitialized = ref(false) // 标记是否已经初始化，防止重复加载

const activeDetailTabIndex = ref('0') // 从表Tab激活索引
const currentMasterRow = ref<any>(null) // 当前选中的主表行

// 搜索表单
const searchForm = reactive<Record<string, any>>({})

// 高级查询面板展开状态
const showAdvancedSearch = ref(false)

// 切换高级查询面板
const toggleAdvancedSearch = () => {
  showAdvancedSearch.value = !showAdvancedSearch.value
}

// 分页
const pagination = reactive({
  current: 1,
  size: DEFAULT_PAGE_SIZE, // 初始值，会在 getPageConfig 中根据配置更新
  total: 0,
  sortField: '',
  sortOrder: undefined as 'ASC' | 'DESC' | undefined
})

// 编辑对话框
const showEditDialog = ref(false)
const dialogTitle = ref('')
const dialogMode = ref<'add' | 'edit' | 'view'>('add') // 对话框模式
const currentButton = ref<any>(null)
const editFormRef = ref<FormInstance>()
const editForm = reactive<Record<string, any>>({})
const editFormRules = computed<FormRules>(() => buttonFormRules(editColumns.value))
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

const uploads = usePageUploads(editForm, detailEditForm)
const { uploadFileLists, getFileNameFromUrl, resetUploadFileLists, downloadFile } = uploads

// 自定义对话框
const showUserRoleDialog = ref(false)
const showRoleMenuDialog = ref(false)

const exportDialog = ref<InstanceType<typeof PageExportDialog>>()
const importDialog = ref<InstanceType<typeof PageImportDialog>>()

function handleImportSuccess(detailTableIndex?: number) {
  if (detailTableIndex != null) {
    if (isTreePage.value && detailTableIndex === 0) {
      loadRightTableData()
    } else {
      void loadDetailTableData()
    }
    return
  }
  getPageData()
}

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
const contextMenuColumn = ref<any>(null)
const detailContextMenuVisible = ref<Record<number, boolean>>({})
const detailContextMenuPosition = ref<Record<number, { x: number; y: number }>>({})
const detailContextMenuCurrentRow = ref<Record<number, any>>({})

// 树表关联页面状态
const treeData = ref<any[]>([])
const treeLoading = ref(false)
const selectedTreeNode = ref<any>(null)
// 左侧树的右键菜单状态
const treeContextMenuVisible = ref(false)
const treeContextMenuPosition = ref({ x: 0, y: 0 })
const treeContextMenuCurrentNode = ref<any>(null)
const rightTableData = ref<any[]>([])
const rightTableLoading = ref(false)
const rightSearchForm = reactive<Record<string, any>>({})
const rightSearchFormContainerRef = ref<HTMLElement>()
const rightSearchHeight = ref(32)
// 查询条件换行时，左侧标题下的分隔线跟随右侧按钮栏。
watch(rightSearchFormContainerRef, (container, _, onCleanup) => {
  if (!container) {
    rightSearchHeight.value = 32
    return
  }
  const observer = new ResizeObserver(([entry]) => {
    rightSearchHeight.value = entry.contentRect.height
  })
  observer.observe(container)
  onCleanup(() => observer.disconnect())
})
const rightSelectedRows = ref<any[]>([])
const rightCurrentRow = ref<any>(null)
const rightPagination = reactive({
  current: 1,
  size: DEFAULT_PAGE_SIZE,
  total: 0,
  sortField: '',
  sortOrder: undefined as 'ASC' | 'DESC' | undefined
})

// 计算属性
const canUseButton = (id: string) => userStore.hasButtonPermission(id)
const {
  displayColumns, searchableColumns, normalSearchColumns, advancedSearchColumns,
  buttonBarButtons, rowButtons, contextMenuButtons, hasBatchOperation
} = usePageTableConfig(menuConfig, canUseButton)

const filledAdvancedCount = computed(() => advancedSearchColumns.value.filter(col => {
  const value = searchForm[col.field]
  return value != null && value !== '' && (!Array.isArray(value) || value.length > 0)
}).length)

const masterVisibleColumns = computed(() => applyTablePreference(displayColumns.value, masterPref.value))
const contextMenuQuickActions = computed(() => {
  const actions = [] as Array<{ key: string; label: string; icon?: string }>
  const col = masterVisibleColumns.value.find(item => item.field === contextMenuColumn.value?.property)
  if (col && contextMenuCurrentRow.value && cellCopyText(col, contextMenuCurrentRow.value).trim() !== '') {
    actions.push({ key: 'copy-cell', label: sysText('复制单元格'), icon: 'DocumentCopy' })
  }
  actions.push({ key: 'copy-row', label: sysText('复制整行'), icon: 'CopyDocument' })
  return actions
})

const editColumns = computed(() => {
  const fields = parseFormFields(currentButton.value?.formFields)
  if (fields.length) return fields.filter(col => !col.isHidden)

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

// 检查主表是否启用分页
const isMasterTablePaginationEnabled = computed(() => {
  // 默认启用分页
  return !isGrid.value && menuConfig.value?.enablePagination !== 0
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

const treeDetails = computed(() => menuConfig.value?.pageType === 'tree_table' && detailTablesConfig.value.length > 1)
const {
  rows: detailTablesData, loading: detailTableLoading, current: detailCurrentRows,
  selection: detailTableSelectedRows, autoColumns: detailTableAutoColumns,
  pagination: detailTablePagination, sorts: detailSorts, init: initDetailTablePagination, reset: resetDetailRows,
  loadAll: loadDetailTableData, changeSort: sortDetail, changePage: handleDetailPageChange, changeSize: handleDetailSizeChange
} = useDetailRows({
  tables: detailTablesConfig, parent: () => currentMasterRow.value, menuId: () => getMenuId(), treeDetails
})

// 保留原始从表索引，按钮授权和查询均依赖该索引。
const visibleDetails = computed(() => Object.fromEntries(detailTablesConfig.value
  .map((table: any, index: number) => [index, table])
  .slice(treeDetails.value ? 1 : 0)) as Record<string, any>)

// 树表关联页面计算属性
// 左侧树配置（从主表的 treeConfig 读取）
const leftTreeConfig = computed(() => {
  if (!isTreePage.value) return null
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
  if (!isTreePage.value || !menuConfig.value?.detailTables) {
    return null
  }
  return menuConfig.value.detailTables[0] || null
})

const { showFlow, savingFlow, isFlowPage, flowButton, toggleFlow, saveFlow } = useTreeFlow(
  menuConfig, rightTreeConfig, selectedTreeNode, () => getMenuId(),
  id => userStore.hasButtonPermission(id), () => loadRightTableData()
)

const {
  displayColumns: rightDisplayColumns, searchableColumns: rightSearchableColumns,
  normalSearchColumns: rightNormalSearchColumns, buttonBarButtons: rightButtonBarButtons,
  rowButtons: rightRowButtons, hasBatchOperation: hasRightBatchOperation
} = usePageTableConfig(rightTreeConfig, canUseButton, {
  hiddenToolbarCode: () => isFlowPage.value ? menuConfig.value.flowConfig?.saveButtonCode : undefined
})
const rightVisibleColumns = computed(() => applyTablePreference(rightDisplayColumns.value, rightPref.value))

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
const configFailed = ref(false)
let configVersion = 0
const getPageConfig = async () => {
  configFailed.value = false
  const version = ++configVersion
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
      configFailed.value = true
      ElMessage.error(t('message.loadDataFailed'))
      return
    }

    // 从store获取配置（自动处理缓存和按需加载）
    const config = await userStore.getMenuConfig(menuId)
    if (version !== configVersion) return false

    menuConfig.value = config as any
    splitRatio.value = menuConfig.value.layout?.splitRatio ?? 45

    // 从菜单列表中获取菜单名称
    if (userStore.menusList) {
      const menu = findMenuById(userStore.menusList, menuId)
      if (menu) {
        // 将菜单的名称信息添加到配置中
        menuConfig.value.pageName = menu.pageName || ''
        // 添加 pageType（从菜单列表中获取）
        menuConfig.value.pageType = (menu as any).pageType || 'simple'
        // enableCheckbox 等表格配置已从 configJson 中读取，不需要从菜单列表中覆盖
        // 配置接口优先，兼容仅菜单树包含翻译的旧响应。
        menuConfig.value.i18nJson ||= (menu as any).i18nJson || ''
      }
    }

    activeDetailTabIndex.value = treeDetails.value ? '1' : '0'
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
      } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
        searchForm[col.field] = []  // MultiSelect 初始化为空数组
      } else {
        searchForm[col.field] = ''
      }
    })

    // 树表关联页面：初始化右侧搜索表单
    if (isTreePage.value) {
      // 直接初始化，不需要 nextTick（rightSearchableColumns 是 computed，已经可用）
      rightSearchableColumns.value.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime') {
          rightSearchForm[col.field] = []
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
    reloadTablePreferences()
    return true
  } catch (error) {
    if (version === configVersion) {
      configFailed.value = true
      const name = findMenuById(userStore.menusList || [], getMenuId() || '')?.pageName
      showFailure(error, (name ? '「' + name + '」' : '') + t('message.loadConfigFailed'))
    }
    return false
  }
}

const {
  preload: loadDictionaryData, loadButton: loadButtonDictionaryData,
  options: getDictionaryData, buttonOptions: getButtonDictionaryData,
  label: getDictionaryLabel, reset: resetOptions
} = usePageOptions(() => ({
  menuId: getMenuId() || '', main: menuConfig.value?.columnList || [],
  details: detailTablesConfig.value, tree: isTreePage.value
}))

const editDialogDetailIndex = computed(() => isEditingRightTable.value ? 0 : undefined)
const getEditDialogOptions = (field: string, index?: number) => getButtonDictionaryData(
  currentButton.value?.buttonCode || currentButton.value?.typeCode,
  field,
  index ?? editDialogDetailIndex.value
)
const getDetailEditDialogOptions = (field: string, index?: number) => getButtonDictionaryData(
  currentButton.value?.buttonCode || currentButton.value?.typeCode,
  field,
  index ?? (currentDetailTableIndex.value >= 0 ? currentDetailTableIndex.value : undefined)
)

watch(showEditDialog, (visible) => {
  if (!visible || !currentButton.value) return
  const detailIndex = editDialogDetailIndex.value
  const parentData = detailIndex === 0 && selectedTreeNode.value
    ? buildParentData(selectedTreeNode.value, rightTreeConfig.value?.dataMapping)
    : undefined
  void loadButtonDictionaryData(currentButton.value, detailIndex, parentData)
})

watch(detailEditDialogVisible, (visible) => {
  if (!visible || !currentButton.value || currentDetailTableIndex.value < 0) return
  const dtIndex = currentDetailTableIndex.value
  const parentData = currentMasterRow.value
    ? buildParentData(currentMasterRow.value, detailTablesConfig.value[dtIndex]?.dataMapping)
    : undefined
  void loadButtonDictionaryData(currentButton.value, dtIndex, parentData)
})

function detailDisplayValue(row: Record<string, any>, col: ColumnConfig, index: number) {
  const value = row[col.field]
  if (value == null || value === '') return '—'
  if (col.controlTypeCode === 'ControlType_Boolean') {
    return [1, '1', true, 'true'].includes(value) ? t('common.yes') : t('common.no')
  }
  if (col.dataSource && (col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect')) {
    return getDictionaryLabel(col.field, value, index)
  }
  if (col.dataSource && (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect')) {
    return String(value).split(',').map(item => getDictionaryLabel(col.field, item.trim(), index)).join(', ')
  }
  return displayDateTime(value)
}

// 获取页面数据
let pageVersion = 0
const getPageData = async (loadDictFirst: boolean = false) => {
  if (menuConfig.value?.pageType === 'tabs') return
  if (isEditor.value) return loadDictionaryData()
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  const version = ++pageVersion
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
      if (version !== pageVersion) return
    }

    const query = pageFilters(searchForm, searchableColumns.value)

    // 获取主表排序参数
    const sortParams = {
      sortField: pagination.sortField || (isGrid.value ? menuConfig.value.layout?.idField || 'id' : menuConfig.value.sortField),
      sortOrder: pagination.sortOrder || menuConfig.value.sortOrder || 'ASC'
    }

    const params: DynamicQueryParams = {
      menuId,
      pageNum: isGrid.value ? 1 : pagination.current,
      pageSize: isGrid.value ? 200 : pagination.size,
      params: query,
      sortField: sortParams.sortField,
      sortOrder: sortParams.sortOrder
    }
    const pageData = await queryPage(params)
    if (version !== pageVersion) return
    if (isGrid.value) {
      tableData.value = []
      pageData.records = await collectGridRows(pageData, async pageNum => {
        if (version !== pageVersion) throw new Error(sysText('查询已取消'))
        return queryPage({ ...params, pageNum })
      })
      if (version !== pageVersion) return
    }
    const { total, size, current } = pageData

    const records = normalizeRows(pageData.records)

    if (isGrid.value) {
      tableData.value = gridTree(records, menuConfig.value.layout || {})
    } else tableData.value = records
    // 使用转换后的数字类型
    pagination.total = total
    // 同步更新当前页和每页大小（确保与后端返回的一致）
    pagination.current = current
    pagination.size = size
    return true
  } catch (error) {
    if (version === pageVersion) showFailure(error, (menuConfig.value?.pageName ? '「' + menuConfig.value.pageName + '」' : '') + t('message.loadDataFailed'))
  } finally {
    if (version === pageVersion) loading.value = false
  }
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
  if (isTreePage.value && menuConfig.value?.i18nData?.detailTables?.['0']?.columns?.[col.field]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables['0'].columns[col.field].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  return col.columnName || col.field || ''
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

// 获取按钮标签
const localizedPageName = computed(() =>
  menuConfig.value?.i18nData?.menuName?.[localeStore.locale] || menuConfig.value?.pageName || ''
)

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
  if (isTreePage.value && menuConfig.value?.i18nData?.detailTables?.['0']?.buttons?.[buttonCode]?.label) {
    const i18nLabel = menuConfig.value.i18nData.detailTables['0'].buttons[buttonCode].label
    if (i18nLabel[locale]) return i18nLabel[locale]
    if (i18nLabel['zh-CN']) return i18nLabel['zh-CN']
    if (i18nLabel['en-US']) return i18nLabel['en-US']
  }

  return btn.buttonName || btn.buttonCode || btn.typeCode || '按钮'
}

const getOperationTitle = (btn: any) => {
  const title = menuConfig.value?.i18nData?.buttons?.[btn.buttonCode || btn.typeCode]?.dialogConfig?.pageTitle
  return title?.[localeStore.locale] || title?.['zh-CN'] || btn.formDialogTitle || getButtonLabel(btn)
}

function clearMasterSelection() {
  selectedRows.value = []
  currentRow.value = null
  currentMasterRow.value = null
  resetDetailRows()
}

function reloadTablePreferences() {
  const menuId = getMenuId() || ''
  masterPref.value = loadTablePreference(userStore.username, menuId, 'master')
  rightPref.value = loadTablePreference(userStore.username, menuId, 'right')
}

function persistPref(scope: 'master' | 'right', pref: TablePreference) {
  saveTablePreference(userStore.username, getMenuId() || '', scope, pref)
}

function updateMasterPref(patch: Partial<TablePreference>) {
  masterPref.value = { ...masterPref.value, ...patch }
  persistPref('master', masterPref.value)
}

function updateRightPref(patch: Partial<TablePreference>) {
  rightPref.value = { ...rightPref.value, ...patch }
  persistPref('right', rightPref.value)
}

function resetMasterPref() {
  masterPref.value = defaultTablePreference()
  persistPref('master', masterPref.value)
}

function resetRightPref() {
  rightPref.value = defaultTablePreference()
  persistPref('right', rightPref.value)
}

function onMasterColumnResize(newWidth: number, _oldWidth: number, column: { property?: string }) {
  if (!column?.property) return
  updateMasterPref({ columnWidths: { ...masterPref.value.columnWidths, [column.property]: Math.round(newWidth) } })
}

function onRightColumnResize(newWidth: number, _oldWidth: number, column: { property?: string }) {
  if (!column?.property) return
  updateRightPref({ columnWidths: { ...rightPref.value.columnWidths, [column.property]: Math.round(newWidth) } })
}

function clearMasterTableSelection() {
  masterTableRef.value?.clearSelection?.()
  clearMasterSelection()
}

function clearRightTableSelection() {
  rightTableRef.value?.clearSelection?.()
  rightSelectedRows.value = []
  rightCurrentRow.value = null
}

function emptySearchValue(col: ColumnConfig) {
  if (col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime'
    || col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
    return []
  }
  if (col.controlTypeCode === 'ControlType_Number') return undefined
  return ''
}

function resetSearchForm(form: Record<string, any>, columns: ColumnConfig[]) {
  for (const col of columns) {
    form[col.field] = emptySearchValue(col)
  }
}

function cellCopyText(col: ColumnConfig, row: Record<string, any>) {
  const value = row[col.field]
  if (col.controlTypeCode === 'ControlType_Boolean') {
    if (col.useEnabledLabels) {
      if (value == null || value === '') return ''
      return [1, '1', true, 'true'].includes(value) ? t('common.enabled') : t('common.disabled')
    }
    return [1, '1', true, 'true'].includes(value) ? t('common.yes') : t('common.no')
  }
  if (value == null || value === '') return ''
  if (col.dataSource && (col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect')) {
    return String(getDictionaryLabel(col.field, value) ?? '')
  }
  if (col.dataSource && (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect')) {
    return String(value).split(',').map(item => getDictionaryLabel(col.field, item.trim())).join(', ')
  }
  return String(displayDateTime(value) ?? '')
}

async function copyWithMessage(text: string) {
  if (await copyText(text)) ElMessage.success(sysText('已复制'))
  else ElMessage.warning(sysText('复制失败'))
}

// 查询
const handleSearch = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  // 清空主表选中行和从表数据
  clearMasterSelection()

  pagination.current = 1
  getPageData()
}

const handleResetSearch = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  resetSearchForm(searchForm, searchableColumns.value)
  clearMasterSelection()
  pagination.current = 1
  getPageData()
}

const removeSearchField = (field: string) => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  const col = searchableColumns.value.find(item => item.field === field)
  if (!col) return
  searchForm[field] = emptySearchValue(col)
  handleSearch()
}

// 组合页内的子菜单不与独立页签共享筛选目标。
if (agentEnabled) registerActionPage(() => menuConfig.value?.pageType === 'simple' && hasBatchOperation.value && props.menuId
  ? String(props.menuId) : undefined, {
  selection() {
    if (loading.value || inlineEdit.value || selectedRows.value.length !== 1) return ''
    const row = selectedRows.value[0]
    if (!tableData.value.includes(row) || (typeof row.id === 'number' && !Number.isSafeInteger(row.id))) return ''
    return /^[1-9]\d*$/.test(String(row.id)) ? String(row.id) : ''
  },
  async refresh() {
    clearMasterSelection()
    await getPageData()
  }
})

const targets = inject(queryTargetsKey, null)
provide(queryTargetsKey, new Map())
if (agentEnabled && targets) {
  watch(() => [props.menuId, menuConfig.value] as const, ([id, config], _, cleanup) => {
    if (!id || config?.pageType !== 'simple') return
    const key = String(id)
    const target = createQueryTarget(config.layout?.assistant, searchableColumns.value, searchForm,
      prompt => proposeFilters(key, prompt), async (patch, replace) => {
        if (!target || targets.get(key) !== target || loading.value || inlineEdit.value || addingRows.value) {
          throw new Error('页面已切换、正在加载或编辑中，请稍后重新生成')
        }
        if (replace) {
          for (const field of Object.keys(searchForm)) {
            searchForm[field] = Array.isArray(searchForm[field]) ? [] : ''
          }
        }
        Object.assign(searchForm, patch)
        clearMasterSelection()
        pagination.current = 1
        if (!await getPageData()) throw new Error('已回填，但查询未完成，请检查条件后重试')
      }, async patch => {
        if (targets.get(key) !== target) throw new Error('菜单已切换，请重新查询')
        // 复用列表的权限、筛选和总数逻辑。查询结果行不进入模型上下文。
        const page = await queryPage({
          menuId: key, pageNum: 1, pageSize: 1,
          params: pageFilters(patch, searchableColumns.value)
        })
        if (targets.get(key) !== target) throw new Error('菜单已切换，请重新查询')
        return page.total
      })
    if (!target) return
    targets.set(key, target)
    cleanup(() => { if (targets.get(key) === target) targets.delete(key) })
  }, { immediate: true })
}

// 高级查询确定
const handleAdvancedSearchConfirm = () => {
  showAdvancedSearch.value = false
  handleSearch()
}

const handleAdvancedSearchReset = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  resetSearchForm(searchForm, advancedSearchColumns.value)
  showAdvancedSearch.value = false
  handleSearch()
}

// 按当前查询条件刷新最新数据
const handleRefresh = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  clearMasterSelection()
  getPageData()
}

// 分页
const handleSizeChange = (size: number) => {
  clearMasterSelection()
  pagination.size = size
  pagination.current = 1
  getPageData()
}

function sortMaster(event: SortChange) {
  Object.assign(pagination, tableSort(event))
  handleCurrentChange(1)
}

function sortRight(event: SortChange) {
  Object.assign(rightPagination, tableSort(event))
  handleRightCurrentChange(1)
}

const handleCurrentChange = (current: number) => {
  clearMasterSelection()
  pagination.current = current
  getPageData()
}

// 单击行 - 用于主从表页面加载从表数据
const handleRowClick = (row: any, column?: any) => {
  if (!settleInlineRowClick(row, column)) return
  currentRow.value = row
  resetDetailRows()
  currentMasterRow.value = row

  // 如果有从表配置，加载从表数据
  if (detailTablesConfig.value.length > 0) {
    loadDetailTableData()
  }
}

function startInlineFromDblClick(row: any, column: any, buttons: any[], index?: number) {
  const edit = inlineEdit.value
  const result = resolveInlineDblClick({
    buttons, column, row, editing: !!edit, editingRow: edit ? (findInlineEntry(edit, row)?.row ?? edit.row) : undefined,
    loading: loading.value || (index !== undefined && (rightTableLoading.value || !!detailTableLoading.value[index])),
    canUse: canUseButton,
    dirty: edit ? isInlineDraftChanged(edit) : false,
    adding: !!edit?.adding,
    saving: inlineSaving.value
  })
  if (result.action === 'busy') {
    warnInlineBusy()
    return true
  }
  if (result.action === 'edit') {
    startInlineEdit(result.button, row, index)
    return true
  }
  return false
}

// 双击行 - 行内编辑优先，否则打开查看详情对话框
const handleRowDblClick = (row: any, column: any) => {
  if (startInlineFromDblClick(row, column, [...rowButtons.value, ...buttonBarButtons.value, ...contextMenuButtons.value])) return
  if (inlineEdit.value) return
  viewDialogTitle.value = `${sysText('查看详情')} - ${localizedPageName.value}`
  // 清空并填充数据
  Object.keys(viewFormData).forEach(key => delete viewFormData[key])
  Object.assign(viewFormData, convertRowDataForEdit(row))
  showViewDialog.value = true
}

// 双击树表右侧从表行 - 行内编辑优先，否则打开查看详情对话框
const handleRightTableRowDblClick = (row: any, column: any) => {
  if (startInlineFromDblClick(row, column, [...rightRowButtons.value, ...rightButtonBarButtons.value], 0)) return
  if (inlineEdit.value) return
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

// 双击从表行 - 行内编辑优先，否则打开查看详情对话框
const handleDetailTableRowDblClick = (detailTable: any, row: any, dtIndex: number, column?: any) => {
  if (startInlineFromDblClick(row, column, [
    ...getDetailTableRowButtons(detailTable),
    ...getDetailTableButtonBarButtons(detailTable),
    ...getDetailTableContextMenuButtons(detailTable)
  ], dtIndex)) return
  if (inlineEdit.value) return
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
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {})
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      isEditingRightTable.value = false
      dialogMode.value = 'add'
      dialogTitle.value = `${t('common.add')} - ${localizedPageName.value}`
      // 清空表单
      Object.keys(editForm).forEach(key => delete editForm[key])
      // 清空上传文件列表
      resetUploadFileLists()
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error(sysText('新增按钮未配置表单字段，请先配置'))
        return
      }
      // 获取所有配置的字段（包括隐藏字段），用于初始化表单数据
      let allAddFormFields: any[] = []
      try {
        allAddFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(allAddFormFields) || allAddFormFields.length === 0) {
          ElMessage.error(sysText('新增按钮表单字段配置为空，请先配置'))
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error(sysText('新增按钮表单字段配置格式错误'))
        return
      }
      // 初始化所有字段的默认值（包括隐藏字段和只读字段）
      allAddFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
          editForm[col.field] = []
        } else {
          editForm[col.field] = ''
        }
      })
      showEditDialog.value = true
      break

    case 'ButtonType_ExportButton':
      exportDialog.value?.open(btn, getExportContext())
      break

    case 'ButtonType_ImportButton':
      importDialog.value?.open({
        menuId: getMenuId() || '',
        buttonCode: btn.buttonCode,
        buttonName: getButtonLabel(btn),
        pageName: localizedPageName.value
      })
      break

    case 'ButtonType_EditButton':
      // 按钮栏的编辑按钮：支持单选编辑
      if (selectedRows.value.length === 0) {
        ElMessage.warning(sysText('请先选择一行数据'))
        return
      }
      if (selectedRows.value.length > 1) {
        ElMessage.warning(sysText('编辑操作只能选择一行数据'))
        return
      }
      if (btn.inlineEdit) return startInlineEdit(btn, selectedRows.value[0])
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error(sysText('编辑按钮未配置表单字段，请先配置'))
        return
      }
      // 设置当前按钮（用于获取formFields配置）
      currentButton.value = btn
      // 使用选中行打开编辑对话框
      isEditingRightTable.value = false
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${localizedPageName.value}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      // 初始化所有配置的字段
      let allColumns: any[] = []
      try {
        allColumns = JSON.parse(btn.formFields)
        if (!Array.isArray(allColumns) || allColumns.length === 0) {
          ElMessage.error(sysText('编辑按钮表单字段配置为空，请先配置'))
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error(sysText('编辑按钮表单字段配置格式错误'))
        return
      }
      allColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, selectedRows.value, () => getPageData())
      break
    }

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      if (btn.selectionMode === 'single' && selectedRows.value.length > 1) {
        ElMessage.warning(sysText('请只选择一行数据'))
        return
      }
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        // 按钮栏按钮：必须选择一行数据才能打开弹窗
        if (selectedRows.value.length === 0 && !currentRow.value) {
          ElMessage.warning(sysText('请先选择一行数据'))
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

const {
  visible: operationVisible, config: operationConfig, busy: operationBusy,
  start: startOperation, submit: submitOperation, remove
} = useButtonOperation({
  t: (key, params) => params ? t(key, params) : t(key),
  execute: (...args) => executeButtonAction(...args),
  menuId: () => getMenuId() || findMenuByUrl(userStore.menusList || [], route.path)?.id
})

function primaryKeyOf(columns?: any[]) {
  return columns?.find((col: any) => col?.isPrimaryKey === true)?.field || 'id'
}

function handleOperationButtonClick(btn: any, row?: any) {
  const selectedData = btn.selectionMode === 'none' ? [] : selectedRows.value.length
    ? selectedRows.value : row ? [row] : currentRow.value ? [currentRow.value] : []
  return startOperation({
    button: btn, selectedData, title: getOperationTitle(btn),
    primaryKey: primaryKeyOf(menuConfig.value?.columnList),
    fieldLabels: menuConfig.value?.i18nData?.buttons?.[btn.buttonCode || btn.typeCode]?.dialogConfig?.columns,
    confirm: btn.formDialogTitle ? () => ElMessageBox.confirm(
      getOperationTitle(btn), getButtonLabel(btn), { type: 'warning' }
    ).then(() => true, () => false) : undefined,
    refresh: () => getPageData()
  })
}

function handleRightTableOperationButtonClick(btn: any, row?: any) {
  const selectedData = btn.selectionMode === 'none' ? [] : rightSelectedRows.value.length
    ? rightSelectedRows.value : row ? [row] : rightCurrentRow.value ? [rightCurrentRow.value] : []
  return startOperation({
    button: btn, selectedData, detailTableIndex: 0, dataMapping: rightTreeConfig.value?.dataMapping,
    primaryKey: primaryKeyOf(rightTreeConfig.value?.columnList),
    title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
    confirm: btn.formDialogTitle ? () => ElMessageBox.confirm(
      btn.formDialogTitle, btn.buttonName || btn.buttonCode, { type: 'warning' }
    ).then(() => true, () => false) : undefined,
    refresh: () => loadRightTableData()
  })
}

function flattenGrid(rows: any[]): any[] {
  return rows.flatMap(row => row.__gridChildren ? [row, ...flattenGrid(row.__gridChildren)] : [row])
}

function getExportContext() {
  const menuId = getMenuId() || findMenuByUrl(userStore.menusList || [], route.path)?.id
  return {
    menuId: menuId ? String(menuId) : undefined,
    pageName: menuConfig.value.pageName,
    primaryKey: exportKey(menuConfig.value.columnList),
    size: pagination.size, detailCount: isTreePage.value ? 0 : detailTablesConfig.value.length,
    current: pagination.current,
    rows: isGrid.value ? flattenGrid(tableData.value) : tableData.value,
    byKey: isGrid.value,
    selected: selectedRows.value,
    params: pageFilters(searchForm, searchableColumns.value),
    sortField: pagination.sortField || (isGrid.value ? menuConfig.value.layout?.idField || 'id' : menuConfig.value.sortField),
    sortOrder: pagination.sortOrder || menuConfig.value.sortOrder || 'ASC'
  }
}

// 行按钮点击
const handleRowButtonClick = async (btn: any, row: any) => {
  if (btn.typeCode === 'ButtonType_ExportButton') return exportDialog.value?.open(btn, { ...getExportContext(), selected: [row] })
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {})
  if (inlineEdit.value) return
  if (btn.typeCode === 'ButtonType_EditButton' && btn.inlineEdit) return startInlineEdit(btn, row)
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      isEditingRightTable.value = false
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${localizedPageName.value}`
      // 清空表单
      Object.keys(editForm).forEach(key => delete editForm[key])
      // 清空上传文件列表
      resetUploadFileLists()
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error(sysText('编辑按钮未配置表单字段，请先配置'))
        return
      }
      // 初始化所有配置的字段
      let allColumns: any[] = []
      try {
        allColumns = JSON.parse(btn.formFields)
        if (!Array.isArray(allColumns) || allColumns.length === 0) {
          ElMessage.error(sysText('编辑按钮表单字段配置为空，请先配置'))
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error(sysText('编辑按钮表单字段配置格式错误'))
        return
      }
      allColumns.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          editForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
          editForm[col.field] = []
        } else {
          editForm[col.field] = ''
        }
      })
      // 填充数据（转换布尔值）
      Object.assign(editForm, convertRowDataForEdit(row))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, selectedRows.value.length ? selectedRows.value : [row], () => getPageData())
      break
    }

    case 'ButtonType_OperationButton': {
      await handleOperationButtonClick(btn, row)
      break
    }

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
          ElMessage.error(sysText('未配置操作API或SQL或存储过程'))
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
          ElMessage.success(sysText('操作成功'))
        }

        getPageData()
      } catch (error: any) {
        showFailure(error, t('message.operationFailed'))
      }
      break
  }
}

// 主表右键菜单处理
const handleTableContextMenu = (row: any, column: any, event: MouseEvent) => {
  event.preventDefault()
  if (inlineEdit.value) return
  contextMenuCurrentRow.value = row
  contextMenuColumn.value = column
  contextMenuPosition.value = { x: event.clientX, y: event.clientY }
  contextMenuVisible.value = true
}

const handleContextQuickAction = async (key: string) => {
  const row = contextMenuCurrentRow.value
  const column = contextMenuColumn.value
  closeContextMenu()
  if (!row) return
  if (key === 'copy-cell') {
    const col = masterVisibleColumns.value.find(item => item.field === column?.property)
    if (!col) return
    await copyWithMessage(cellCopyText(col, row))
    return
  }
  if (key === 'copy-row') {
    const header = masterVisibleColumns.value.map(col => getColumnLabel(col)).join('\t')
    const values = masterVisibleColumns.value.map(col => cellCopyText(col, row)).join('\t')
    await copyWithMessage(`${header}\n${values}`)
  }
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
const handleCustomPage = async (btn: any, row: any, detailIndex?: number) => {
  // 使用 pageType 和 pageValue
  if (btn.pageType === 'component' || btn.pageType === 'url') {
    const value = btn.pageValue
    if (!value) {
      ElMessage.warning(sysText('未配置组件或路径'))
      return
    }

    menuApi.reportButton(getMenuId(), btn.buttonCode, detailIndex)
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

  ElMessage.warning(sysText('请先配置页面类型和组件名/路径'))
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
const openButtonPageDialog = async (btn: any, row: any, detailIndex?: number) => {
  if (!btn.pageConfig) {
    ElMessage.warning(sysText('按钮未配置弹窗页面'))
    return
  }

  const openCheck = checkButtonPageOpenCondition(btn.pageConfig, row)
  if (!openCheck.allowed) {
    ElMessage.warning(sysText(openCheck.message || '当前数据不满足打开条件'))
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
  menuApi.reportButton(getMenuId(), btn.buttonCode, detailIndex)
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

    // 如果通过按钮代码判断是从表按钮，强制设置 isEditingRightTable 为 true
    if (isDetailButton && !isEditingRightTable.value) {
      isEditingRightTable.value = true
    }

    // 优先使用已保存的按钮配置（在点击按钮时已经设置）
    if (currentButton.value && currentButton.value.typeCode === `ButtonType_${dialogMode.value.charAt(0).toUpperCase() + dialogMode.value.slice(1)}Button`) {
      currentBtn = currentButton.value
    } else {
      // 如果没有已保存的按钮配置，则查找
      if (dialogMode.value === 'add') {
        // 新增：查找新增按钮
        if (isEditingRightTable.value) {
          // 树表关联页面右侧从表新增
          currentBtn = rightButtonBarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
        } else {
          // 主表新增
          currentBtn = buttonBarButtons.value.find((btn: any) => btn.typeCode === 'ButtonType_AddButton')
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
      ElMessage.error(sysText('未找到对应的按钮配置'))
      return
    }

    // 检查是否配置了API、SQL或存储过程
    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn) && !hasButtonStoredProcedure(currentBtn)) {
      ElMessage.error(sysText('未配置保存API或SQL'))
      return
    }

    // 转换 MultiSelect 数值为逗号分隔的字符串
    const submitData = { ...editForm }
    // 根据当前编辑的是主表还是从表，使用对应的列配置
    const columnList = isEditingRightTable.value ? rightTreeConfig.value?.columnList : menuConfig.value?.columnList
    if (columnList) {
      columnList.forEach((col: any) => {
        if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
          if (Array.isArray(submitData[col.field])) {
            submitData[col.field] = submitData[col.field].join(',')
          }
        }
      })
    }

    // 如果编辑的是右侧从表，需要传递 dataMapping 配置
    let detailParams = undefined
    if (isEditingRightTable.value && rightTreeConfig.value?.dataMapping) {
      detailParams = {
        detailTableIndex: 0,
        dataMapping: rightTreeConfig.value.dataMapping || []
      }
    }

    // 执行保存操作 (传表单数据和从表参数)
    const result = await executeButtonAction(currentBtn, submitData, menuId, detailParams)

    // 检查是否成功更新了数据
    if (hasButtonStoredProcedure(currentBtn)) {
      ElMessage.success(operationMessage(result) || t('message.saveSuccess'))
    } else if (result && result.total !== undefined) {
      // 将 total 转换为数字（可能是字符串类型）
      const affectedRows = typeof result.total === 'string' ? parseInt(result.total, 10) : result.total
      if (affectedRows === 0) {
        ElMessage.warning(sysText('保存成功，但没有数据被更新（可能是数据已被其他用户修改）'))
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
      if (isTreePage.value) {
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
      showFailure(error, t('message.operationFailed'))
    }
  }
}

// ==================== 按钮API调用相关函数 ====================

const executeButtonAction = createButtonAction(() => ({
  columns: menuConfig.value?.columnList,
  details: menuConfig.value?.detailTables,
  buttonFieldMapping: menuConfig.value?.buttonFieldMapping,
  master: currentMasterRow.value,
  tree: selectedTreeNode.value
}))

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
    else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource) {
      // 转换为字符串，确保与字典的 id (itemValue) 类型匹配
      converted[col.field] = value != null ? String(value) : value
    }
    // 多选下拉框 / 树形多选类型：将逗号分隔的字符串转换为数组
    else if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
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

const visibleMedia = useAuthedMediaScope()

function visibleUploadPaths(): string[] {
  const paths: string[] = []
  const pushImage = (columns: any[] | undefined, row: any) => {
    if (!columns || !row) return
    for (const col of columns) {
      if (col.controlTypeCode !== 'ControlType_ImageUpload') continue
      if (row[col.field]) paths.push(String(row[col.field]))
    }
  }
  const columns = menuConfig.value?.columnList
  for (const row of tableData.value) pushImage(columns, row)
  pushImage(columns, viewFormData)
  detailTablesConfig.value.forEach((detail: any, index: number) => {
    for (const row of detailTablesData.value[index] || []) {
      pushImage(detail.columnList, row)
    }
  })
  for (const col of columns || []) {
    if (col.controlTypeCode === 'ControlType_FileUpload' && detailEditForm[col.field]) {
      paths.push(String(detailEditForm[col.field]))
    }
  }
  return paths
}

watch(
  [tableData, detailTablesData, menuConfig, detailTablesConfig, () => viewFormData, () => detailEditForm],
  () => visibleMedia.retain(visibleUploadPaths()),
  { deep: true }
)

// 监听 menuId 变化，重新加载数据
watch(() => props.menuId, (newMenuId) => {
  if (newMenuId && isInitialized.value) {
    // 重置状态
    inlineEdit.value = null
    tableData.value = []
    showFlow.value = false
    rightRequest++
    rightTableLoading.value = false
    treeVersion++
    treeLoading.value = false
    treeData.value = []
    selectedTreeNode.value = null
    rightTableData.value = []
    rightCurrentRow.value = null
    rightSelectedRows.value = []
    rightPagination.current = 1
    Object.keys(rightSearchForm).forEach(key => delete rightSearchForm[key])
    menuConfig.value = null
    pageVersion++
    loading.value = false
    clearMasterSelection()
    detailTablePagination.value = {}
    resetOptions()
    pagination.current = 1
    Object.keys(searchForm).forEach(key => delete searchForm[key])

    // 重新加载（传入 true 确保字典先加载）
    void initializePage()
  }
})

// ========== 从表相关函数 ==========

const {
  getDetailTableData, getDetailTableDisplayColumns, getDetailTableButtonBarButtons,
  getDetailTableRowButtons, getDetailTableContextMenuButtons
} = useDetailTable({
  tables: detailTablesConfig,
  rows: detailTablesData,
  autoColumns: detailTableAutoColumns,
  canUse: userStore.hasButtonPermission
})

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

  return col.columnName || col.field || ''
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
    } else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource) {
      converted[col.field] = value != null ? String(value) : value
    } else if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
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

  const fields = parseFormFields(currentButton.value?.formFields)
  if (fields.length) return fields.filter(col => !col.isHidden)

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
function handleDetailTableExport(table: any, index: number, btn: any, row?: any) {
  const right = isTreePage.value && index === 0
  if (right ? rightTableLoading.value : detailTableLoading.value[index]) return
  const graph = right && showFlow.value
  const page = right ? rightPagination : detailTablePagination.value[index]
  const sort = right ? rightPagination : detailSorts.value[index]
  const parent = right ? selectedTreeNode.value : currentMasterRow.value
  const rows = right ? rightTableData.value : detailTablesData.value[index] || []
  exportDialog.value?.open(btn, detailScope(table, index, parent, {
    menuId: getMenuId(), pageName: getDetailTableLabel(table, index),
    params: right ? pageFilters(rightSearchForm, rightSearchableColumns.value) : {},
    rows, selected: row ? [row] : right ? rightSelectedRows.value : detailTableSelectedRows.value[index] || [],
    current: graph ? 1 : page?.current || 1, size: graph ? rows.length : page?.size || DEFAULT_PAGE_SIZE,
    sortField: graph ? menuConfig.value.flowConfig?.idField : sort?.sortField,
    sortOrder: graph ? 'ASC' : sort?.sortOrder, byKey: graph
  }))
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
      ElMessage.error(sysText('从表索引无效'))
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
      ElMessage.error(sysText('未找到对应的按钮配置'))
      return
    }

    if (!hasButtonApi(currentBtn) && !hasButtonSql(currentBtn)) {
      ElMessage.error(sysText('未配置保存API或SQL'))
      return
    }

    // 转换 MultiSelect 数值
    const submitData = { ...detailEditForm }
    if (detailTable.columnList) {
      detailTable.columnList.forEach((col: any) => {
        if ((col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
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

    // 传递从表参数（含 dataMapping），供 executeButtonAction
    // 自动补全 INSERT 中缺失的关联字段（如 order_id），避免后端收到参数但 SQL 未引用导致
    // NOT NULL 字段无默认值报错。
    const detailParams = {
      detailTableIndex: dtIndex,
      dataMapping: detailTable.dataMapping || []
    }
    await executeButtonAction(currentBtn, submitData, menuId, detailParams)

    ElMessage.success(t('message.saveSuccess'))
    detailEditDialogVisible.value = false
    await loadDetailTableData()
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') {
      showFailure(error, t('message.operationFailed'))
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
  if (btn.typeCode === 'ButtonType_ImportButton') {
    const masterRow = currentMasterRow.value || currentRow.value
    if (!masterRow && !selectedTreeNode.value) {
      ElMessage.warning(sysText('请先选择一条主表数据'))
      return
    }
    importDialog.value?.open({
      menuId: getMenuId() || '',
      buttonCode: btn.buttonCode,
      buttonName: getDetailTableButtonLabel(btn, dtIndex),
      pageName: getDetailTableLabel(detailTable, dtIndex),
      detailTableIndex: dtIndex,
      parentData: buildParentData(dtIndex === 0 && isTreePage.value ? selectedTreeNode.value : masterRow, detailTable.dataMapping)
    })
    return
  }
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {}, dtIndex)
  if (btn.typeCode === 'ButtonType_EditButton') {
    const rows = detailActionRows(detailTablesData.value[dtIndex] || [],
      detailTableSelectedRows.value[dtIndex] || [], detailCurrentRows.value[dtIndex])
    if (rows.length !== 1) return ElMessage.warning(sysText('请选择一行数据进行编辑'))
    return handleDetailTableRowButtonClick(detailTable, btn, rows[0], dtIndex)
  }
  currentDetailTableIndex.value = dtIndex
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      detailDialogMode.value = 'add'
      detailDialogTitle.value = `${t('common.add')} - ${getDetailTableLabel(detailTable, dtIndex)}`
      // 清空表单
      resetUploadFileLists()
      Object.keys(detailEditForm).forEach(key => delete detailEditForm[key])

      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error(sysText('新增按钮未配置表单字段，请先配置'))
        return
      }
      // 获取所有配置的字段（包括隐藏字段），用于初始化表单数据
      let allDetailAddFormFields: any[] = []
      try {
        allDetailAddFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(allDetailAddFormFields) || allDetailAddFormFields.length === 0) {
          ElMessage.error(sysText('新增按钮表单字段配置为空，请先配置'))
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error(sysText('新增按钮表单字段配置格式错误'))
        return
      }

      // 初始化所有字段的默认值（包括隐藏字段和只读字段）
      allDetailAddFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          detailEditForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, detailTableSelectedRows.value[dtIndex] || [],
        () => loadDetailTableData(),
        { detailTableIndex: dtIndex, dataMapping: detailTable.dataMapping || [] })
      break
    }

    case 'ButtonType_ExportButton':
      handleDetailTableExport(detailTable, dtIndex, btn)
      break

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮（按钮栏）
      // 检查是否是弹窗配置页面，传递当前主表行数据
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, currentMasterRow.value || {}, dtIndex)
        return
      }
      await handleCustomPage(btn, currentMasterRow.value || {}, dtIndex)
      break

    default: {
      const selectedData = btn.selectionMode === 'none' ? [] : detailActionRows(
        detailTablesData.value[dtIndex] || [],
        detailTableSelectedRows.value[dtIndex] || [],
        detailCurrentRows.value[dtIndex]
      )
      await startOperation({
        button: btn, selectedData, detailTableIndex: dtIndex, dataMapping: detailTable.dataMapping,
        primaryKey: primaryKeyOf(detailTable?.columnList),
        emptyData: currentMasterRow.value,
        title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
        refresh: () => loadDetailTableData()
      })
      break
    }
  }
}

// 从表行按钮点击
const handleDetailTableRowButtonClick = async (detailTable: any, btn: any, row: any, dtIndex: number) => {
  if (btn.typeCode === 'ButtonType_ExportButton') return handleDetailTableExport(detailTable, dtIndex, btn, row)
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {}, dtIndex)
  if (inlineEdit.value) return
  if (btn.typeCode === 'ButtonType_EditButton' && btn.inlineEdit) return startInlineEdit(btn, row, dtIndex)
  currentDetailTableIndex.value = dtIndex
  currentButton.value = btn
  currentDetailRow.value = row

  switch (btn.typeCode) {
    case 'ButtonType_EditButton':
      detailDialogMode.value = 'edit'
      detailDialogTitle.value = `${t('common.edit')} - ${getDetailTableLabel(detailTable, dtIndex)}`
      resetUploadFileLists()
      Object.keys(detailEditForm).forEach(key => delete detailEditForm[key])
      // 检查是否配置了表单字段
      if (!btn.formFields || btn.formFields.trim() === '') {
        ElMessage.error(sysText('编辑按钮未配置表单字段，请先配置'))
        return
      }
      // 初始化所有字段（包括隐藏字段）
      let detailEditFormFields: any[] = []
      try {
        detailEditFormFields = JSON.parse(btn.formFields)
        if (!Array.isArray(detailEditFormFields) || detailEditFormFields.length === 0) {
          ElMessage.error(sysText('编辑按钮表单字段配置为空，请先配置'))
          return
        }
      } catch (e) {
        console.error('解析按钮表单字段失败:', e)
        ElMessage.error(sysText('编辑按钮表单字段配置格式错误'))
        return
      }
      detailEditFormFields.forEach((col: any) => {
        if (col.controlTypeCode === 'ControlType_Boolean' ) {
          detailEditForm[col.field] = 0
        } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
    case 'ButtonType_SoftDeleteButton': {
      const selected = detailTableSelectedRows.value[dtIndex] || []
      await remove(btn, selected.length ? selected : [row],
        () => loadDetailTableData(),
        { detailTableIndex: dtIndex, dataMapping: detailTable.dataMapping || [] })
      break
    }

    case 'ButtonType_OperationButton': {
      const selected = detailTableSelectedRows.value[dtIndex] || []
      const selectedData = btn.selectionMode === 'none' ? [] : selected.length ? selected : [row]
      await startOperation({
        button: btn, selectedData, detailTableIndex: dtIndex, dataMapping: detailTable.dataMapping,
        primaryKey: primaryKeyOf(detailTable?.columnList),
        emptyData: currentMasterRow.value,
        title: btn.formDialogTitle || `操作 - ${btn.buttonName || btn.buttonCode}`,
        confirm: btn.formDialogTitle ? () => ElMessageBox.confirm(
          btn.formDialogTitle, btn.buttonName || btn.buttonCode, { type: 'warning' }
        ).then(() => true, () => false) : undefined,
        refresh: () => loadDetailTableData()
      })
      break
    }

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, row, dtIndex)
        return
      }
      await handleCustomPage(btn, row, dtIndex)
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
          ElMessage.error(sysText('未配置操作API或SQL或存储过程'))
          return
        }

        const result = await executeButtonAction(btn, ensureDetailPrimaryKeyAsString(row, detailTable), menuId, {
          detailTableIndex: dtIndex,
          dataMapping: detailTable?.dataMapping || []
        })
        if (result && typeof result === 'object' && result.message) {
          ElMessage.success(result.message)
        } else {
          ElMessage.success(sysText('操作成功'))
        }
        await loadDetailTableData()
      } catch (error: any) {
        if (error !== 'cancel' && error !== 'close') {
          showFailure(error, t('message.operationFailed'))
        }
      }
      break
  }
}

const handleDetailTableRowClick = (row: any, column?: any) => {
  settleInlineRowClick(row, column)
}

// 从表右键菜单处理
const handleDetailTableContextMenu = (detailTable: any, dtIndex: number, row: any, _column: any, event: MouseEvent) => {
  if (inlineEdit.value) return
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

// 检查从表是否启用分页
const isDetailTablePaginationEnabled = (index: number): boolean => {
  const detailTable = detailTablesConfig.value[index]
  // 默认启用分页
  return detailTable.enablePagination !== 0
}

// ==================== 树表关联页面方法 ====================

// 加载左侧树数据
let treeVersion = 0
const loadTreeData = async () => {
  if (!leftTreeConfig.value) return

  const version = ++treeVersion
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

    if (version !== treeVersion) return
    treeData.value = (result as any).data || result || []
  } catch (error) {
    if (version !== treeVersion) return
    showFailure(error, t('message.loadDataFailed'))
    treeData.value = []
  } finally {
    if (version === treeVersion) treeLoading.value = false
  }
}

// 处理树节点点击
const handleTreeNodeClick = (data: any) => {
  if (isFlowPage.value && String(data.id).startsWith('GROUP_') && data.level === 0) return
  if (!leaveInlineEditIfClean()) return
  selectedTreeNode.value = data
  rightPagination.current = 1
  // 加载右侧列表数据
  loadRightTableData()
}

function isTreeGroupNode(data: any) {
  return !!data && String(data.id).startsWith('GROUP_') && data.level === 0
}

const treeContextMenuButtons = computed(() => {
  const buttons = contextMenuButtons.value
  if (!isTreeGroupNode(treeContextMenuCurrentNode.value)) return buttons
  return buttons.filter((btn: any) =>
    btn.typeCode === 'ButtonType_AddButton'
    || (btn.typeCode === 'ButtonType_OperationButton' && btn.selectionMode === 'none')
  )
})

// 处理树节点右键菜单
const handleTreeNodeContextMenu = (event: MouseEvent, data: any) => {
  if (inlineEdit.value) return
  event.preventDefault()
  event.stopPropagation()

  treeContextMenuCurrentNode.value = data
  if (treeContextMenuButtons.value.length === 0) {
    treeContextMenuVisible.value = false
    return
  }
  // 设置右键菜单位置和当前节点数据
  treeContextMenuPosition.value = { x: event.clientX, y: event.clientY }
  treeContextMenuVisible.value = true
}

function treeNodeRow(nodeData: any) {
  const primaryKey = leftTreeConfig.value?.treeConfig?.valueField || primaryKeyOf(menuConfig.value?.columnList)
  const base = nodeData?.data && typeof nodeData.data === 'object' ? { ...nodeData.data } : { ...nodeData }
  if (nodeData?.id !== undefined) {
    if (primaryKey && base[primaryKey] === undefined) base[primaryKey] = nodeData.id
    if (base.id === undefined) base.id = nodeData.id
  }
  return base
}

// 处理树节点右键菜单按钮点击
const handleTreeContextMenuClick = async (btn: any) => {
  treeContextMenuVisible.value = false

  if (!treeContextMenuCurrentNode.value) return

  const nodeData = treeContextMenuCurrentNode.value
  if (btn.typeCode === 'ButtonType_ExportButton') {
    return exportDialog.value?.open(btn, { ...getExportContext(), rows: [], selected: [nodeData.data || nodeData] })
  }
  currentButton.value = btn

  switch (btn.typeCode) {
    case 'ButtonType_AddButton': {
      // 新增子节点：操作主表（树表），使用按钮表单字段或主表列配置
      isEditingRightTable.value = false
      dialogMode.value = 'add'
      dialogTitle.value = `${t('common.add')} - ${leftTreeConfig.value?.tableLabel || '树节点'}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      const addFields = parseFormFields(btn.formFields)
      const initFields = addFields.length ? addFields : (menuConfig.value?.columnList || [])
      const groupField = leftTreeConfig.value?.treeConfig?.groupMode ? leftTreeConfig.value.treeConfig.groupField : undefined
      const groupVal = groupField ? nodeData?.data?.[groupField] : undefined
      initFields.forEach((col: any) => {
        if (!col.isHidden) {
          if (col.controlTypeCode === 'ControlType_Boolean') {
            if (groupField && col.field === groupField && groupVal != null && groupVal !== '') {
              editForm[col.field] = String(groupVal)
            } else {
              editForm[col.field] = '1'
            }
          } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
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
      showEditDialog.value = true
      break
    }

    case 'ButtonType_EditButton':
      // 编辑树节点：操作主表（树表），使用主表的字段配置
      isEditingRightTable.value = false
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${leftTreeConfig.value?.tableLabel || '树节点'}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      Object.assign(editForm, convertRowDataForEdit(treeNodeRow(nodeData)))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, treeNodeRow(nodeData), () => {
        if (selectedTreeNode.value?.id === nodeData.id) {
          rightTableData.value = []
          rightPagination.total = 0
          selectedTreeNode.value = null
        }
        return loadTreeData()
      })
      break
    }

    case 'ButtonType_OperationButton': {
      const row = treeNodeRow(nodeData)
      await startOperation({
        button: btn,
        selectedData: btn.selectionMode === 'none' ? [] : [row],
        primaryKey: leftTreeConfig.value?.treeConfig?.valueField || primaryKeyOf(menuConfig.value?.columnList),
        title: getOperationTitle(btn),
        fieldLabels: menuConfig.value?.i18nData?.buttons?.[btn.buttonCode || btn.typeCode]?.dialogConfig?.columns,
        confirm: btn.formDialogTitle ? () => ElMessageBox.confirm(
          getOperationTitle(btn), getButtonLabel(btn), { type: 'warning' }
        ).then(() => true, () => false) : undefined,
        refresh: async () => {
          await loadTreeData()
          if (selectedTreeNode.value) await loadRightTableData()
        }
      })
      break
    }

    default:
      // 其他操作按钮
      try {
        const menuId = getMenuId()
        if (!menuId) {
          ElMessage.error(t('message.loadDataFailed'))
          return
        }

        if (!hasButtonApi(btn) && !hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) {
          ElMessage.error(sysText('未配置操作API或SQL或存储过程'))
          return
        }

        // 传递树节点完整数据（含真实主键）
        const result = await executeButtonAction(btn, treeNodeRow(nodeData), menuId)

        ElMessage.success(operationMessage(result) || sysText('操作成功'))

        // 刷新树数据
        await loadTreeData()
        if (selectedTreeNode.value) await loadRightTableData()
      } catch (error: any) {
        showFailure(error, t('message.operationFailed'))
      }
      break
  }
}

// 加载右侧列表数据
function selectFlowNode(row: any) {
  rightCurrentRow.value = row
  rightSelectedRows.value = [row]
}

const loadRightTableData = async () => {
  const requestId = ++rightRequest
  rightTableLoading.value = false
  if (treeDetails.value) {
    clearMasterSelection()
  }
  if (isFlowPage.value || treeDetails.value) rightTableData.value = []
  rightCurrentRow.value = null
  rightSelectedRows.value = []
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

    const query = pageFilters(rightSearchForm, rightSearchableColumns.value)

    // 调用动态查询接口获取右侧列表数据
    // 树表关联模式：使用 parentData 传递树节点数据，支持多字段关联

    const parentData = buildParentData(selectedTreeNode.value, rightTreeConfig.value?.dataMapping)

    const graph = showFlow.value && isFlowPage.value
    const params = {
      menuId, detailTableIndex: 0, parentData, params: query,
      pageNum: graph ? 1 : rightPagination.current,
      pageSize: graph ? 200 : rightPagination.size,
      sortField: graph ? menuConfig.value.flowConfig?.idField : rightPagination.sortField || rightTreeConfig.value.sortField || '',
      sortOrder: graph ? 'ASC' as const : rightPagination.sortOrder || rightTreeConfig.value.sortOrder || 'ASC'
    }
    const result = await queryPage(params)
    if (requestId !== rightRequest) return
    if (graph) {
      if (Number(result.total) > 2000) throw new Error(sysText('请缩小查询范围后展示流程图（最多 2000 个节点）'))
      while (result.records.length < Number(result.total)) {
        const page = await queryPage({ ...params, pageNum: ++params.pageNum })
        if (requestId !== rightRequest) return
        if (!page.records?.length) throw new Error(sysText('数据已变化，请刷新'))
        result.records.push(...page.records)
      }
    }

    const { total, size, current } = result
    rightTableData.value = normalizeRows(result.records)
    if (graph) return
    rightPagination.total = total
    rightPagination.current = current
    rightPagination.size = size
  } catch (error) {
    if (requestId !== rightRequest) return
    showFailure(error, t('message.loadDataFailed'))
    rightTableData.value = []
  } finally {
    if (requestId === rightRequest) rightTableLoading.value = false
  }
}

// 右侧列表查询
const handleRightSearch = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  rightPagination.current = 1
  loadRightTableData()
}

const handleRightResetSearch = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  resetSearchForm(rightSearchForm, rightSearchableColumns.value)
  rightPagination.current = 1
  loadRightTableData()
}

// 右侧列表按当前查询条件刷新
const handleRightRefresh = () => {
  if (inlineEdit.value) return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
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
const handleRightRowClick = (row: any, column?: any) => {
  if (!settleInlineRowClick(row, column)) return
  rightCurrentRow.value = row
  if (treeDetails.value) {
    resetDetailRows()
    currentMasterRow.value = row
    loadDetailTableData()
  }
}

// 右侧列表选择行
const handleRightSelectionChange = (rows: any[]) => {
  rightSelectedRows.value = rows
}

// 右侧列表按钮点击
const handleRightButtonClick = async (btn: any) => {
  if (btn.typeCode === 'ButtonType_ExportButton') return handleDetailTableExport(rightTreeConfig.value, 0, btn)
  if (btn.typeCode === 'ButtonType_ImportButton') {
    if (isTreePage.value && !selectedTreeNode.value) {
      ElMessage.warning(sysText('请先选择左侧树数据'))
      return
    }
    importDialog.value?.open({
      menuId: getMenuId() || '',
      buttonCode: btn.buttonCode,
      buttonName: getButtonLabel(btn),
      pageName: rightTreeConfig.value?.tableLabel || localizedPageName.value,
      detailTableIndex: 0,
      parentData: buildParentData(selectedTreeNode.value, rightTreeConfig.value?.dataMapping)
    })
    return
  }
  // 流程图没有可编辑的表格行，沿用同一按钮的弹窗表单。
  if (showFlow.value && btn.inlineEdit) btn = { ...btn, inlineEdit: false }
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {}, 0)
  currentButton.value = btn
  const rows = btn.typeCode === 'ButtonType_EditButton' && btn.inlineEdit
    ? detailActionRows(rightTableData.value, rightSelectedRows.value, rightCurrentRow.value)
    : hasRightBatchOperation.value
    ? rightSelectedRows.value
    : (rightCurrentRow.value ? [rightCurrentRow.value] : [])

  switch (btn.typeCode) {
    case 'ButtonType_AddButton':
      // 树表关联页面：检查是否已选择左侧树节点
      if (isTreePage.value && !selectedTreeNode.value) {
        ElMessage.warning(sysText('请先选择左侧树数据'))
        return
      }

      // 标记为编辑右侧从表（新增时也需要设置，以便保存时使用正确的按钮配置）
      isEditingRightTable.value = true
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
            } else if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
              editForm[col.field] = []
            } else {
              editForm[col.field] = ''
            }
          }
        })

        // 自动填充 dataMapping 配置的字段值
        if (rightTreeConfig.value?.dataMapping && selectedTreeNode.value) {
          rightTreeConfig.value.dataMapping.forEach((mapping: any) => {
            const column = rightTreeConfig.value.columnList.find((c: any) => c.field === mapping.targetField)
            if (column) {
              // 即使字段隐藏或只读，也要填充值
              let sourceValue = selectedTreeNode.value[mapping.sourceField]
              // 尝试从 data 属性获取
              if (sourceValue === undefined && selectedTreeNode.value.data) {
                sourceValue = selectedTreeNode.value.data[mapping.sourceField]
              }
              if (sourceValue !== undefined && sourceValue !== null) {
                editForm[mapping.targetField] = sourceValue
              }
            }
          })
        }
      }
      showEditDialog.value = true
      break

    case 'ButtonType_OperationButton':
      await handleRightTableOperationButtonClick(btn)
      break

    case 'ButtonType_EditButton':
      // 右侧列表按钮栏的编辑按钮：支持单选编辑
      if (rows.length === 0) {
        ElMessage.warning(sysText('请先选择一行数据'))
        return
      }
      if (rows.length > 1) {
        ElMessage.warning(sysText('编辑操作只能选择一行数据'))
        return
      }
      if (btn.inlineEdit) return startInlineEdit(btn, rows[0], 0)
      // 标记为编辑右侧从表
      isEditingRightTable.value = true
      dialogMode.value = 'edit'
      dialogTitle.value = `${t('common.edit')} - ${rightTreeConfig.value?.tableLabel || ''}`
      Object.keys(editForm).forEach(key => delete editForm[key])
      resetUploadFileLists()
      Object.assign(editForm, convertRowDataForEdit(rows[0]))
      showEditDialog.value = true
      break

    case 'ButtonType_DeleteButton':
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, rows, () => loadRightTableData(),
        { detailTableIndex: 0, dataMapping: rightTreeConfig.value?.dataMapping || [] })
      break
    }

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        // 按钮栏按钮：必须选择表格行数据才能打开弹窗（树节点不算）
        if (rightSelectedRows.value.length === 0 && !rightCurrentRow.value) {
          ElMessage.warning(sysText('请先选择一行数据'))
          return
        }
        // 按钮栏按钮：传递选中的行作为父数据
        const parentData = rightSelectedRows.value.length > 0
          ? rightSelectedRows.value[0]
          : rightCurrentRow.value
        await openButtonPageDialog(btn, parentData, 0)
        return
      }
      await handleCustomPage(btn, rightSelectedRows.value.length > 0 ? rightSelectedRows.value[0] : rightCurrentRow.value || selectedTreeNode.value || {}, 0)
      break

    default:
      ElMessage.info(t('message.operationFailed'))
  }
}

// 右侧列表行按钮点击
const handleRightRowButtonClick = async (btn: any, row: any) => {
  if (btn.typeCode === 'ButtonType_ExportButton') return handleDetailTableExport(rightTreeConfig.value, 0, btn, row)
  if (btn.typeCode === 'ButtonType_AddButton' && btn.inlineEdit) return startInlineEdit(btn, {}, 0)
  if (inlineEdit.value) return
  if (btn.typeCode === 'ButtonType_EditButton' && btn.inlineEdit) return startInlineEdit(btn, row, 0)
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
    case 'ButtonType_SoftDeleteButton': {
      await remove(btn, row, () => loadRightTableData(),
        { detailTableIndex: 0, dataMapping: rightTreeConfig.value?.dataMapping || [] })
      break
    }

    case 'ButtonType_OperationButton': {
      await handleRightTableOperationButtonClick(btn, row)
      break
    }

    case 'ButtonType_CustomDialog':
      // 自定义页面按钮
      // 检查是否是弹窗配置页面
      if (btn.pageType === 'configPage' && btn.pageConfig) {
        await openButtonPageDialog(btn, row, 0)
        return
      }
      await handleCustomPage(btn, row, 0)
      break

    default:
      ElMessage.info(t('message.operationFailed'))
  }
}

async function initializePage() {
  if (!await getPageConfig()) return
  if (!isTreePage.value) return getPageData(true)
  const version = configVersion
  await loadDictionaryData()
  if (version === configVersion) await loadTreeData()
}

onMounted(() => {
  // 加载页面配置和数据
  // keep-alive 会缓存组件状态，切换标签页时不会重新加载
  if (!isInitialized.value) {
    isInitialized.value = true
    void initializePage()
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

  onUnmountedCleanup = () => {
    document.removeEventListener('click', handleClick, true)
    document.removeEventListener('contextmenu', handleContextMenu, true)
  }
})

let onUnmountedCleanup: (() => void) | undefined
onUnmounted(() => {
  onUnmountedCleanup?.()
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

  .combined-tabs {
    height: 100%;
    :deep(> .el-tabs__content > .el-tab-pane > .system-data-page) {
      height: 100%;
      overflow: auto;
    }
  }

  .combined-tabs, .detail-tables-tabs {
    display: flex;
    flex-direction: column;
    > :deep(.el-tabs__content) {
      flex: 1;
      min-height: 0;
      > .el-tab-pane {
        display: flex;
        flex-direction: column;
        height: 100%;
        overflow: auto;
      }
    }
  }

  .horizontal {
    display: grid;
    grid-template-columns: var(--split) 8px minmax(0, 1fr);
    grid-template-rows: auto minmax(300px, 1fr);
    > .search-card { grid-column: 1 / -1; }
    > .table-card { grid-area: 2 / 1; min-width: 0; }
    .table-view-toolbar, .active-search-chips { flex: none; }
    > .splitter {
      grid-area: 2 / 2;
      align-self: stretch;
      cursor: col-resize;
      touch-action: none;
      background: var(--el-border-color-lighter);
      &:hover { background: var(--el-color-primary-light-5); }
    }
    > .detail-tables-tabs { grid-area: 2 / 3; min-width: 0; }
  }
  .tree-page {
    display: flex;
    flex-direction: column;
    height: 100%;
    // 抵消 el-row 的半个列间距，避免页签出现横向滚动条。
    padding: 8px 3px;

    &.tree-details {
      > .detail-tables-tabs {
        margin: 8px 0 0 16.6667%;
      }
      > .tree-table-layout { min-height: 320px; }
    }
  }
  .page-content {
    animation: fadeIn 0.3s ease-in-out;
  }

  .button-bar {
    margin-top: 1px;
    padding: 8px 0 0;
    border-top: 1px solid #e2ebf2;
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
    .table-view-toolbar,
    .active-search-chips {
      flex: none;
    }

    // 查询栏样式优化 - 确保按钮固定在右侧
    .search-form-wrapper {
      display: flex;
      flex-wrap: wrap;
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
    flex: 1;
    min-height: 260px;

    .detail-table-button-bar {
      margin-bottom: 8px;
      display: flex;
      gap: 8px;
    }


  }

  // 操作按钮样式优化
  :deep(.operation-button) {
    padding: 0 4px !important;
    margin: 0 2px;
    font-size: 12px;
    white-space: nowrap;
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
    flex: 1;
    min-height: 400px;

    &.flow-layout {
      flex-wrap: nowrap;

      > .tree-column {
        flex: 0 0 clamp(min(180px, 40%), var(--tree-width, max(220px, 16.6667%)), 55%);
        max-width: none;
      }

      > .list-column {
        flex: 1;
        min-width: 0;
        max-width: none;
      }

      .tree-splitter {
        flex: 0 0 8px;
        cursor: col-resize;
        touch-action: none;
        display: grid;
        place-items: center;

        &::after {
          content: '';
          width: 4px;
          height: 36px;
          border-radius: 2px;
          background: var(--el-text-color-placeholder);
        }

        &:hover::after, &:active::after { background: var(--el-color-primary); }
      }
    }

    > .el-col {
      min-height: 0;
      height: 100%;
    }

    .table-card {
      height: 100%;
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
        margin-bottom: 12px;
      }

      .right-table-form {
        flex: 1;
        min-height: 0;
      }

      .el-pagination {
        flex-shrink: 0;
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

</style>
