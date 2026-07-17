<template>
  <div class="menu-management-container">
    <el-row :gutter="20">
      <!-- 左侧：菜单树 -->
      <el-col :span="4">
        <el-card shadow="never" class="tree-card">
          <template #header>
            <div class="card-header">
              <span>菜单树</span>
              <div class="header-actions">
                <el-button type="primary" size="small" @click="handleAddRootMenu">
                  <el-icon><Plus /></el-icon>
                  添加根菜单
                </el-button>
              </div>
            </div>
          </template>
          <el-tree
            ref="menuTreeRef"
            :data="menuTreeData"
            :props="{ label: 'pageName', children: 'children' }"
            node-key="id"
            default-expand-all
            :highlight-current="true"
            @node-click="handleNodeClick"
            @node-contextmenu="handleNodeContextMenu"
          >
            <template #default="{ node, data }">
              <span class="custom-tree-node" @mouseenter="currentNode = data" @mouseleave="currentNode = null">
                <el-icon v-if="data.icon"><component :is="data.icon" /></el-icon>
                <span class="node-label">{{ node.label }}</span>
                <el-dropdown
                  trigger="click"
                  @command="(cmd: string) => handleMenuCommand(cmd, data)"
                  @visible-change="(visible: boolean) => handleDropdownVisibleChange(visible, data)"
                >
                  <span class="node-more-btn" :class="{ show: currentNode?.id === data.id }" @click.stop>
                    <el-icon><MoreFilled /></el-icon>
                  </span>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="add">
                        <el-icon><Plus /></el-icon>
                        <span>添加子菜单</span>
                      </el-dropdown-item>
                      <el-dropdown-item command="copy">
                        <el-icon><DocumentCopy /></el-icon>
                        <span>复制菜单</span>
                      </el-dropdown-item>
                      <el-dropdown-item command="delete" divided>
                        <el-icon><Delete /></el-icon>
                        <span>删除菜单</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </span>
            </template>
          </el-tree>
        </el-card>
      </el-col>

      <!-- 右侧：菜单配置 -->
      <el-col :span="20">
        <el-card shadow="never" class="config-card">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span>{{ selectedMenu ? '编辑菜单' : '菜单配置' }}</span>
              <el-space v-if="selectedMenu || showAddForm">
                <el-button @click="handleCancel">取消</el-button>

                <!-- 新建模式：显示导入配置按钮 -->
                <el-button v-if="!menuForm.id" type="info" @click="handleImportConfig">
                  <el-icon><Upload /></el-icon>
                  导入配置
                </el-button>

                <!-- 编辑模式：显示导出和导入覆盖按钮 -->
                <template v-else>
                  <el-button type="info" @click="handleExportConfig">
                    <el-icon><Download /></el-icon>
                    导出配置
                  </el-button>
                  <el-button type="warning" @click="handleImportOverwrite">
                    <el-icon><Upload /></el-icon>
                    导入覆盖
                  </el-button>
                </template>

                <el-button type="primary" @click="handleSaveMenu">
                  <el-icon><Check /></el-icon>
                  保存菜单
                </el-button>
                <el-button type="success" @click="openI18nConfigDialog" :disabled="!menuForm.id">
                  <el-icon><Switch /></el-icon>
                  多语言配置
                </el-button>
                <el-button type="warning" @click="openArchiveDialog" :disabled="!menuForm.id">
                  <el-icon><Clock /></el-icon>
                  历史记录
                </el-button>
              </el-space>
            </div>
          </template>

          <div v-if="selectedMenu || showAddForm" class="config-content">
            <!-- 加载骨架屏 -->
            <div v-if="isLoadingConfig" class="config-skeleton">
              <el-skeleton :rows="3" animated />
              <el-skeleton :rows="5" animated style="margin-top: 20px;" />
              <el-skeleton :rows="8" animated style="margin-top: 20px;" />
            </div>

            <!-- 实际配置表单 -->
            <div v-else>
            <el-form
              ref="menuFormRef"
              :model="menuForm"
              :rules="menuFormRules"
              label-width="120px"
              class="menu-form"
            >
              <el-row :gutter="20">
                <el-col :span="6">
                  <el-form-item label="上级菜单">
                    <el-tree-select
                      v-model="menuForm.parentId"
                      :data="menuTreeData"
                      :props="{ label: 'pageName', value: 'id', children: 'children' }"
                      placeholder="选择上级菜单（不选则为根菜单）"
                      clearable
                      check-strictly
                      style="width: 100%"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="页面名称" prop="pageName">
                    <el-input v-model="menuForm.pageName" placeholder="请输入页面名称" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="菜单图标">
                    <el-select v-model="menuForm.icon" placeholder="请选择图标" filterable style="width: 100%">
                      <el-option
                        v-for="icon in iconList"
                        :key="icon.name"
                        :label="icon.label"
                        :value="icon.name"
                      >
                        <div style="display: flex; align-items: center; gap: 8px;">
                          <el-icon :size="16">
                            <component :is="icon.name" />
                          </el-icon>
                          <span>{{ icon.label }}</span>
                        </div>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="排序号">
                    <el-input-number v-model="menuForm.sortNumber" :min="0" :max="9999" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="6">
                  <el-form-item label="页面类型" prop="pageType">
                    <el-select v-model="menuForm.pageType" placeholder="请选择页面类型" style="width: 100%">
                      <el-option label="菜单目录" value="directory" />
                      <el-option label="简单页面" value="simple" />
                      <el-option label="主从表页面" value="master_detail" />
                      <el-option label="树表关联页面" value="tree_table" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="菜单位置">
                    <el-select v-model="menuForm.menuPositionCode" placeholder="请选择" style="width: 100%">
                      <el-option label="侧边栏菜单" value="MenuPosition_Sidebar" />
                      <el-option label="顶部菜单" value="MenuPosition_Top" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <!-- 菜单目录提示 -->
              <el-alert
                v-if="menuForm.pageType === 'directory'"
                title="菜单目录不需要配置列、按钮等信息"
                type="info"
                :closable="false"
                style="margin-bottom: 20px;"
              >
                <template #default>
                  <p>菜单目录仅用于组织菜单结构，不需要配置数据库、列、按钮等信息。</p>
                  <p>如果需要配置页面功能，请将页面类型改为"简单页面"或"主从表页面"。</p>
                </template>
              </el-alert>

              <!-- 树表关联页面提示 -->
              <el-alert
                v-if="menuForm.pageType === 'tree_table'"
                title="树表关联页面配置说明"
                type="info"
                :closable="false"
                style="margin-bottom: 16px;"
              >
                <template #default>
                  <p>树表关联页面由左侧树和右侧列表组成：</p>
                  <ul>
                    <li>主表配置为左侧树（在"树配置"标签页配置树字段和SQL）</li>
                    <li>从表配置为右侧列表（在"从表信息"标签页配置 dataMapping 数据映射）</li>
                    <li>点击左侧树节点时，右侧列表会根据 dataMapping 配置的字段自动过滤数据</li>
                    <li>支持多字段关联，可配置多个字段映射关系</li>
                  </ul>
                </template>
              </el-alert>

              <!-- 简单页面提示 -->
              <el-alert
                v-if="menuForm.pageType === 'simple'"
                title="简单页面配置说明"
                type="info"
                :closable="false"
                style="margin-bottom: 16px;"
              >
                <template #default>
                  <p>简单页面是最基础的页面类型，包含单个数据表格：</p>
                  <ul>
                    <li>在"数据源配置"标签页配置表名和SQL查询语句</li>
                    <li>在"列配置"标签页配置显示的列和数据类型</li>
                    <li>在"按钮配置"标签页配置操作按钮（新增、编辑、删除等）</li>
                    <li>可以使用"根据SQL生成配置"功能自动生成列配置</li>
                  </ul>
                </template>
              </el-alert>

              <!-- 主从表关联页面提示 -->
              <el-alert
                v-if="menuForm.pageType === 'master_detail'"
                title="主从表关联页面配置说明"
                type="info"
                :closable="false"
                style="margin-bottom: 16px;"
              >
                <template #default>
                  <p>主从表关联页面由主表和多个从表组成，适合展示一对多的关联数据：</p>
                  <ul>
                    <li>主表配置：在"主表配置"标签页配置主表的表名、SQL和列</li>
                    <li>从表配置：在"从表信息"标签页添加从表，配置 dataMapping 数据映射关联到主表</li>
                    <li>选中主表一行数据时，从表会根据 dataMapping 配置自动加载对应的关联数据</li>
                    <li>支持多字段关联，可配置多个字段映射关系</li>
                    <li>每个从表可以独立配置列、按钮和SQL查询</li>
                  </ul>
                </template>
              </el-alert>

              <!-- 配置切换标签页 - 双层嵌套结构 -->
              <!-- 注意：只有 directory 类型不显示配置Tabs -->
              <el-tabs v-if="menuForm.pageType !== 'directory'" v-model="activeConfigTab" class="config-tabs" type="border-card" @tab-remove="removeTab">
                <!-- 主表配置 Tab (固定,不可关闭) -->
                <el-tab-pane name="master">
                  <template #label>
                    <span>
                      <el-icon><Grid /></el-icon>
                      {{ menuForm.pageName || '主表配置' }}
                    </span>
                  </template>

                  <!-- 主表的内层Tab -->
                  <el-tabs v-model="activeMasterConfigTab" class="inner-config-tabs">
                    <!-- 数据源配置 -->
                    <el-tab-pane label="数据源配置" name="database">
                      <el-form-item label="数据库表名">
                        <div style="display: flex; align-items: center; gap: 12px;">
                          <el-input
                            v-model="menuForm.tableName"
                            placeholder="如: sys_table"
                            clearable
                            style="width: 300px;"
                          >
                            <template #prepend>
                              <el-icon><Grid /></el-icon>
                            </template>
                          </el-input>
                          <div style="color: #909399; font-size: 12px; flex: 1;">
                            <el-icon><InfoFilled /></el-icon>
                            用于生成按钮的SQL语句，格式：数据库名.表名，如：sys_table
                          </div>
                        </div>
                      </el-form-item>

                      <el-form-item label="SQL语句">
                        <el-input
                          v-model="menuForm.sqlText"
                          type="textarea"
                          :rows="2"
                          placeholder="输入SQL语句，例如: SELECT * FROM sys_table WHERE 1=1"
                        />
                        <div class="sql-actions">
                          <el-button type="primary" link @click="generateColumnsFromSql">
                            <el-icon><MagicStick /></el-icon>
                            根据SQL生成配置
                          </el-button>
                        </div>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 路由配置 -->
                    <el-tab-pane label="路由配置" name="route">
                      <el-form-item label="链接类型">
                        <el-radio-group v-model="menuForm.linkType">
                          <el-radio value="internal">内部路由</el-radio>
                          <el-radio value="external">外部链接</el-radio>
                          <el-radio value="iframe">内嵌页面</el-radio>
                        </el-radio-group>
                      </el-form-item>
                      <el-form-item :label="linkTypeLabel">
                        <div style="display: flex; align-items: center; gap: 12px;">
                          <el-input
                            v-model="menuForm.url"
                            :placeholder="urlPlaceholder"
                            clearable
                            style="width: 400px;"
                          >
                            <template #prepend>
                              <el-icon v-if="menuForm.linkType === 'internal'"><Location /></el-icon>
                              <el-icon v-else-if="menuForm.linkType === 'external'"><Link /></el-icon>
                              <el-icon v-else><Monitor /></el-icon>
                            </template>
                          </el-input>
                          <div v-if="menuForm.linkType === 'iframe'" style="color: #909399; font-size: 12px; flex: 1;">
                            <el-icon><InfoFilled /></el-icon>
                            内嵌页面将以iframe形式展示，可以加载外部网站或内部页面
                          </div>
                        </div>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 树配置（仅树表关联页面显示） -->
                    <el-tab-pane v-if="menuForm.pageType === 'tree_table'" label="树配置" name="tree">
                      <el-divider content-position="left">树形数据配置（左侧数据树）</el-divider>

                      <el-form-item label="树模式">
                        <el-radio-group v-model="treeMode">
                          <el-radio value="parent">父子关系模式</el-radio>
                          <el-radio value="group">分组模式</el-radio>
                        </el-radio-group>
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          父子关系模式：使用 parent_id 字段构建真正的树形结构<br>
                          分组模式：按指定字段的值进行分组（如按 status 分为启用/禁用）
                        </div>
                      </el-form-item>

                      <!-- 父子关系模式配置 -->
                      <template v-if="treeMode === 'parent'">
                        <el-form-item label="父级字段" prop="treeConfig.parentField">
                          <el-input v-model="menuForm.treeConfig.parentField" placeholder="如: parent_id" />
                          <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                            用于标识节点的父级关系，通常为 parent_id
                          </div>
                        </el-form-item>
                      </template>

                      <!-- 分组模式配置 -->
                      <template v-if="treeMode === 'group'">
                        <el-form-item label="分组字段" prop="treeConfig.groupField">
                          <el-input v-model="menuForm.treeConfig.groupField" placeholder="如: status" />
                          <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                            按此字段的值进行分组，每个值创建一个根节点
                          </div>
                        </el-form-item>

                        <el-form-item label="分组标签映射">
                          <el-input
                            v-model="menuForm.treeConfig.groupLabels"
                            type="textarea"
                            :rows="2"
                            placeholder='如: {"0": "禁用", "1": "启用"}'
                          />
                          <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                            JSON格式，为分组值指定显示标签（可选）
                          </div>
                        </el-form-item>
                      </template>

                      <el-form-item label="显示字段" prop="treeConfig.labelField">
                        <el-input v-model="menuForm.treeConfig.labelField" placeholder="如: name, title" />
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          树节点显示的文本字段
                        </div>
                      </el-form-item>

                      <el-form-item label="值字段" prop="treeConfig.valueField">
                        <el-input v-model="menuForm.treeConfig.valueField" placeholder="如: id, code" />
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          树节点的唯一标识字段，用于与右侧列表关联
                        </div>
                      </el-form-item>

                      <el-form-item label="默认展开">
                        <el-switch v-model="menuForm.treeConfig.defaultExpandAll" />
                        <span style="margin-left: 12px; color: #909399; font-size: 12px;">
                          是否默认展开所有树节点
                        </span>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 列配置 -->
                    <el-tab-pane label="列配置" name="column">
                      <div class="column-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addColumn">
                            <el-icon><Plus /></el-icon>
                            添加列
                          </el-button>
                          <el-button type="success" size="small" @click="openTableSettingsDialog('master')">
                            <el-icon><Setting /></el-icon>
                            表格设置
                          </el-button>
                        </el-space>
                        <span class="column-count">共 {{ columnList.length }} 列</span>
                      </div>

                      <el-table :data="columnList" border max-height="450" class="column-table">
                  <el-table-column label="字段名" width="155">
                    <template #default="{ row }">
                      <el-input v-model="row.field" placeholder="字段名" size="small" />
                    </template>
                  </el-table-column>
                  <el-table-column label="列名" width="145">
                    <template #default="{ row }">
                      <el-input v-model="row.columnName" placeholder="列名" size="small" />
                    </template>
                  </el-table-column>
                  <el-table-column label="列宽" width="65">
                    <template #default="{ row }">
                      <el-input v-model="row.width"  size="small" />
                    </template>
                  </el-table-column>
                  <el-table-column label="控件类型" width="110">
                    <template #default="{ row }">
                      <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
                        <el-option label="文本框" value="ControlType_String" />
                        <el-option label="密码框" value="ControlType_Password" />
                        <el-option label="数字框" value="ControlType_Number" />
                        <el-option label="布尔值" value="ControlType_Boolean" />
                        <el-option label="日期" value="ControlType_Date" />
                        <el-option label="日期时间" value="ControlType_DateTime" />
                        <el-option label="下拉框" value="ControlType_Select" />
                        <el-option label="多选下拉" value="ControlType_MultiSelect" />
                        <el-option label="文件上传" value="ControlType_FileUpload" />
                        <el-option label="图片上传" value="ControlType_ImageUpload" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="数据源" width="130">
                    <template #default="{ row }">
                      <el-button type="primary" link size="small" @click="openDataSourceDialog(row)">
                        <el-icon><Operation /></el-icon>
                        配置
                      </el-button>
                      <el-tag v-if="hasDataSource(row)" type="success" size="small">已配置</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="列表属性" width="280">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.isPrimaryKey" size="small" @change="handlePrimaryKeyChange('master', null, row)">主键</el-checkbox>
                      <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
                      <el-checkbox v-model="row.isSearchable" size="small" @change="handleSearchableChange(row)">查询</el-checkbox>
                      <el-checkbox v-model="row.isAdvancedSearch" size="small" :disabled="!row.isSearchable">高级</el-checkbox>
                      <el-checkbox v-model="row.isFuzzySearchable" size="small" :disabled="!row.isSearchable">模糊</el-checkbox>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="100" fixed="right" align="center">
                    <template #default="{ $index }">
                      <el-button-group class="operation-buttons">
                        <el-button type="primary" link size="small" @click="moveUpColumn($index)" :disabled="$index === 0">
                          <el-icon><Top /></el-icon>
                        </el-button>
                        <el-button type="primary" link size="small" @click="moveDownColumn($index)" :disabled="$index === columnList.length - 1">
                          <el-icon><Bottom /></el-icon>
                        </el-button>
                        <el-button type="danger" link size="small" @click="removeColumn($index)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                </el-table>
                    </el-tab-pane>

                    <!-- 按钮配置 -->
                    <el-tab-pane label="按钮配置" name="button">
                      <div class="button-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButton">
                            <el-icon><Plus /></el-icon>
                            添加按钮
                          </el-button>
                          <el-button type="success" size="small" @click="generateDefaultButtons">
                            <el-icon><MagicStick /></el-icon>
                            生成默认按钮
                          </el-button>
                        </el-space>
                        <span class="button-count">共 {{ buttonList.length }} 个按钮</span>
                      </div>

                      <el-table :data="buttonList" border max-height="450" class="button-table">
                  <el-table-column label="类型" width="150">
                    <template #default="{ row }">
                      <el-select v-model="row.typeCode" placeholder="选择类型" size="small">
                        <el-option label="新增按钮" value="ButtonType_AddButton" />
                        <el-option label="编辑按钮" value="ButtonType_EditButton" />
                        <el-option label="删除按钮" value="ButtonType_DeleteButton" />
                        <el-option label="导出按钮" value="ButtonType_ExportButton" />
                        <el-option label="自定义操作按钮" value="ButtonType_OperationButton" />
                        <el-option label="自定义弹窗按钮" value="ButtonType_CustomDialog" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="按钮编码" width="200">
                    <template #default="{ row, $index }">
                      <el-input
                        v-model="row.buttonCode"
                        placeholder="btn_operation_xxx"
                        size="small"
                        :class="{ 'button-code-duplicate': checkButtonCodeDuplicate(row.buttonCode, $index) }"
                      />
                    </template>
                  </el-table-column>
                  <el-table-column label="按钮名称" width="130">
                    <template #default="{ row }">
                      <el-input v-model="row.buttonName" placeholder="按钮名称" size="small" />
                    </template>
                  </el-table-column>
                  <el-table-column label="排序号" width="100">
                    <template #default="{ row }">
                      <el-input-number v-model="row.sortNumber" :min="0" :max="9999" size="small" style="width: 100%" />
                    </template>
                  </el-table-column>
                  <el-table-column label="图标" width="120">
                    <template #default="{ row }">
                      <el-select v-model="row.icon" placeholder="选择图标" size="small" filterable>
                        <el-option
                          v-for="icon in iconList"
                          :key="icon.name"
                          :label="icon.label"
                          :value="icon.name"
                        >
                          <div style="display: flex; align-items: center; gap: 6px;">
                            <el-icon :size="14">
                              <component :is="icon.name" />
                            </el-icon>
                            <span>{{ icon.label }}</span>
                          </div>
                        </el-option>
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="位置" width="110">
                    <template #default="{ row }">
                      <el-select v-model="row.menuPositionCode" placeholder="选择位置" size="small">
                        <el-option label="按钮栏" value="MenuPosition_ButtonBar" />
                        <el-option label="行操作" value="MenuPosition_Row" />
                        <el-option label="右键操作" value="MenuPosition_ContextMenu" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="颜色" width="110">
                    <template #default="{ row }">
                      <el-select
                        v-model="row.colorType"
                        placeholder="默认"
                        size="small"
                        clearable
                      >
                        <el-option label="默认" value="" />
                        <el-option label="蓝色" value="primary" />
                        <el-option label="绿色" value="success" />
                        <el-option label="橙色" value="warning" />
                        <el-option label="红色" value="danger" />
                        <el-option label="灰色" value="info" />
                        <el-option label="紫色" value="custom-purple" />
                        <el-option label="青色" value="custom-cyan" />
                        <el-option label="粉色" value="custom-pink" />
                        <el-option label="黄色" value="custom-yellow" />
                        <el-option label="深蓝" value="custom-deepblue" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="SQL/API配置" width="135">
                    <template #default="{ row }">
                      <el-button type="primary" link size="small" @click="openButtonConfigDialog(row)">
                        <el-icon><Operation /></el-icon>
                        配置
                      </el-button>
                      <el-tag v-if="hasButtonConfig(row)" type="success" size="small" style="margin-left: 4px;">已配置</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="100" fixed="right" align="center">
                    <template #default="{ $index }">
                      <el-button-group class="operation-buttons">
                        <el-button type="primary" link size="small" @click="moveUpButton($index)" :disabled="$index === 0">
                          <el-icon><Top /></el-icon>
                        </el-button>
                        <el-button type="primary" link size="small" @click="moveDownButton($index)" :disabled="$index === buttonList.length - 1">
                          <el-icon><Bottom /></el-icon>
                        </el-button>
                        <el-button type="danger" link size="small" @click="removeButton($index)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                </el-table>
                    </el-tab-pane>
                  </el-tabs>
                </el-tab-pane>

                <!-- 添加从表按钮 (仅主从表页面和树表关联页面显示) -->
                <template v-if="menuForm.pageType === 'master_detail' || menuForm.pageType === 'tree_table'">
                  <el-tab-pane v-if="detailTables.length === 0" name="add-detail">
                    <template #label>
                      <el-button type="primary" size="small" @click="addDetailTable">
                        <el-icon><Plus /></el-icon>
                        添加从表
                      </el-button>
                    </template>
                    <div class="empty-detail-hint">
                      <el-empty description="暂无从表配置，点击上方按钮添加从表" />
                    </div>
                  </el-tab-pane>
                </template>

                <!-- 从表配置 Tab (动态) -->
                <el-tab-pane
                  v-for="(detailTable, index) in detailTables"
                  :key="index"
                  :label="detailTable.tableLabel || `从表${index + 1}`"
                  :name="`detail-${index}`"
                  closable
                >
                  <template #label>
                    <el-icon><Files /></el-icon>
                    {{ detailTable.tableLabel || `从表${index + 1}` }}
                  </template>

                  <!-- 从表的内层Tab -->
                  <el-tabs v-model="detailTable.activeTab"  class="inner-config-tabs">
                    <!-- 从表信息 -->
                    <el-tab-pane label="从表信息" name="info">
                      <el-form-item label="从表名称">
                        <el-input v-model="detailTable.tableLabel" placeholder="如: 订单明细" style="width: 300px;" />
                      </el-form-item>

                      <!-- 主从表页面 & 树表关联页面：统一使用数据映射配置 -->
                      <template v-if="menuForm.pageType === 'master_detail' || menuForm.pageType === 'tree_table'">
                        <el-divider content-position="left">
                          <span style="display: flex; align-items: center; gap: 8px;">
                            <el-icon><Link /></el-icon>
                            关联配置
                            <el-tag v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" type="success" size="small">
                              {{ detailTable.dataMapping.length }} 个映射
                            </el-tag>
                          </span>
                        </el-divider>

                        <!-- 数据映射配置区域 -->
                        <div class="data-mapping-container">
                          <!-- 工具栏 -->
                          <div class="mapping-toolbar">
                            <div class="toolbar-left">
                              <el-text type="info" size="small">
                                <el-icon><InfoFilled /></el-icon>
                                将父页面/主表字段映射到从表SQL的WHERE条件，支持多字段关联
                              </el-text>
                            </div>
                            <div class="toolbar-right">
                              <el-button
                                v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0"
                                type="danger"
                                plain
                                size="small"
                                @click="clearDetailDataMapping(index)"
                              >
                                <el-icon><Delete /></el-icon> 清空
                              </el-button>
                              <el-button type="primary" size="small" @click="addDetailDataMapping(index)">
                                <el-icon><Plus /></el-icon> 添加映射
                              </el-button>
                            </div>
                          </div>

                          <!-- 映射卡片列表 -->
                          <div v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" class="mapping-cards">
                            <transition-group name="list">
                              <div
                                v-for="(mapping, mIndex) in detailTable.dataMapping"
                                :key="mIndex"
                                class="mapping-card"
                              >
                                <div class="card-header">
                                  <div class="card-title">
                                    <el-icon class="title-icon"><Connection /></el-icon>
                                    <span>映射 {{ Number(mIndex) + 1 }}</span>
                                    <el-tag v-if="mapping.description" size="small" type="info" style="margin-left: 8px;">
                                      {{ mapping.description }}
                                    </el-tag>
                                  </div>
                                  <el-button
                                    type="danger"
                                    link
                                    size="small"
                                    @click="removeDetailDataMapping(Number(index), Number(mIndex))"
                                    class="delete-btn"
                                  >
                                    <el-icon><Delete /></el-icon>
                                  </el-button>
                                </div>
                                <div class="card-body">
                                  <div class="mapping-row">
                                    <div class="mapping-field">
                                      <label>
                                        <el-icon><ArrowRight /></el-icon>
                                        父页面字段
                                      </label>
                                      <el-input
                                        v-model="mapping.sourceField"
                                        placeholder="如: id"
                                        size="small"
                                        clearable
                                      >
                                        <template #prefix>
                                          <el-icon><Document /></el-icon>
                                        </template>
                                      </el-input>
                                    </div>
                                    <div class="mapping-arrow">
                                      <el-icon><Right /></el-icon>
                                    </div>
                                    <div class="mapping-field">
                                      <label>
                                        <el-icon><DataLine /></el-icon>
                                        目标字段（SQL参数）
                                      </label>
                                      <el-input
                                        v-model="mapping.targetField"
                                        placeholder="如: project_id"
                                        size="small"
                                        clearable
                                      >
                                        <template #prefix>
                                          <el-icon><DataBoard /></el-icon>
                                        </template>
                                      </el-input>
                                    </div>
                                  </div>
                                  <div class="mapping-desc">
                                    <el-input
                                      v-model="mapping.description"
                                      placeholder="可选说明，如：项目ID关联"
                                      size="small"
                                      maxlength="50"
                                      show-word-limit
                                    >
                                      <template #prefix>
                                        <el-icon><ChatDotRound /></el-icon>
                                      </template>
                                    </el-input>
                                  </div>
                                </div>
                              </div>
                            </transition-group>
                          </div>

                          <!-- 空状态 -->
                          <div v-else class="mapping-empty">
                            <el-empty description="暂无映射配置" :image-size="80">
                              <template #description>
                                <p style="color: #909399; font-size: 12px;">
                                  未配置数据映射！从表将无法根据父页面/主表过滤数据
                                </p>
                              </template>
                              <el-button type="primary" plain @click="addDetailDataMapping(index)">
                                <el-icon><Plus /></el-icon> 添加第一个映射
                              </el-button>
                            </el-empty>
                          </div>

                          <!-- SQL预览 -->
                          <div v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" class="sql-preview">
                            <div class="preview-header">
                              <el-icon><View /></el-icon>
                              <span>生成的 SQL 条件预览</span>
                            </div>
                            <div class="preview-content">
                              <code>
                                WHERE <template v-for="(m, idx) in detailTable.dataMapping" :key="idx">
                                  {{ m.targetField }} = #{{ '{' }}{{ m.sourceField }}{{ '}' }}<template v-if="idx < detailTable.dataMapping.length - 1"> AND </template>
                                </template>
                              </code>
                            </div>
                          </div>
                        </div>
                      </template>
                    </el-tab-pane>

                    <!-- 数据源配置 -->
                    <el-tab-pane label="数据源配置" name="sql">
                      <el-form-item label="数据库表名">
                        <div style="display: flex; align-items: center; gap: 12px;">
                          <el-input
                            v-model="detailTable.tableName"
                            placeholder="如: sys_detail"
                            clearable
                            style="width: 300px;"
                          >
                            <template #prepend>
                              <el-icon><Grid /></el-icon>
                            </template>
                          </el-input>
                          <div style="color: #909399; font-size: 12px; flex: 1;">
                            <el-icon><InfoFilled /></el-icon>
                            用于生成按钮的SQL语句
                          </div>
                        </div>
                      </el-form-item>

                      <el-form-item label="SQL语句">
                        <el-input
                          v-model="detailTable.sqlText"
                          type="textarea"
                          :rows="3"
                          placeholder="输入从表查询SQL语句"
                        />
                        <div class="sql-actions">
                          <el-button type="primary" link size="small" @click="generateDetailColumns(index)">
                            <el-icon><MagicStick /></el-icon>
                            根据SQL生成列配置
                          </el-button>
                        </div>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 列配置 -->
                    <el-tab-pane label="列配置" name="column">
                      <div class="column-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addDetailColumn(index)">
                            <el-icon><Plus /></el-icon>
                            添加列
                          </el-button>
                          <el-button type="success" size="small" @click="openTableSettingsDialog('detail', index)">
                            <el-icon><Setting /></el-icon>
                            表格设置
                          </el-button>
                        </el-space>
                        <span class="column-count">共 {{ detailTable.columnList?.length || 0 }} 列</span>
                      </div>

                      <el-table :data="detailTable.columnList || []" border max-height="400" class="column-table">
                        <el-table-column label="字段名" width="155">
                          <template #default="{ row }">
                            <el-input v-model="row.field" placeholder="字段名" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="列名" width="145">
                          <template #default="{ row }">
                            <el-input v-model="row.columnName" placeholder="列名" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="列宽" width="65">
                          <template #default="{ row }">
                            <el-input v-model="row.width" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="控件类型" width="110">
                          <template #default="{ row }">
                            <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
                              <el-option label="文本框" value="ControlType_String" />
                              <el-option label="密码框" value="ControlType_Password" />
                              <el-option label="数字框" value="ControlType_Number" />
                              <el-option label="布尔值" value="ControlType_Boolean" />
                              <el-option label="日期" value="ControlType_Date" />
                              <el-option label="日期时间" value="ControlType_DateTime" />
                              <el-option label="下拉框" value="ControlType_Select" />
                              <el-option label="多选下拉" value="ControlType_MultiSelect" />
                              <el-option label="文件上传" value="ControlType_FileUpload" />
                              <el-option label="图片上传" value="ControlType_ImageUpload" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="数据源" width="130">
                          <template #default="{ row, $index }">
                            <el-button type="primary" link size="small" @click="openDetailDataSourceDialog(index, $index)">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="row.dataSource" type="success" size="small">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="列表属性" width="280">
                          <template #default="{ row }">
                            <el-checkbox v-model="row.isPrimaryKey" size="small" @change="handleDetailPrimaryKeyChange(index, row)">主键</el-checkbox>
                            <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
                            <el-checkbox v-model="row.isSearchable" size="small" @change="handleDetailSearchableChange(index, row)">查询</el-checkbox>
                            <el-checkbox v-model="row.isAdvancedSearch" size="small" :disabled="!row.isSearchable">高级</el-checkbox>
                            <el-checkbox v-model="row.isFuzzySearchable" size="small" :disabled="!row.isSearchable">模糊</el-checkbox>
                          </template>
                        </el-table-column>
                        <el-table-column label="操作" width="100" fixed="right" align="center">
                          <template #default="{ $index }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpDetailColumn(index, $index)" :disabled="$index === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownDetailColumn(index, $index)" :disabled="$index === (detailTable.columnList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeDetailColumn(index, $index)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>

                    <!-- 按钮配置 -->
                    <el-tab-pane label="按钮配置" name="button">
                      <div class="button-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addDetailButton(index)">
                            <el-icon><Plus /></el-icon>
                            添加按钮
                          </el-button>
                          <el-button type="success" size="small" @click="generateDetailDefaultButtons(index)">
                            <el-icon><MagicStick /></el-icon>
                            生成默认按钮
                          </el-button>
                        </el-space>
                        <span class="button-count">共 {{ detailTable.buttonList?.length || 0 }} 个按钮</span>
                      </div>

                      <el-table :data="detailTable.buttonList || []" border max-height="400" class="button-table">
                        <el-table-column label="类型" width="150">
                          <template #default="{ row }">
                            <el-select v-model="row.typeCode" placeholder="选择类型" size="small">
                              <el-option label="新增按钮" value="ButtonType_AddButton" />
                              <el-option label="编辑按钮" value="ButtonType_EditButton" />
                              <el-option label="删除按钮" value="ButtonType_DeleteButton" />
                              <el-option label="导出按钮" value="ButtonType_ExportButton" />
                              <el-option label="自定义操作按钮" value="ButtonType_OperationButton" />
                              <el-option label="自定义弹窗按钮" value="ButtonType_CustomDialog" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="按钮编码" width="200">
                          <template #default="{ row, $index: btnIndex }">
                            <el-input
                              v-model="row.buttonCode"
                              placeholder="btn_detail_x_operation_xxx"
                              size="small"
                              :class="{ 'button-code-duplicate': checkDetailButtonCodeDuplicate(index, row.buttonCode, btnIndex) }"
                            />
                          </template>
                        </el-table-column>
                        <el-table-column label="按钮名称" width="130">
                          <template #default="{ row }">
                            <el-input v-model="row.buttonName" placeholder="按钮名称" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="排序号" width="100">
                          <template #default="{ row }">
                            <el-input-number v-model="row.sortNumber" :min="0" :max="9999" size="small" style="width: 100%" />
                          </template>
                        </el-table-column>
                        <el-table-column label="图标" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.icon" placeholder="选择图标" size="small" filterable>
                              <el-option
                                v-for="icon in iconList"
                                :key="icon.name"
                                :label="icon.label"
                                :value="icon.name"
                              >
                                <div style="display: flex; align-items: center; gap: 6px;">
                                  <el-icon :size="14">
                                    <component :is="icon.name" />
                                  </el-icon>
                                  <span>{{ icon.label }}</span>
                                </div>
                              </el-option>
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="位置" width="110">
                          <template #default="{ row }">
                            <el-select v-model="row.menuPositionCode" placeholder="选择位置" size="small">
                              <el-option label="按钮栏" value="MenuPosition_ButtonBar" />
                              <el-option label="行操作" value="MenuPosition_Row" />
                              <el-option label="右键操作" value="MenuPosition_ContextMenu" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="颜色" width="110">
                          <template #default="{ row }">
                            <el-select
                              v-model="row.colorType"
                              placeholder="默认"
                              size="small"
                              clearable
                            >
                              <el-option label="默认" value="" />
                              <el-option label="蓝色" value="primary" />
                              <el-option label="绿色" value="success" />
                              <el-option label="橙色" value="warning" />
                              <el-option label="红色" value="danger" />
                              <el-option label="灰色" value="info" />
                              <el-option label="紫色" value="custom-purple" />
                              <el-option label="青色" value="custom-cyan" />
                              <el-option label="粉色" value="custom-pink" />
                              <el-option label="黄色" value="custom-yellow" />
                              <el-option label="深蓝" value="custom-deepblue" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="SQL/API配置" width="135">
                          <template #default="{ row }">
                            <el-button type="primary" link size="small" @click="openDetailButtonConfigDialog(index, detailTable.buttonList?.indexOf(row))">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="hasButtonConfig(row)" type="success" size="small" style="margin-left: 4px;">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="操作" width="100" fixed="right" align="center">
                          <template #default="{ $index: btnIndex }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpDetailButton(index, btnIndex)" :disabled="btnIndex === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownDetailButton(index, btnIndex)" :disabled="btnIndex === (detailTable.buttonList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeDetailButton(index, btnIndex)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>
                  </el-tabs>
                </el-tab-pane>

                <!-- 添加从表按钮 (Tab后) -->
                <template v-if="(menuForm.pageType === 'master_detail' || menuForm.pageType === 'tree_table') && detailTables.length > 0">
                  <el-tab-pane name="add-detail-tab">
                    <template #label>
                      <el-button type="primary" size="small" @click="addDetailTable">
                        <el-icon><Plus /></el-icon>
                        添加从表
                      </el-button>
                    </template>
                  </el-tab-pane>
                </template>
              </el-tabs>
            </el-form>
            </div>
            <!-- 结束实际配置表单 -->
          </div>
          <el-empty v-else description="请选择或添加菜单" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 验证规则配置对话框 -->
    <el-dialog
      v-model="validationDialogVisible"
      title="验证规则配置"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="validationForm" label-width="140px" class="validation-form">
        <el-form-item label="字段名称">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">基础验证规则</el-divider>

        <el-form-item label="必填">
          <el-switch v-model="validationForm.required" />
          <el-input
            v-if="validationForm.required"
            v-model="validationForm.requiredMessage"
            placeholder="必填提示消息，如：此项为必填项"
            style="width: 300px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="字符串：最大长度">
          <el-input-number
            v-model="validationForm.maxLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxLength !== undefined && validationForm.maxLength !== null"
            v-model="validationForm.maxLengthMessage"
            placeholder="提示消息，如：长度不能超过{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="字符串：最小长度">
          <el-input-number
            v-model="validationForm.minLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minLength !== undefined && validationForm.minLength !== null"
            v-model="validationForm.minLengthMessage"
            placeholder="提示消息，如：长度不能少于{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="限制固定长度">
          <el-input-number
            v-model="validationForm.exactLength"
            :min="0"
            :max="10000"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.exactLength !== undefined && validationForm.exactLength !== null"
            v-model="validationForm.exactLengthMessage"
            placeholder="提示消息，如：长度必须为{0}个字符"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">数值验证规则</el-divider>

        <el-form-item label="数值：最大值">
          <el-input-number
            v-model="validationForm.maxValue"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.maxValue !== undefined && validationForm.maxValue !== null"
            v-model="validationForm.maxValueMessage"
            placeholder="提示消息，如：值不能大于{0}"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-form-item label="数值：最小值">
          <el-input-number
            v-model="validationForm.minValue"
            placeholder="不限制"
            style="width: 150px;"
          />
          <el-input
            v-if="validationForm.minValue !== undefined && validationForm.minValue !== null"
            v-model="validationForm.minValueMessage"
            placeholder="提示消息，如：值不能小于{0}"
            style="width: 350px; margin-left: 12px;"
          />
        </el-form-item>

        <el-divider content-position="left">正则表达式验证</el-divider>

        <el-form-item label="正则表达式">
          <el-input
            v-model="validationForm.pattern"
            placeholder="例如：^[1-9]\\d*$ 或 ^\\w+([-+.]\\w+)*@\\w+([-.]\\w+)*\\.\\w+([-.]\\w+)*$"
            style="width: 500px;"
          />
        </el-form-item>

        <el-form-item label="正则提示消息">
          <el-input
            v-model="validationForm.patternMessage"
            placeholder="正则验证失败时的提示消息"
            style="width: 500px;"
          />
        </el-form-item>

        <el-divider content-position="left">常用正则表达式</el-divider>

        <el-form-item label="快速选择">
          <el-space wrap>
            <el-button size="small" @click="applyPattern('email', '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$', '请输入有效的邮箱地址')">
              邮箱
            </el-button>
            <el-button size="small" @click="applyPattern('phone', '^1[3-9]\\d{9}$', '请输入有效的手机号码')">
              手机号
            </el-button>
            <el-button size="small" @click="applyPattern('idCard', '^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$', '请输入有效的身份证号')">
              身份证
            </el-button>
            <el-button size="small" @click="applyPattern('number', '^-?\\d+(\\.\\d+)?$', '请输入有效的数字')">
              数字
            </el-button>
            <el-button size="small" @click="applyPattern('positiveInteger', '^[1-9]\\d*$', '请输入正整数')">
              正整数
            </el-button>
            <el-button size="small" @click="applyPattern('url', '^(https?|ftp)://[^\\s/$.?#].[^\\s]*$', '请输入有效的URL地址')">
              URL
            </el-button>
            <el-button size="small" @click="applyPattern('ip', '^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$', '请输入有效的IP地址')">
              IP地址
            </el-button>
            <el-button size="small" @click="applyPattern('chinese', '^[\\u4e00-\\u9fa5]+$', '请输入中文字符')">
              中文
            </el-button>
            <el-button size="small" @click="applyPattern('username', '^[a-zA-Z][a-zA-Z0-9_]{4,19}$', '用户名必须以字母开头，5-20位字母数字下划线')">
              用户名
            </el-button>
            <el-button size="small" @click="applyPattern('password', '^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$', '密码必须包含大小写字母、数字和特殊字符，至少8位')">
              强密码
            </el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="validationDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearValidationRules">清空规则</el-button>
          <el-button type="primary" @click="saveValidationRules">保存</el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 数据源配置对话框 -->
    <el-dialog
      v-model="dataSourceDialogVisible"
      title="数据源配置"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="dataSourceForm" label-width="140px" class="data-source-form">
        <el-form-item label="字段名称">
          <el-input v-model="currentColumnField" disabled />
        </el-form-item>

        <el-divider content-position="left">数据源类型</el-divider>

        <el-form-item label="数据源类型">
          <el-radio-group v-model="dataSourceForm.type" @change="onDataSourceTypeChange">
            <el-radio value="dict">数据字典</el-radio>
            <el-radio value="sql">SQL查询</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 数据字典配置 -->
        <template v-if="dataSourceForm.type === 'dict'">
          <el-form-item label="选择字典">
            <el-select
              v-model="dataSourceForm.dictTypeId"
              placeholder="请选择数据字典"
              filterable
              style="width: 100%"
              @change="onDictTypeChange"
            >
              <el-option
                v-for="dict in dictTypes"
                :key="dict.id"
                :label="`${dict.dictName} (${dict.dictCode})`"
                :value="dict.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="字典项预览" v-if="dictItems.length > 0">
            <el-table :data="dictItems" border stripe style="width: 100%" max-height="300px">
              <el-table-column prop="itemCode" label="编码" width="120" />
              <el-table-column prop="itemName" label="名称" width="120" />
              <el-table-column prop="itemValue" label="值" width="120" />
            </el-table>
          </el-form-item>
        </template>

        <!-- SQL查询配置 -->
        <template v-if="dataSourceForm.type === 'sql'">
          <el-form-item label="SQL语句">
            <el-input
              v-model="dataSourceForm.sql"
              type="textarea"
              :rows="5"
              placeholder="请输入SQL查询语句，如: SELECT id AS value, name AS label FROM sys_table WHERE 1=1"
            />
            <div class="form-tip">
              <p>说明: SQL查询需要返回两列:</p>
              <ul>
                <li>第一列作为 value (值)</li>
                <li>第二列作为 label (显示文本)</li>
                <li>示例: SELECT id AS value, name AS label FROM sys_table</li>
              </ul>
            </div>
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="dataSourceDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearDataSource">清空</el-button>
          <el-button type="primary" @click="saveDataSource">保存</el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 按钮SQL/API配置对话框 -->
    <el-dialog
      v-model="buttonConfigDialogVisible"
      title="按钮配置"
      width="800px"
      :fullscreen="buttonConfigFullscreen"
      @close="handleButtonConfigClose"
    >
      <template #header="{ titleId, titleClass }">
        <div class="dialog-header">
          <span :id="titleId" :class="titleClass">按钮配置</span>
          <el-button
            circle
            size="small"
            @click="toggleButtonConfigFullscreen"
            style="margin-left: auto;"
          >
            <el-icon v-if="buttonConfigFullscreen"><Crop /></el-icon>
            <el-icon v-else><FullScreen /></el-icon>
          </el-button>
        </div>
      </template>
      <!-- 自定义弹窗按钮的提示 -->
      <el-alert
        v-if="currentButtonConfig?.typeCode === 'ButtonType_CustomDialog'"
        title="自定义弹窗按钮配置"
        type="info"
        :closable="false"
        style="margin-bottom: 16px;"
      >
        配置弹窗页面的显示内容和交互方式，支持组件、页面路径和弹窗配置页面三种模式
      </el-alert>
      <!-- 其他按钮类型的提示 -->
      <el-alert
        v-else
        title="按钮执行方式配置"
        type="info"
        :closable="false"
        style="margin-bottom: 16px;"
      >
        配置按钮的执行方式：SQL语句直接执行数据库操作，API调用后端接口处理复杂业务逻辑
      </el-alert>

      <el-form label-width="120px">
        <el-form-item label="按钮类型">
          <el-tag :type="getButtonTypeTag(currentButtonConfig?.typeCode)">
            {{ getButtonTypeName(currentButtonConfig?.typeCode) }}
          </el-tag>
        </el-form-item>

        <!-- 配置方式：自定义弹窗按钮默认使用页面配置，不显示此选项；其他按钮类型显示SQL和API选项 -->
        <el-form-item v-if="currentButtonConfig?.typeCode !== 'ButtonType_CustomDialog'" label="配置方式">
          <el-radio-group v-model="buttonConfigType">
            <el-radio value="sql">SQL语句</el-radio>
            <el-radio v-if="currentButtonConfig?.typeCode !== 'ButtonType_DeleteButton'" value="api">API接口</el-radio>
            <el-radio v-if="currentButtonConfig?.typeCode !== 'ButtonType_DeleteButton'" value="procedure">存储过程</el-radio>
          </el-radio-group>
          <div v-if="currentButtonConfig?.typeCode === 'ButtonType_DeleteButton'" class="form-tip">
            删除按钮仅支持SQL配置，复杂删除逻辑请使用自定义操作按钮
          </div>
        </el-form-item>

        <!-- 自定义操作按钮的按钮行为配置 -->
        <template v-if="currentButtonConfig?.typeCode === 'ButtonType_OperationButton'">
          <el-divider content-position="left">按钮行为配置</el-divider>

          <!-- 是否显示表单 -->
          <el-form-item label="显示表单">
            <el-switch
              v-model="currentButtonConfig.showForm"
              active-text="是"
              inactive-text="否"
            />
            <div class="form-tip">
              开启后点击按钮会显示表单，关闭则直接执行操作
            </div>
          </el-form-item>

          <!-- 选择要求配置 -->
          <el-form-item label="选择要求">
            <el-radio-group v-model="currentButtonConfig.selectionMode">
              <el-radio value="none">无需选择</el-radio>
              <el-radio value="single">单选</el-radio>
              <el-radio value="multiple">多选</el-radio>
            </el-radio-group>
            <div class="form-tip">
              无需选择：不依赖表格数据；单选：只能选择一条数据；多选：可以选择多条数据
            </div>
          </el-form-item>

          <!-- 表单对话框配置（仅当 showForm 为 true 时显示） -->
          <template v-if="currentButtonConfig.showForm">
            <el-form-item label="表单标题">
              <el-input v-model="currentButtonConfig.formDialogTitle" placeholder="留空使用默认标题" />
            </el-form-item>

            <el-form-item label="提交按钮文本">
              <el-input v-model="currentButtonConfig.formSubmitText" placeholder="留空使用默认文本" />
            </el-form-item>
          </template>

          <el-divider />
        </template>


        <!-- SQL配置 -->
        <template v-if="buttonConfigType === 'sql'">
          <el-form-item label="SQL语句">
            <el-input
              v-model="editableButtonSql"
              type="textarea"
              :rows="15"
              placeholder="请输入SQL语句,支持多条SQL用分号(; )分隔。最多10条。

示例:
DELETE FROM child_table WHERE parent_id = #{id};
DELETE FROM main_table WHERE id = #{id};"
              style="font-family: 'Courier New', monospace;"
            />

            <!-- SQL操作按钮 -->
            <div class="sql-actions">
              <el-button type="primary" link @click="formatSqlText">
                <el-icon><Document /></el-icon>
                格式化SQL
              </el-button>
              <el-button type="primary" link @click="validateSqlText">
                <el-icon><CircleCheck /></el-icon>
                验证SQL
              </el-button>
              <el-button type="warning" link @click="regenerateSqlFromFields">
                <el-icon><RefreshRight /></el-icon>
                从字段生成SQL
              </el-button>
              <el-button type="info" link @click="showSqlHelp">
                <el-icon><QuestionFilled /></el-icon>
                使用帮助
              </el-button>
            </div>

            <!-- SQL验证结果显示 -->
            <el-alert
              v-if="sqlValidationResult"
              :type="sqlValidationResult.type"
              :title="sqlValidationResult.message"
              :description="sqlValidationResult.details"
              show-icon
              :closable="true"
              @close="sqlValidationResult = null"
              style="margin-top: 10px;"
            />
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="currentButtonConfig.formFields"
              :column-list="getButtonColumnList()"
              :button-type-code="currentButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>

        <!-- API配置 -->
        <template v-else-if="buttonConfigType === 'api'">
          <el-form-item label="API地址">
            <el-input
              v-model="editableButtonApiUrl"
              placeholder="例如: /api/wms/custom/process-order"
              clearable
            >
              <template #prepend>
                <el-icon><Link /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="请求方式">
            <el-select v-model="editableButtonApiMethod" placeholder="选择请求方式" style="width: 200px;">
              <el-option label="GET" value="GET" />
              <el-option label="POST" value="POST" />
              <el-option label="PUT" value="PUT" />
              <el-option label="DELETE" value="DELETE" />
            </el-select>
          </el-form-item>
          <el-form-item label="请求参数">
            <el-input
              v-model="editableButtonApiParams"
              type="textarea"
              :rows="4"
              placeholder="可选的JSON格式请求参数，例如: {&quot;param1&quot;: &quot;value1&quot;}"
              style="font-family: 'Courier New', monospace;"
            />
          </el-form-item>
          <el-form-item label="生成参数">
            <el-button
              type="primary"
              size="small"
              @click="generateAndSetApiParams"
            >
              <el-icon><MagicStick /></el-icon>
              根据字段配置生成参数
            </el-button>
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="currentButtonConfig.formFields"
              :column-list="getButtonColumnList()"
              :button-type-code="currentButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>

        <!-- 存储过程配置 -->
        <template v-else-if="buttonConfigType === 'procedure'">
          <el-form-item label="存储过程名称" required>
            <el-input
              v-model="currentButtonConfig.procedureName"
              placeholder="例如: sp_procedureName"
              clearable
            >
              <template #prepend>
                <el-icon><DataLine /></el-icon>
              </template>
            </el-input>
            <div class="form-tip">支持MySQL存储过程，使用CALL语法调用</div>
          </el-form-item>

          <el-form-item label="配置模式">
            <el-radio-group v-model="procedureConfigMode">
              <el-radio value="simple">简单模式</el-radio>
              <el-radio value="advanced">高级模式</el-radio>
            </el-radio-group>
          </el-form-item>

          <!-- 简单模式：只需填写参数占位符 -->
          <template v-if="procedureConfigMode === 'simple'">
            <el-form-item label="生成参数">
              <el-button type="primary" size="small" @click="generateAndSetProcedureParams">
                <el-icon><MagicStick /></el-icon>
                根据字段配置生成参数
              </el-button>
            </el-form-item>
            <el-form-item label="参数占位符">
              <el-input
                v-model="simpleProcedureParams"
                type="textarea"
                :rows="2"
                placeholder="例如: #{id}, #{name}, #{status}"
                style="font-family: 'Courier New', monospace;"
              />
              <div class="form-tip">使用 #{字段名} 格式，系统自动处理为IN参数</div>
            </el-form-item>
          </template>

          <!-- 高级模式：完整参数配置 -->
          <template v-else>
            <el-form-item label="参数配置">
              <el-collapse>
                <el-collapse-item title="参数配置（点击展开/收起）">
                  <ProcedureParamEditor v-model="currentButtonConfig.procedureParams" />
                </el-collapse-item>
              </el-collapse>
            </el-form-item>
          </template>

          <el-form-item label="返回类型">
            <el-select
              v-model="currentButtonConfig.procedureReturnType"
              placeholder="请选择返回类型"
              style="width: 100%;"
            >
              <el-option label="结果集（ResultSet）" value="resultSet">
                <div>返回SELECT查询结果集</div>
              </el-option>
              <el-option label="OUT参数" value="outParams">
                <div>返回OUT/INOUT参数的值</div>
              </el-option>
              <el-option label="两者都返回" value="both">
                <div>同时返回结果集和OUT参数</div>
              </el-option>
            </el-select>
          </el-form-item>

          <!-- 存储过程调用预览 -->
          <el-form-item label="调用预览">
            <el-input
              :model-value="generateProcedureCallPreview()"
              type="textarea"
              :rows="3"
              readonly
              style="font-family: 'Courier New', monospace;"
            />
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="currentButtonConfig.formFields"
              :column-list="getButtonColumnList()"
              :button-type-code="currentButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>

        <!-- 页面配置 -->
        <template v-else-if="buttonConfigType === 'page'">
          <el-form-item label="页面类型">
            <el-radio-group v-model="currentButtonConfig.pageType">
              <el-radio value="component">
                <el-icon><Grid /></el-icon>
                组件方式（推荐）
              </el-radio>
              <el-radio value="url">
                <el-icon><Link /></el-icon>
                外部链接
              </el-radio>
              <el-radio value="configPage">
                <el-icon><Setting /></el-icon>
                弹窗配置页面
              </el-radio>
            </el-radio-group>
          </el-form-item>

          <!-- 弹窗配置页面 -->
          <template v-if="currentButtonConfig?.pageType === 'configPage' && currentButtonConfig.pageConfig">
            <!-- 弹窗页面类型选择 -->
            <el-form-item label="弹窗布局" style="margin-top: 16px;">
              <el-radio-group v-model="currentButtonConfig.pageConfig.pageType">
                <el-radio value="simple">简单页面</el-radio>
                <el-radio value="master_detail">主从表页面</el-radio>
                <el-radio value="tree_table">树表关联页面</el-radio>
              </el-radio-group>
            </el-form-item>

            <!-- 简单页面提示 -->
            <el-alert
              v-if="currentButtonConfig.pageConfig.pageType === 'simple'"
              title="简单页面配置说明"
              type="info"
              :closable="false"
              style="margin-bottom: 16px;"
            >
              <template #default>
                <p>简单页面是最基础的页面类型，包含单个数据表格：</p>
                <ul>
                  <li>在"数据源配置"标签页配置表名和SQL查询语句</li>
                  <li>在"列配置"标签页配置显示的列和数据类型</li>
                  <li>在"按钮配置"标签页配置操作按钮（新增、编辑、删除等）</li>
                  <li>可以使用"根据SQL生成配置"功能自动生成列配置</li>
                </ul>
              </template>
            </el-alert>

            <!-- 主从表关联页面提示 -->
            <el-alert
              v-if="currentButtonConfig.pageConfig.pageType === 'master_detail'"
              title="主从表关联页面配置说明"
              type="info"
              :closable="false"
              style="margin-bottom: 16px;"
            >
              <template #default>
                <p>主从表关联页面由主表和多个从表组成，适合展示一对多的关联数据：</p>
                <ul>
                  <li>主表配置：在"主表配置"标签页配置主表的表名、SQL和列</li>
                  <li>从表配置：在"从表信息"标签页添加从表，配置 dataMapping 数据映射关联到主表</li>
                  <li>选中主表一行数据时，从表会根据 dataMapping 配置自动加载对应的关联数据</li>
                  <li>支持多字段关联，可配置多个字段映射关系</li>
                  <li>每个从表可以独立配置列、按钮和SQL查询</li>
                </ul>
              </template>
            </el-alert>

            <!-- 树表关联页面提示 -->
            <el-alert
              v-if="currentButtonConfig.pageConfig.pageType === 'tree_table'"
              title="树表关联页面配置说明"
              type="info"
              :closable="false"
              style="margin-bottom: 16px;"
            >
              <template #default>
                <p>树表关联页面由左侧树和右侧列表组成：</p>
                <ul>
                  <li>主表配置为左侧树（在"树配置"标签页配置树字段和SQL）</li>
                  <li>从表配置为右侧列表（在"从表信息"标签页配置 dataMapping 数据映射）</li>
                  <li>点击左侧树节点时，右侧列表会根据 dataMapping 配置的字段自动过滤数据</li>
                  <li>支持多字段关联，可配置多个字段映射关系</li>
                </ul>
              </template>
            </el-alert>

            <!-- 简单页面配置 - 使用嵌套Tab结构与其他页面类型保持一致 -->
            <template v-if="currentButtonConfig.pageConfig.pageType === 'simple'">
              <!-- 主表配置 Tab (只有一个Tab) -->
              <el-tabs v-model="buttonPageMasterTab" type="border-card" class="config-tabs" style="margin-top: 16px;">
                <el-tab-pane name="master">
                  <template #label>
                    <span>
                      <el-icon><Grid /></el-icon>
                      主表配置
                    </span>
                  </template>

                  <!-- 主表内层Tab -->
                  <el-tabs v-model="buttonPageConfigTab" class="inner-config-tabs">
                    <!-- 基本配置 -->
                    <el-tab-pane label="基本配置" name="basic">
                      <el-form-item label="页面标题">
                        <el-input v-model="currentButtonConfig.pageConfig.pageTitle" placeholder="请输入页面标题" />
                      </el-form-item>
                      <el-form-item label="对话框类型">
                        <el-radio-group v-model="currentButtonConfig.pageConfig.dialogType">
                          <el-radio value="dialog">对话框</el-radio>
                          <el-radio value="drawer">抽屉</el-radio>
                        </el-radio-group>
                      </el-form-item>
                      <el-form-item
                        v-if="currentButtonConfig.pageConfig.dialogType === 'dialog'"
                        label="默认全屏"
                      >
                        <el-switch v-model="currentButtonConfig.pageConfig.fullscreen" />
                        <span style="margin-left: 12px; color: #909399; font-size: 12px;">
                          <el-icon><InfoFilled /></el-icon>
                          开启后对话框默认以全屏模式打开
                        </span>
                      </el-form-item>
                      <el-form-item label="宽度">
                        <el-input v-model="currentButtonConfig.pageConfig.pageWidth" placeholder="如: 50%, 800px" />
                      </el-form-item>
                      <el-form-item label="高度">
                        <el-input v-model="currentButtonConfig.pageConfig.pageHeight" placeholder="如: 60vh, 600px" />
                      </el-form-item>
                      <el-form-item
                        v-if="currentButtonConfig.pageConfig.dialogType === 'drawer'"
                        label="抽屉方向"
                      >
                        <el-select v-model="currentButtonConfig.pageConfig.drawerDirection" placeholder="请选择">
                          <el-option label="从右侧打开" value="rtl" />
                          <el-option label="从左侧打开" value="ltr" />
                          <el-option label="从上方打开" value="ttb" />
                          <el-option label="从下方打开" value="btt" />
                        </el-select>
                      </el-form-item>
                    </el-tab-pane>

              <!-- 数据源配置 -->
              <el-tab-pane label="数据源配置" name="datasource">
                <el-form-item label="数据库表名">
                  <div style="display: flex; align-items: center; gap: 12px;">
                    <el-input
                      v-model="currentButtonConfig.pageConfig.tableName"
                      placeholder="如: technologyroute"
                      clearable
                      style="width: 300px;"
                    >
                      <template #prepend>
                        <el-icon><Grid /></el-icon>
                      </template>
                    </el-input>
                    <div style="color: #909399; font-size: 12px; flex: 1;">
                      <el-icon><InfoFilled /></el-icon>
                      用于生成按钮的SQL语句（INSERT、UPDATE、DELETE等）
                    </div>
                  </div>
                </el-form-item>
                <el-form-item label="SQL语句">
                  <el-input
                    v-model="currentButtonConfig.pageConfig.sqlText"
                    type="textarea"
                    :rows="2"
                    placeholder="输入SQL查询语句，例如: SELECT * FROM sys_table WHERE 1=1"
                  />
                  <div class="sql-actions">
                    <el-button type="primary" link @click="generateColumnsFromButtonPageSql">
                      <el-icon><MagicStick /></el-icon>
                      根据SQL生成列配置
                    </el-button>
                  </div>
                </el-form-item>

                <!-- 数据映射配置 -->
                <div class="data-mapping-container">
                  <div class="mapping-toolbar">
                    <div class="toolbar-left">
                      <el-text type="info" size="small">
                        <el-icon><InfoFilled /></el-icon>
                        将父页面字段映射到WHERE条件参数
                      </el-text>
                    </div>
                    <div class="toolbar-right">
                      <el-button
                        v-if="dataMappingList.length > 0"
                        type="danger"
                        plain
                        size="small"
                        @click="dataMappingList = []"
                      >
                        <el-icon><Delete /></el-icon> 清空
                      </el-button>
                      <el-button type="primary" size="small" @click="addDataMapping">
                        <el-icon><Plus /></el-icon> 添加映射
                      </el-button>
                    </div>
                  </div>

                  <!-- 映射卡片列表 -->
                  <div v-if="dataMappingList.length > 0" class="mapping-cards">
                    <transition-group name="list">
                      <div
                        v-for="(mapping, mIndex) in dataMappingList"
                        :key="mIndex"
                        class="mapping-card"
                      >
                        <div class="card-header">
                          <div class="card-title">
                            <el-icon class="title-icon"><Connection /></el-icon>
                            <span>映射 {{ Number(mIndex) + 1 }}</span>
                            <el-tag v-if="mapping.description" size="small" type="info" style="margin-left: 8px;">
                              {{ mapping.description }}
                            </el-tag>
                          </div>
                          <el-button
                            type="danger"
                            link
                            size="small"
                            @click="removeDataMapping(Number(mIndex))"
                            class="delete-btn"
                          >
                            <el-icon><Delete /></el-icon>
                          </el-button>
                        </div>
                        <div class="card-body">
                          <div class="mapping-row">
                            <div class="mapping-field">
                              <label>
                                <el-icon><ArrowRight /></el-icon>
                                父页面字段
                              </label>
                              <el-input
                                v-model="mapping.sourceField"
                                placeholder="如: technologyprojectid"
                                size="small"
                                clearable
                              >
                                <template #prefix>
                                  <el-icon><Document /></el-icon>
                                </template>
                              </el-input>
                            </div>
                            <div class="mapping-arrow">
                              <el-icon><Right /></el-icon>
                            </div>
                            <div class="mapping-field">
                              <label>
                                <el-icon><DataLine /></el-icon>
                                目标字段（SQL参数）
                              </label>
                              <el-input
                                v-model="mapping.targetField"
                                placeholder="如: technologyprojectid"
                                size="small"
                                clearable
                              >
                                <template #prefix>
                                  <el-icon><DataBoard /></el-icon>
                                </template>
                              </el-input>
                            </div>
                          </div>
                          <div class="mapping-desc">
                            <el-input
                              v-model="mapping.description"
                              placeholder="可选说明"
                              size="small"
                              maxlength="50"
                              show-word-limit
                            >
                              <template #prefix>
                                <el-icon><ChatDotRound /></el-icon>
                              </template>
                            </el-input>
                          </div>
                        </div>
                      </div>
                    </transition-group>
                  </div>

                  <!-- 空状态 -->
                  <div v-else class="mapping-empty">
                    <el-empty description="暂无映射配置" :image-size="60">
                      <el-button type="primary" plain @click="addDataMapping">
                        <el-icon><Plus /></el-icon> 添加第一个映射
                      </el-button>
                    </el-empty>
                  </div>

                  <!-- SQL预览 -->
                  <div v-if="dataMappingList.length > 0" class="sql-preview">
                    <div class="preview-header">
                      <el-icon><View /></el-icon>
                      <span>生成的 SQL 条件预览</span>
                    </div>
                    <div class="preview-content">
                      <code>
                        WHERE <template v-for="(m, idx) in dataMappingList" :key="idx">
                          {{ m.targetField }} = #{{ '{' }}{{ m.sourceField }}{{ '}' }}<template v-if="idx < dataMappingList.length - 1"> AND </template>
                        </template>
                      </code>
                    </div>
                  </div>
                </div>
              </el-tab-pane>

              <!-- 列配置 -->
              <el-tab-pane label="列配置" name="columns">
                <div class="column-actions">
                  <el-space wrap>
                    <el-button type="primary" size="small" @click="addButtonPageColumn">
                      <el-icon><Plus /></el-icon>
                      添加列
                    </el-button>
                    <el-button type="success" size="small" @click="openButtonPageTableSettings">
                      <el-icon><Setting /></el-icon>
                      表格设置
                    </el-button>
                  </el-space>
                  <span class="column-count">共 {{ currentButtonConfig.pageConfig.columnList?.length || 0 }} 列</span>
                </div>
                <el-table :data="currentButtonConfig.pageConfig.columnList || []" border max-height="400" class="column-table">
                  <!-- 字段名 -->
                  <el-table-column label="字段名" width="220">
                    <template #default="{ row }">
                      <el-input v-model="row.field" placeholder="字段名" size="small" />
                    </template>
                  </el-table-column>
                  <!-- 列名 -->
                  <el-table-column label="列名" width="200">
                    <template #default="{ row }">
                      <el-input v-model="row.columnName" placeholder="列名" size="small" />
                    </template>
                  </el-table-column>
                  <!-- 列宽 -->
                  <el-table-column label="列宽" width="80">
                    <template #default="{ row }">
                      <el-input v-model="row.width" size="small" />
                    </template>
                  </el-table-column>
                  <!-- 控件类型 -->
                  <el-table-column label="控件类型" width="120">
                    <template #default="{ row }">
                      <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
                        <el-option label="文本框" value="ControlType_String" />
                        <el-option label="密码框" value="ControlType_Password" />
                        <el-option label="数字框" value="ControlType_Number" />
                        <el-option label="布尔值" value="ControlType_Boolean" />
                        <el-option label="日期" value="ControlType_Date" />
                        <el-option label="日期时间" value="ControlType_DateTime" />
                        <el-option label="下拉框" value="ControlType_Select" />
                        <el-option label="多选下拉" value="ControlType_MultiSelect" />
                        <el-option label="文件上传" value="ControlType_FileUpload" />
                        <el-option label="图片上传" value="ControlType_ImageUpload" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- 数据源 -->
                  <el-table-column label="数据源" width="140">
                    <template #default="{ row, $index }">
                      <el-button type="primary" link size="small" @click="openButtonPageDataSourceDialog($index)">
                        <el-icon><Operation /></el-icon>
                        配置
                      </el-button>
                      <el-tag v-if="row.dataSource" type="success" size="small">已配置</el-tag>
                    </template>
                  </el-table-column>
                  <!-- 列表属性 -->
                  <el-table-column label="列表属性" width="420">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.isPrimaryKey" size="small" @change="handlePrimaryKeyChange('buttonPage', null, row)">主键</el-checkbox>
                      <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
                      <el-checkbox v-model="row.isSearchable" size="small">查询</el-checkbox>
                      <el-checkbox v-model="row.isAdvancedSearch" size="small" :disabled="!row.isSearchable">高级</el-checkbox>
                      <el-checkbox v-model="row.isFuzzySearchable" size="small" :disabled="!row.isSearchable">模糊</el-checkbox>
                    </template>
                  </el-table-column>
                  <!-- 操作 -->
                  <el-table-column label="操作" width="140" fixed="right" align="center">
                    <template #default="{ $index }">
                      <el-button-group class="operation-buttons">
                        <el-button type="primary" link size="small" @click="moveUpButtonPageColumn($index)" :disabled="$index === 0">
                          <el-icon><Top /></el-icon>
                        </el-button>
                        <el-button type="primary" link size="small" @click="moveDownButtonPageColumn($index)" :disabled="$index === (currentButtonConfig.pageConfig.columnList?.length || 0) - 1">
                          <el-icon><Bottom /></el-icon>
                        </el-button>
                        <el-button type="danger" link size="small" @click="removeButtonPageColumn($index)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>

              <!-- 按钮配置 -->
              <el-tab-pane label="按钮配置" name="buttons">
                <div class="button-actions">
                  <el-space wrap>
                    <el-button type="primary" size="small" @click="addButtonPageButton">
                      <el-icon><Plus /></el-icon>
                      添加按钮
                    </el-button>
                    <el-button type="success" size="small" @click="generateButtonPageDefaultButtons">
                      <el-icon><MagicStick /></el-icon>
                      生成默认按钮
                    </el-button>
                  </el-space>
                  <span class="button-count">共 {{ currentButtonConfig.pageConfig.buttonList?.length || 0 }} 个按钮</span>
                </div>
                <el-table :data="currentButtonConfig.pageConfig.buttonList || []" border max-height="400" class="button-table">
                  <!-- 类型 -->
                  <el-table-column label="类型" width="150">
                    <template #default="{ row }">
                      <el-select v-model="row.typeCode" placeholder="选择类型" size="small">
                        <el-option label="新增按钮" value="ButtonType_AddButton" />
                        <el-option label="编辑按钮" value="ButtonType_EditButton" />
                        <el-option label="删除按钮" value="ButtonType_DeleteButton" />
                        <el-option label="导出按钮" value="ButtonType_ExportButton" />
                        <el-option label="自定义操作按钮" value="ButtonType_OperationButton" />
                        <!-- 弹窗页面配置中不允许再配置自定义弹窗按钮，防止无限嵌套 -->
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- 按钮编码 -->
                  <el-table-column label="按钮编码" width="220">
                    <template #default="{ row }">
                      <el-input
                        v-model="row.buttonCode"
                        placeholder="btn_page_operation_xxx"
                        size="small"
                      />
                    </template>
                  </el-table-column>
                  <!-- 按钮名称 -->
                  <el-table-column label="按钮名称" width="180">
                    <template #default="{ row }">
                      <el-input v-model="row.buttonName" placeholder="按钮名称" size="small" />
                    </template>
                  </el-table-column>
                  <!-- 排序号 -->
                  <el-table-column label="排序号" width="120">
                    <template #default="{ row }">
                      <el-input-number v-model="row.sortNumber" :min="0" :max="9999" size="small" style="width: 100%" />
                    </template>
                  </el-table-column>
                  <!-- 图标 -->
                  <el-table-column label="图标" width="120">
                    <template #default="{ row }">
                      <el-select v-model="row.icon" placeholder="选择图标" size="small" filterable>
                        <el-option
                          v-for="icon in iconList"
                          :key="icon.name"
                          :label="icon.label"
                          :value="icon.name"
                        >
                          <div style="display: flex; align-items: center; gap: 6px;">
                            <el-icon :size="14">
                              <component :is="icon.name" />
                            </el-icon>
                            <span>{{ icon.label }}</span>
                          </div>
                        </el-option>
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- 位置 -->
                  <el-table-column label="位置" width="120">
                    <template #default="{ row }">
                      <el-select v-model="row.menuPositionCode" placeholder="选择位置" size="small">
                        <el-option label="按钮栏" value="MenuPosition_ButtonBar" />
                        <el-option label="行操作" value="MenuPosition_Row" />
                        <el-option label="右键操作" value="MenuPosition_ContextMenu" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- 颜色 -->
                  <el-table-column label="颜色" width="110">
                    <template #default="{ row }">
                      <el-select
                        v-model="row.colorType"
                        placeholder="默认"
                        size="small"
                        clearable
                      >
                        <el-option label="默认" value="" />
                        <el-option label="蓝色" value="primary" />
                        <el-option label="绿色" value="success" />
                        <el-option label="橙色" value="warning" />
                        <el-option label="红色" value="danger" />
                        <el-option label="灰色" value="info" />
                        <el-option label="紫色" value="custom-purple" />
                        <el-option label="青色" value="custom-cyan" />
                        <el-option label="粉色" value="custom-pink" />
                        <el-option label="黄色" value="custom-yellow" />
                        <el-option label="深蓝" value="custom-deepblue" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- SQL/API配置 -->
                  <el-table-column label="SQL/API配置" width="140">
                    <template #default="{ row }">
                      <el-button type="primary" link size="small" @click="openButtonPageButtonConfigDialog(currentButtonConfig.pageConfig.buttonList?.indexOf(row))">
                        <el-icon><Operation /></el-icon>
                        配置
                      </el-button>
                      <el-tag v-if="hasButtonConfig(row)" type="success" size="small" style="margin-left: 4px;">已配置</el-tag>
                    </template>
                  </el-table-column>
                  <!-- 操作 -->
                  <el-table-column label="操作" width="140" fixed="right" align="center">
                    <template #default="{ $index: btnIndex }">
                      <el-button-group class="operation-buttons">
                        <el-button type="primary" link size="small" @click="moveUpButtonPageButton(btnIndex)" :disabled="btnIndex === 0">
                          <el-icon><Top /></el-icon>
                        </el-button>
                        <el-button type="primary" link size="small" @click="moveDownButtonPageButton(btnIndex)" :disabled="btnIndex === (currentButtonConfig.pageConfig.buttonList?.length || 0) - 1">
                          <el-icon><Bottom /></el-icon>
                        </el-button>
                        <el-button type="danger" link size="small" @click="removeButtonPageButton(btnIndex)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>

              <!-- 字段映射配置 -->
              <el-tab-pane label="字段映射" name="fieldMapping">
                <el-alert type="info" :closable="false" style="margin-bottom: 16px;">
                  <template #default>
                    <p>配置按钮SQL执行时的字段映射：</p>
                    <ul>
                      <li><strong>字段映射</strong>：从父页面获取字段值，填充到SQL占位符中</li>
                      <li><strong>固定常量</strong>：使用固定的常量值填充到SQL占位符中</li>
                    </ul>
                    <p style="margin-top: 8px;">例如：SQL中的 <code>#{PARENT_ID}</code> 可以从父页面的 ID<code></code> 字段获取值，或使用配置的固定常量。</p>
                  </template>
                </el-alert>

                <div class="button-actions" style="margin-bottom: 12px;">
                  <el-space wrap>
                    <el-button type="primary" size="small" @click="addButtonFieldMapping">
                      <el-icon><Plus /></el-icon>
                      添加字段映射
                    </el-button>
                    <el-button
                      v-if="currentButtonConfig.pageConfig?.buttonFieldMapping && currentButtonConfig.pageConfig.buttonFieldMapping.length > 0"
                      type="danger"
                      plain
                      size="small"
                      @click="currentButtonConfig.pageConfig.buttonFieldMapping = []"
                    >
                      <el-icon><Delete /></el-icon>
                      清空全部
                    </el-button>
                  </el-space>
                  <span class="button-count">共 {{ currentButtonConfig.pageConfig?.buttonFieldMapping?.length || 0 }} 个映射</span>
                </div>

                <el-table :data="currentButtonConfig.pageConfig?.buttonFieldMapping || []" border max-height="300" class="mapping-table">
                  <!-- 值类型 -->
                  <el-table-column label="值类型" width="140">
                    <template #default="{ row }">
                      <el-select v-model="row.valueType" placeholder="选择类型" size="small">
                        <el-option label="字段映射" value="field" />
                        <el-option label="固定常量" value="constant" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <!-- 源字段（父页面） -->
                  <el-table-column label="源字段(父页面)" width="220">
                    <template #default="{ row }">
                      <el-input
                        v-if="row.valueType === 'field'"
                        v-model="row.sourceField"
                        placeholder="如: TECHNOLOGYZONEID"
                        size="small"
                      />
                      <span v-else style="color: #909399; font-size: 12px;">-</span>
                    </template>
                  </el-table-column>
                  <!-- 目标参数名 -->
                  <el-table-column label="目标参数名" width="200">
                    <template #default="{ row }">
                      <el-input
                        v-model="row.targetParam"
                        placeholder="如: TECHNOLOGYZONEID"
                        size="small"
                      />
                      <div style="color: #909399; font-size: 11px; margin-top: 2px;">
                        SQL中使用 #{目标参数名}
                      </div>
                    </template>
                  </el-table-column>
                  <!-- 固定常量值 -->
                  <el-table-column label="固定常量值">
                    <template #default="{ row }">
                      <el-input
                        v-if="row.valueType === 'constant'"
                        v-model="row.constantValue"
                        placeholder="常量值"
                        size="small"
                      />
                      <span v-else style="color: #909399; font-size: 12px;">-</span>
                    </template>
                  </el-table-column>
                  <!-- 操作 -->
                  <el-table-column label="操作" width="80" fixed="right" align="center">
                    <template #default="{ $index }">
                      <el-button
                        type="danger"
                        link
                        size="small"
                        @click="removeButtonFieldMapping($index)"
                      >
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              </el-tabs>
            </el-tab-pane>
          </el-tabs>
          </template>

          <!-- 主从表页面和树表关联页面配置 - 使用嵌套Tab结构 -->
            <template v-if="currentButtonConfig.pageConfig.pageType === 'master_detail' || currentButtonConfig.pageConfig.pageType === 'tree_table'">
              <!-- 主表/从表Tab -->
              <el-tabs v-model="buttonPageMasterTab" type="border-card" class="config-tabs" style="margin-top: 16px;" @tab-remove="handleButtonPageDetailTabRemove">
                <!-- 主表配置 Tab -->
                <el-tab-pane name="master">
                  <template #label>
                    <span>
                      <el-icon><Grid /></el-icon>
                      {{ currentButtonConfig.pageConfig.pageType === 'tree_table' ? '树配置' : '主表配置' }}
                    </span>
                  </template>

                  <!-- 主表内层Tab -->
                  <el-tabs v-model="buttonPageConfigTab" class="inner-config-tabs">
                    <!-- 基本配置 -->
                    <el-tab-pane label="基本配置" name="basic">
                      <el-form-item label="页面标题">
                        <el-input v-model="currentButtonConfig.pageConfig.pageTitle" placeholder="请输入页面标题" />
                      </el-form-item>
                      <el-form-item label="对话框类型">
                        <el-radio-group v-model="currentButtonConfig.pageConfig.dialogType">
                          <el-radio value="dialog">对话框</el-radio>
                          <el-radio value="drawer">抽屉</el-radio>
                        </el-radio-group>
                      </el-form-item>
                      <el-form-item
                        v-if="currentButtonConfig.pageConfig.dialogType === 'dialog'"
                        label="默认全屏"
                      >
                        <el-switch v-model="currentButtonConfig.pageConfig.fullscreen" />
                        <span style="margin-left: 12px; color: #909399; font-size: 12px;">
                          <el-icon><InfoFilled /></el-icon>
                          开启后对话框默认以全屏模式打开
                        </span>
                      </el-form-item>
                      <el-form-item label="宽度">
                        <el-input v-model="currentButtonConfig.pageConfig.pageWidth" placeholder="如: 50%, 800px" />
                      </el-form-item>
                      <el-form-item label="高度">
                        <el-input v-model="currentButtonConfig.pageConfig.pageHeight" placeholder="如: 60vh, 600px" />
                      </el-form-item>
                      <el-form-item
                        v-if="currentButtonConfig.pageConfig.dialogType === 'drawer'"
                        label="抽屉方向"
                      >
                        <el-select v-model="currentButtonConfig.pageConfig.drawerDirection" placeholder="请选择">
                          <el-option label="从右侧打开" value="rtl" />
                          <el-option label="从左侧打开" value="ltr" />
                          <el-option label="从上方打开" value="ttb" />
                          <el-option label="从下方打开" value="btt" />
                        </el-select>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 数据源配置 -->
                    <el-tab-pane label="数据源配置" name="datasource">
                      <el-form-item label="数据库表名">
                        <div style="display: flex; align-items: center; gap: 12px;">
                          <el-input
                            v-model="currentButtonConfig.pageConfig.tableName"
                            placeholder="如: technologyroute"
                            clearable
                            style="width: 300px;"
                          >
                            <template #prepend>
                              <el-icon><Grid /></el-icon>
                            </template>
                          </el-input>
                          <div style="color: #909399; font-size: 12px; flex: 1;">
                            <el-icon><InfoFilled /></el-icon>
                            用于生成按钮的SQL语句（INSERT、UPDATE、DELETE等）
                          </div>
                        </div>
                      </el-form-item>
                      <el-form-item label="SQL语句">
                        <el-input
                          v-model="currentButtonConfig.pageConfig.sqlText"
                          type="textarea"
                          :rows="2"
                          placeholder="输入SQL查询语句，例如: SELECT * FROM sys_table WHERE 1=1"
                        />
                        <div class="sql-actions">
                          <el-button type="primary" link @click="generateColumnsFromButtonPageSql">
                            <el-icon><MagicStick /></el-icon>
                            根据SQL生成列配置
                          </el-button>
                        </div>
                      </el-form-item>

                      <!-- 数据映射配置 - 用于关联弹窗外层父页面数据 -->
                      <div class="data-mapping-container">
                        <div class="mapping-toolbar">
                          <div class="toolbar-left">
                            <el-text type="info" size="small">
                              <el-icon><InfoFilled /></el-icon>
                              将父页面字段映射到WHERE条件参数（用于关联弹窗外层key）
                            </el-text>
                          </div>
                          <div class="toolbar-right">
                            <el-button
                              v-if="dataMappingList.length > 0"
                              type="danger"
                              plain
                              size="small"
                              @click="dataMappingList = []"
                            >
                              <el-icon><Delete /></el-icon> 清空
                            </el-button>
                            <el-button type="primary" size="small" @click="addDataMapping">
                              <el-icon><Plus /></el-icon> 添加映射
                            </el-button>
                          </div>
                        </div>

                        <!-- 映射卡片列表 -->
                        <div v-if="dataMappingList.length > 0" class="mapping-cards">
                          <transition-group name="list">
                            <div
                              v-for="(mapping, mIndex) in dataMappingList"
                              :key="mIndex"
                              class="mapping-card"
                            >
                              <div class="card-header">
                                <div class="card-title">
                                  <el-icon class="title-icon"><Connection /></el-icon>
                                  <span>映射 {{ Number(mIndex) + 1 }}</span>
                                  <el-tag v-if="mapping.description" size="small" type="info" style="margin-left: 8px;">
                                    {{ mapping.description }}
                                  </el-tag>
                                </div>
                                <el-button
                                  type="danger"
                                  link
                                  size="small"
                                  @click="removeDataMapping(Number(mIndex))"
                                  class="delete-btn"
                                >
                                  <el-icon><Delete /></el-icon>
                                </el-button>
                              </div>
                              <div class="card-body">
                                <div class="mapping-row">
                                  <div class="mapping-field">
                                    <label>
                                      <el-icon><ArrowRight /></el-icon>
                                      父页面字段
                                    </label>
                                    <el-input
                                      v-model="mapping.sourceField"
                                      placeholder="如: id"
                                      size="small"
                                      clearable
                                    >
                                      <template #prefix>
                                        <el-icon><Document /></el-icon>
                                      </template>
                                    </el-input>
                                  </div>
                                  <div class="mapping-arrow">
                                    <el-icon><Right /></el-icon>
                                  </div>
                                  <div class="mapping-field">
                                    <label>
                                      <el-icon><DataLine /></el-icon>
                                      目标字段（SQL参数）
                                    </label>
                                    <el-input
                                      v-model="mapping.targetField"
                                      placeholder="如: parent_id"
                                      size="small"
                                      clearable
                                    >
                                      <template #prefix>
                                        <el-icon><DataBoard /></el-icon>
                                      </template>
                                    </el-input>
                                  </div>
                                </div>
                                <div class="mapping-desc">
                                  <el-input
                                    v-model="mapping.description"
                                    placeholder="可选说明，如：关联父页面ID"
                                    size="small"
                                    maxlength="50"
                                    show-word-limit
                                  >
                                    <template #prefix>
                                      <el-icon><ChatDotRound /></el-icon>
                                    </template>
                                  </el-input>
                                </div>
                              </div>
                            </div>
                          </transition-group>
                        </div>

                        <!-- 空状态 -->
                        <div v-else class="mapping-empty">
                          <el-empty description="暂无映射配置" :image-size="60">
                            <template #description>
                              <p style="color: #909399; font-size: 12px;">
                                未配置数据映射！主表将无法根据父页面数据过滤
                              </p>
                            </template>
                            <el-button type="primary" plain @click="addDataMapping">
                              <el-icon><Plus /></el-icon> 添加第一个映射
                            </el-button>
                          </el-empty>
                        </div>

                        <!-- SQL预览 -->
                        <div v-if="dataMappingList.length > 0" class="sql-preview">
                          <div class="preview-header">
                            <el-icon><View /></el-icon>
                            <span>生成的 SQL 条件预览</span>
                          </div>
                          <div class="preview-content">
                            <code>
                              WHERE <template v-for="(m, idx) in dataMappingList" :key="idx">
                                {{ m.targetField }} = #{{ '{' }}{{ m.sourceField }}{{ '}' }}<template v-if="idx < dataMappingList.length - 1"> AND </template>
                              </template>
                            </code>
                          </div>
                        </div>
                      </div>
                    </el-tab-pane>

                    <!-- 树配置（仅树表关联页面显示） -->
                    <el-tab-pane v-if="currentButtonConfig.pageConfig.pageType === 'tree_table'" label="树配置" name="tree">
                      <el-divider content-position="left">树形数据配置</el-divider>
                      <el-form-item label="父级字段">
                        <el-input v-model="currentButtonConfig.pageConfig.treeConfig.parentField" placeholder="如: parent_id" />
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          用于标识节点的父级关系，通常为 parent_id
                        </div>
                      </el-form-item>
                      <el-form-item label="标签字段">
                        <el-input v-model="currentButtonConfig.pageConfig.treeConfig.labelField" placeholder="如: name" />
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          树节点显示的文本字段
                        </div>
                      </el-form-item>
                      <el-form-item label="值字段">
                        <el-input v-model="currentButtonConfig.pageConfig.treeConfig.valueField" placeholder="如: id" />
                        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                          树节点的唯一标识字段
                        </div>
                      </el-form-item>
                      <el-form-item label="默认展开">
                        <el-switch v-model="currentButtonConfig.pageConfig.treeConfig.defaultExpandAll" />
                        <span style="margin-left: 12px; color: #909399; font-size: 12px;">
                          开启后树节点默认全部展开
                        </span>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 列配置 -->
                    <el-tab-pane label="列配置" name="columns">
                      <div class="column-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButtonPageColumn">
                            <el-icon><Plus /></el-icon>
                            添加列
                          </el-button>
                          <el-button type="success" size="small" @click="openButtonPageTableSettings">
                            <el-icon><Setting /></el-icon>
                            表格设置
                          </el-button>
                        </el-space>
                        <span class="column-count">共 {{ currentButtonConfig.pageConfig.columnList?.length || 0 }} 列</span>
                      </div>
                      <el-table :data="currentButtonConfig.pageConfig.columnList || []" border max-height="400" class="column-table">
                        <!-- 字段名 -->
                        <el-table-column label="字段名" width="220">
                          <template #default="{ row }">
                            <el-input v-model="row.field" placeholder="字段名" size="small" />
                          </template>
                        </el-table-column>
                        <!-- 列名 -->
                        <el-table-column label="列名" width="200">
                          <template #default="{ row }">
                            <el-input v-model="row.columnName" placeholder="列名" size="small" />
                          </template>
                        </el-table-column>
                        <!-- 列宽 -->
                        <el-table-column label="列宽" width="80">
                          <template #default="{ row }">
                            <el-input v-model="row.width" size="small" />
                          </template>
                        </el-table-column>
                        <!-- 控件类型 -->
                        <el-table-column label="控件类型" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
                              <el-option label="文本框" value="ControlType_String" />
                              <el-option label="密码框" value="ControlType_Password" />
                              <el-option label="数字框" value="ControlType_Number" />
                              <el-option label="布尔值" value="ControlType_Boolean" />
                              <el-option label="日期" value="ControlType_Date" />
                              <el-option label="日期时间" value="ControlType_DateTime" />
                              <el-option label="下拉框" value="ControlType_Select" />
                              <el-option label="多选下拉" value="ControlType_MultiSelect" />
                              <el-option label="文件上传" value="ControlType_FileUpload" />
                              <el-option label="图片上传" value="ControlType_ImageUpload" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- 数据源 -->
                        <el-table-column label="数据源" width="140">
                          <template #default="{ row, $index }">
                            <el-button type="primary" link size="small" @click="openButtonPageDataSourceDialog($index)">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="row.dataSource" type="success" size="small">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <!-- 列表属性 -->
                        <el-table-column label="列表属性" width="420">
                          <template #default="{ row }">
                            <el-checkbox v-model="row.isPrimaryKey" size="small" @change="handlePrimaryKeyChange('buttonPage', null, row)">主键</el-checkbox>
                            <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
                            <el-checkbox v-model="row.isSearchable" size="small">查询</el-checkbox>
                            <el-checkbox v-model="row.isAdvancedSearch" size="small" :disabled="!row.isSearchable">高级</el-checkbox>
                            <el-checkbox v-model="row.isFuzzySearchable" size="small" :disabled="!row.isSearchable">模糊</el-checkbox>
                          </template>
                        </el-table-column>
                        <!-- 操作 -->
                        <el-table-column label="操作" width="140" fixed="right" align="center">
                          <template #default="{ $index }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpButtonPageColumn($index)" :disabled="$index === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownButtonPageColumn($index)" :disabled="$index === (currentButtonConfig.pageConfig.columnList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeButtonPageColumn($index)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>

                    <!-- 按钮配置 -->
                    <el-tab-pane label="按钮配置" name="buttons">
                      <div class="button-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButtonPageButton">
                            <el-icon><Plus /></el-icon>
                            添加按钮
                          </el-button>
                          <el-button type="success" size="small" @click="generateButtonPageDefaultButtons">
                            <el-icon><MagicStick /></el-icon>
                            生成默认按钮
                          </el-button>
                        </el-space>
                        <span class="button-count">共 {{ currentButtonConfig.pageConfig.buttonList?.length || 0 }} 个按钮</span>
                      </div>
                      <el-table :data="currentButtonConfig.pageConfig.buttonList || []" border max-height="400" class="button-table">
                        <!-- 类型 -->
                        <el-table-column label="类型" width="150">
                          <template #default="{ row }">
                            <el-select v-model="row.typeCode" placeholder="选择类型" size="small">
                              <el-option label="新增按钮" value="ButtonType_AddButton" />
                              <el-option label="编辑按钮" value="ButtonType_EditButton" />
                              <el-option label="删除按钮" value="ButtonType_DeleteButton" />
                              <el-option label="导出按钮" value="ButtonType_ExportButton" />
                              <el-option label="自定义操作按钮" value="ButtonType_OperationButton" />
                              <!-- 弹窗页面配置中不允许再配置自定义弹窗按钮，防止无限嵌套 -->
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- 按钮编码 -->
                        <el-table-column label="按钮编码" width="220">
                          <template #default="{ row }">
                            <el-input
                              v-model="row.buttonCode"
                              placeholder="btn_page_operation_xxx"
                              size="small"
                            />
                          </template>
                        </el-table-column>
                        <!-- 按钮名称 -->
                        <el-table-column label="按钮名称" width="180">
                          <template #default="{ row }">
                            <el-input v-model="row.buttonName" placeholder="按钮名称" size="small" />
                          </template>
                        </el-table-column>
                        <!-- 排序号 -->
                        <el-table-column label="排序号" width="120">
                          <template #default="{ row }">
                            <el-input-number v-model="row.sortNumber" :min="0" :max="9999" size="small" style="width: 100%" />
                          </template>
                        </el-table-column>
                        <!-- 图标 -->
                        <el-table-column label="图标" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.icon" placeholder="选择图标" size="small" filterable>
                              <el-option
                                v-for="icon in iconList"
                                :key="icon.name"
                                :label="icon.label"
                                :value="icon.name"
                              >
                                <div style="display: flex; align-items: center; gap: 6px;">
                                  <el-icon :size="14">
                                    <component :is="icon.name" />
                                  </el-icon>
                                  <span>{{ icon.label }}</span>
                                </div>
                              </el-option>
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- 位置 -->
                        <el-table-column label="位置" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.menuPositionCode" placeholder="选择位置" size="small">
                              <el-option label="按钮栏" value="MenuPosition_ButtonBar" />
                              <el-option label="行操作" value="MenuPosition_Row" />
                              <el-option label="右键操作" value="MenuPosition_ContextMenu" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- 颜色 -->
                        <el-table-column label="颜色" width="110">
                          <template #default="{ row }">
                            <el-select
                              v-if="row.typeCode === 'ButtonType_OperationButton'"
                              v-model="row.colorType"
                              placeholder="默认"
                              size="small"
                              clearable
                            >
                              <el-option label="默认" value="" />
                              <el-option label="蓝色" value="primary" />
                              <el-option label="绿色" value="success" />
                              <el-option label="橙色" value="warning" />
                              <el-option label="红色" value="danger" />
                              <el-option label="灰色" value="info" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- SQL/API配置 -->
                        <el-table-column label="SQL/API配置" width="140">
                          <template #default="{ row, $index }">
                            <el-button type="primary" link size="small" @click="openButtonPageButtonConfigDialog($index)">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="hasButtonConfig(row)" type="success" size="small" style="margin-left: 4px;">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <!-- 操作 -->
                        <el-table-column label="操作" width="140" fixed="right" align="center">
                          <template #default="{ $index: btnIndex }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpButtonPageButton(btnIndex)" :disabled="btnIndex === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownButtonPageButton(btnIndex)" :disabled="btnIndex === (currentButtonConfig.pageConfig.buttonList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeButtonPageButton(btnIndex)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>

                    <!-- 字段映射配置 -->
                    <el-tab-pane label="字段映射" name="fieldMapping">
                      <el-alert type="info" :closable="false" style="margin-bottom: 16px;">
                        <template #default>
                          <p>配置按钮SQL执行时的字段映射：</p>
                          <ul>
                            <li><strong>字段映射</strong>：从父页面获取字段值，填充到SQL占位符中</li>
                            <li><strong>固定常量</strong>：使用固定的常量值填充到SQL占位符中</li>
                          </ul>
                          <p style="margin-top: 8px;">例如：SQL中的 <code>#{TECHNOLOGYZONEID}</code> 可以从父页面的 <code>TECHNOLOGYZONEID</code> 字段获取值，或使用配置的固定常量。</p>
                        </template>
                      </el-alert>

                      <div class="button-actions" style="margin-bottom: 12px;">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButtonFieldMapping">
                            <el-icon><Plus /></el-icon>
                            添加字段映射
                          </el-button>
                          <el-button
                            v-if="currentButtonConfig.pageConfig?.buttonFieldMapping && currentButtonConfig.pageConfig.buttonFieldMapping.length > 0"
                            type="danger"
                            plain
                            size="small"
                            @click="currentButtonConfig.pageConfig.buttonFieldMapping = []"
                          >
                            <el-icon><Delete /></el-icon>
                            清空全部
                          </el-button>
                        </el-space>
                        <span class="button-count">共 {{ currentButtonConfig.pageConfig?.buttonFieldMapping?.length || 0 }} 个映射</span>
                      </div>

                      <el-table :data="currentButtonConfig.pageConfig?.buttonFieldMapping || []" border max-height="300" class="mapping-table">
                        <!-- 值类型 -->
                        <el-table-column label="值类型" width="140">
                          <template #default="{ row }">
                            <el-select v-model="row.valueType" placeholder="选择类型" size="small">
                              <el-option label="字段映射" value="field" />
                              <el-option label="固定常量" value="constant" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <!-- 源字段（父页面） -->
                        <el-table-column label="源字段(父页面)" width="220">
                          <template #default="{ row }">
                            <el-input
                              v-if="row.valueType === 'field'"
                              v-model="row.sourceField"
                              placeholder="如: TECHNOLOGYZONEID"
                              size="small"
                            />
                            <span v-else style="color: #909399; font-size: 12px;">-</span>
                          </template>
                        </el-table-column>
                        <!-- 目标参数名 -->
                        <el-table-column label="目标参数名" width="200">
                          <template #default="{ row }">
                            <el-input
                              v-model="row.targetParam"
                              placeholder="如: TECHNOLOGYZONEID"
                              size="small"
                            />
                            <div style="color: #909399; font-size: 11px; margin-top: 2px;">
                              SQL中使用 #{目标参数名}
                            </div>
                          </template>
                        </el-table-column>
                        <!-- 固定常量值 -->
                        <el-table-column label="固定常量值">
                          <template #default="{ row }">
                            <el-input
                              v-if="row.valueType === 'constant'"
                              v-model="row.constantValue"
                              placeholder="常量值"
                              size="small"
                            />
                            <span v-else style="color: #909399; font-size: 12px;">-</span>
                          </template>
                        </el-table-column>
                        <!-- 操作 -->
                        <el-table-column label="操作" width="80" fixed="right" align="center">
                          <template #default="{ $index }">
                            <el-button
                              type="danger"
                              link
                              size="small"
                              @click="removeButtonFieldMapping($index)"
                            >
                              <el-icon><Delete /></el-icon>
                            </el-button>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>
                  </el-tabs>
                </el-tab-pane>

                <!-- 添加从表按钮 (初始状态 - 没有从表时显示) -->
                <template v-if="!currentButtonConfig.pageConfig.detailTables || currentButtonConfig.pageConfig.detailTables.length === 0">
                  <el-tab-pane name="add-detail">
                    <template #label>
                      <el-button type="primary" size="small" @click="addButtonPageDetailTable">
                        <el-icon><Plus /></el-icon>
                        添加从表
                      </el-button>
                    </template>
                    <div class="empty-detail-hint">
                      <el-empty description="暂无从表配置，点击上方按钮添加从表" />
                    </div>
                  </el-tab-pane>
                </template>

                <!-- 从表配置 Tab (动态) -->
                <el-tab-pane
                  v-for="(detailTable, detailIndex) in currentButtonConfig.pageConfig.detailTables"
                  :key="detailIndex"
                  :label="detailTable.tableLabel || `从表${detailIndex + 1}`"
                  :name="`detail-${detailIndex}`"
                  closable
                >
                  <template #label>
                    <el-icon><Files /></el-icon>
                    {{ detailTable.tableLabel || `从表${detailIndex + 1}` }}
                  </template>

                  <!-- 从表的内层Tab -->
                  <el-tabs v-model="detailTable.activeTab"  class="inner-config-tabs">
                    <!-- 从表信息 -->
                    <el-tab-pane label="从表信息" name="info">
                      <el-form-item label="从表名称">
                        <el-input v-model="detailTable.tableLabel" placeholder="如: 订单明细" style="width: 300px;" />
                      </el-form-item>

                      <!-- 数据映射配置 -->
                      <el-divider content-position="left">
                        <span style="display: flex; align-items: center; gap: 8px;">
                          <el-icon><Link /></el-icon>
                          关联配置
                          <el-tag v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" type="success" size="small">
                            {{ detailTable.dataMapping.length }} 个映射
                          </el-tag>
                        </span>
                      </el-divider>

                      <!-- 数据映射配置区域 -->
                      <div class="data-mapping-container">
                        <!-- 工具栏 -->
                        <div class="mapping-toolbar">
                          <div class="toolbar-left">
                            <el-text type="info" size="small">
                              <el-icon><InfoFilled /></el-icon>
                              将父页面/主表字段映射到从表SQL的WHERE条件，支持多字段关联
                            </el-text>
                          </div>
                          <div class="toolbar-right">
                            <el-button
                              v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0"
                              type="danger"
                              plain
                              size="small"
                              @click="clearButtonPageDetailDataMapping(detailIndex)"
                            >
                              <el-icon><Delete /></el-icon> 清空
                            </el-button>
                            <el-button type="primary" size="small" @click="addButtonPageDetailDataMapping(detailIndex)">
                              <el-icon><Plus /></el-icon> 添加映射
                            </el-button>
                          </div>
                        </div>

                        <!-- 映射卡片列表 -->
                        <div v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" class="mapping-cards">
                          <transition-group name="list">
                            <div
                              v-for="(mapping, mIndex) in detailTable.dataMapping"
                              :key="mIndex"
                              class="mapping-card"
                            >
                              <div class="card-header">
                                <div class="card-title">
                                  <el-icon class="title-icon"><Connection /></el-icon>
                                  <span>映射 {{ Number(mIndex) + 1 }}</span>
                                  <el-tag v-if="mapping.description" size="small" type="info" style="margin-left: 8px;">
                                    {{ mapping.description }}
                                  </el-tag>
                                </div>
                                <el-button
                                  type="danger"
                                  link
                                  size="small"
                                  @click="removeButtonPageDetailDataMapping(detailIndex, Number(mIndex))"
                                  class="delete-btn"
                                >
                                  <el-icon><Delete /></el-icon>
                                </el-button>
                              </div>
                              <div class="card-body">
                                <div class="mapping-row">
                                  <div class="mapping-field">
                                    <label>
                                      <el-icon><ArrowRight /></el-icon>
                                      父页面字段
                                    </label>
                                    <el-input
                                      v-model="mapping.sourceField"
                                      placeholder="如: id"
                                      size="small"
                                      clearable
                                    >
                                      <template #prefix>
                                        <el-icon><Document /></el-icon>
                                      </template>
                                    </el-input>
                                  </div>
                                  <div class="mapping-arrow">
                                    <el-icon><Right /></el-icon>
                                  </div>
                                  <div class="mapping-field">
                                    <label>
                                      <el-icon><DataLine /></el-icon>
                                      目标字段（SQL参数）
                                    </label>
                                    <el-input
                                      v-model="mapping.targetField"
                                      placeholder="如: project_id"
                                      size="small"
                                      clearable
                                    >
                                      <template #prefix>
                                        <el-icon><DataBoard /></el-icon>
                                      </template>
                                    </el-input>
                                  </div>
                                </div>
                                <div class="mapping-desc">
                                  <el-input
                                    v-model="mapping.description"
                                    placeholder="可选说明，如：项目ID关联"
                                    size="small"
                                    maxlength="50"
                                    show-word-limit
                                  >
                                    <template #prefix>
                                      <el-icon><ChatDotRound /></el-icon>
                                    </template>
                                  </el-input>
                                </div>
                              </div>
                            </div>
                          </transition-group>
                        </div>

                        <!-- 空状态 -->
                        <div v-else class="mapping-empty">
                          <el-empty description="暂无映射配置" :image-size="80">
                            <template #description>
                              <p style="color: #909399; font-size: 12px;">
                                未配置数据映射！从表将无法根据父页面/主表过滤数据
                              </p>
                            </template>
                            <el-button type="primary" plain @click="addButtonPageDetailDataMapping(detailIndex)">
                              <el-icon><Plus /></el-icon> 添加第一个映射
                            </el-button>
                          </el-empty>
                        </div>

                        <!-- SQL预览 -->
                        <div v-if="detailTable.dataMapping && detailTable.dataMapping.length > 0" class="sql-preview">
                          <div class="preview-header">
                            <el-icon><View /></el-icon>
                            <span>生成的 SQL 条件预览</span>
                          </div>
                          <div class="preview-content">
                            <code>
                              WHERE <template v-for="(m, idx) in detailTable.dataMapping" :key="idx">
                                {{ m.targetField }} = #{{ '{' }}{{ m.sourceField }}{{ '}' }}<template v-if="idx < detailTable.dataMapping.length - 1"> AND </template>
                              </template>
                            </code>
                          </div>
                        </div>
                      </div>
                    </el-tab-pane>

                    <!-- 数据源配置 -->
                    <el-tab-pane label="数据源配置" name="datasource">
                      <el-form-item label="数据库表名">
                        <div style="display: flex; align-items: center; gap: 12px;">
                          <el-input
                            v-model="detailTable.tableName"
                            placeholder="如: technologyroute_detail"
                            clearable
                            style="width: 300px;"
                          >
                            <template #prepend>
                              <el-icon><Grid /></el-icon>
                            </template>
                          </el-input>
                          <div style="color: #909399; font-size: 12px; flex: 1;">
                            <el-icon><InfoFilled /></el-icon>
                            用于生成按钮的SQL语句
                          </div>
                        </div>
                      </el-form-item>

                      <el-form-item label="SQL语句">
                        <el-input
                          v-model="detailTable.sqlText"
                          type="textarea"
                          :rows="2"
                          placeholder="输入SQL查询语句，例如: SELECT * FROM sys_detail WHERE 1=1"
                        />
                        <div class="sql-actions">
                          <el-button type="primary" link @click="generateButtonPageDetailColumnsFromSql(detailIndex)">
                            <el-icon><MagicStick /></el-icon>
                            根据SQL生成列配置
                          </el-button>
                        </div>
                      </el-form-item>
                    </el-tab-pane>

                    <!-- 列配置 -->
                    <el-tab-pane label="列配置" name="column">
                      <div class="column-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButtonPageDetailColumn(detailIndex)">
                            <el-icon><Plus /></el-icon>
                            添加列
                          </el-button>
                          <el-button type="success" size="small" @click="openButtonPageDetailTableSettingsDialog(detailIndex)">
                            <el-icon><Setting /></el-icon>
                            表格设置
                          </el-button>
                        </el-space>
                        <span class="column-count">共 {{ detailTable.columnList?.length || 0 }} 列</span>
                      </div>

                      <el-table :data="detailTable.columnList || []" border max-height="400" class="column-table">
                        <el-table-column label="字段名" width="180">
                          <template #default="{ row }">
                            <el-input v-model="row.field" placeholder="字段名" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="列名" width="180">
                          <template #default="{ row }">
                            <el-input v-model="row.columnName" placeholder="列名" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="列宽" width="70">
                          <template #default="{ row }">
                            <el-input v-model="row.width"  size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="控件类型" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.controlTypeCode" placeholder="选择" size="small">
                              <el-option label="文本框" value="ControlType_String" />
                              <el-option label="密码框" value="ControlType_Password" />
                              <el-option label="数字框" value="ControlType_Number" />
                              <el-option label="布尔值" value="ControlType_Boolean" />
                              <el-option label="日期" value="ControlType_Date" />
                              <el-option label="日期时间" value="ControlType_DateTime" />
                              <el-option label="下拉框" value="ControlType_Select" />
                              <el-option label="多选下拉" value="ControlType_MultiSelect" />
                              <el-option label="文件上传" value="ControlType_FileUpload" />
                              <el-option label="图片上传" value="ControlType_ImageUpload" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="数据源" width="140">
                          <template #default="{ row, $index }">
                            <el-button type="primary" link size="small" @click="openButtonPageDetailDataSourceDialog(detailIndex, $index)">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="row.dataSource" type="success" size="small">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="列表属性" width="400">
                          <template #default="{ row }">
                            <el-checkbox v-model="row.isPrimaryKey" size="small" @change="handleButtonPageDetailPrimaryKeyChange(detailIndex, row)">主键</el-checkbox>
                            <el-checkbox v-model="row.isHidden" size="small">隐藏</el-checkbox>
                            <el-checkbox v-model="row.isSearchable" size="small" @change="handleButtonPageDetailSearchableChange(detailIndex, row)">查询</el-checkbox>
                            <el-checkbox v-model="row.isAdvancedSearch" size="small" :disabled="!row.isSearchable">高级</el-checkbox>
                            <el-checkbox v-model="row.isFuzzySearchable" size="small" :disabled="!row.isSearchable">模糊</el-checkbox>
                          </template>
                        </el-table-column>
                        <el-table-column label="操作" width="130" fixed="right" align="center">
                          <template #default="{ $index }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpButtonPageDetailColumn(detailIndex, $index)" :disabled="$index === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownButtonPageDetailColumn(detailIndex, $index)" :disabled="$index === (detailTable.columnList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeButtonPageDetailColumn(detailIndex, $index)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>

                    <!-- 按钮配置 -->
                    <el-tab-pane label="按钮配置" name="button">
                      <div class="button-actions">
                        <el-space wrap>
                          <el-button type="primary" size="small" @click="addButtonPageDetailButton(detailIndex)">
                            <el-icon><Plus /></el-icon>
                            添加按钮
                          </el-button>
                          <el-button type="success" size="small" @click="generateButtonPageDetailDefaultButtons(detailIndex)">
                            <el-icon><MagicStick /></el-icon>
                            生成默认按钮
                          </el-button>
                        </el-space>
                        <span class="button-count">共 {{ detailTable.buttonList?.length || 0 }} 个按钮</span>
                      </div>

                      <el-table :data="detailTable.buttonList || []" border max-height="400" class="button-table">
                        <el-table-column label="类型" width="150">
                          <template #default="{ row }">
                            <el-select v-model="row.typeCode" placeholder="选择类型" size="small">
                              <el-option label="新增按钮" value="ButtonType_AddButton" />
                              <el-option label="编辑按钮" value="ButtonType_EditButton" />
                              <el-option label="删除按钮" value="ButtonType_DeleteButton" />
                              <el-option label="导出按钮" value="ButtonType_ExportButton" />
                              <el-option label="自定义操作按钮" value="ButtonType_OperationButton" />
                              <!-- 弹窗页面配置中不允许再配置自定义弹窗按钮，防止无限嵌套 -->
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="按钮编码" width="200">
                          <template #default="{ row, $index: btnIndex }">
                            <el-input
                              v-model="row.buttonCode"
                              placeholder="btn_detail_x_operation_xxx"
                              size="small"
                              :class="{ 'button-code-duplicate': checkButtonPageDetailButtonCodeDuplicate(detailIndex, row.buttonCode, btnIndex) }"
                            />
                          </template>
                        </el-table-column>
                        <el-table-column label="按钮名称" width="130">
                          <template #default="{ row }">
                            <el-input v-model="row.buttonName" placeholder="按钮名称" size="small" />
                          </template>
                        </el-table-column>
                        <el-table-column label="排序号" width="100">
                          <template #default="{ row }">
                            <el-input-number v-model="row.sortNumber" :min="0" :max="9999" size="small" style="width: 100%" />
                          </template>
                        </el-table-column>
                        <el-table-column label="图标" width="120">
                          <template #default="{ row }">
                            <el-select v-model="row.icon" placeholder="选择图标" size="small" filterable>
                              <el-option
                                v-for="icon in iconList"
                                :key="icon.name"
                                :label="icon.label"
                                :value="icon.name"
                              >
                                <div style="display: flex; align-items: center; gap: 6px;">
                                  <el-icon :size="14">
                                    <component :is="icon.name" />
                                  </el-icon>
                                  <span>{{ icon.label }}</span>
                                </div>
                              </el-option>
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="位置" width="110">
                          <template #default="{ row }">
                            <el-select v-model="row.menuPositionCode" placeholder="选择位置" size="small">
                              <el-option label="按钮栏" value="MenuPosition_ButtonBar" />
                              <el-option label="行操作" value="MenuPosition_Row" />
                              <el-option label="右键操作" value="MenuPosition_ContextMenu" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="颜色" width="110">
                          <template #default="{ row }">
                            <el-select
                              v-if="row.typeCode === 'ButtonType_OperationButton'"
                              v-model="row.colorType"
                              placeholder="默认"
                              size="small"
                              clearable
                            >
                              <el-option label="默认" value="" />
                              <el-option label="蓝色" value="primary" />
                              <el-option label="绿色" value="success" />
                              <el-option label="橙色" value="warning" />
                              <el-option label="红色" value="danger" />
                              <el-option label="灰色" value="info" />
                            </el-select>
                          </template>
                        </el-table-column>
                        <el-table-column label="SQL/API配置" width="135">
                          <template #default="{ row }">
                            <el-button type="primary" link size="small" @click="openButtonPageDetailButtonConfigDialog(detailIndex, row)">
                              <el-icon><Operation /></el-icon>
                              配置
                            </el-button>
                            <el-tag v-if="hasButtonPageConfig(row)" type="success" size="small" style="margin-left: 4px;">已配置</el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="操作" width="120" fixed="right" align="center">
                          <template #default="{ $index }">
                            <el-button-group class="operation-buttons">
                              <el-button type="primary" link size="small" @click="moveUpButtonPageDetailButton(detailIndex, $index)" :disabled="$index === 0">
                                <el-icon><Top /></el-icon>
                              </el-button>
                              <el-button type="primary" link size="small" @click="moveDownButtonPageDetailButton(detailIndex, $index)" :disabled="$index === (detailTable.buttonList?.length || 0) - 1">
                                <el-icon><Bottom /></el-icon>
                              </el-button>
                              <el-button type="danger" link size="small" @click="removeButtonPageDetailButton(detailIndex, $index)">
                                <el-icon><Delete /></el-icon>
                              </el-button>
                            </el-button-group>
                          </template>
                        </el-table-column>
                      </el-table>
                    </el-tab-pane>
                  </el-tabs>
                </el-tab-pane>

                <!-- 添加从表按钮 (有从表时显示在最后) -->
                <template v-if="currentButtonConfig.pageConfig.detailTables && currentButtonConfig.pageConfig.detailTables.length > 0">
                  <el-tab-pane name="add-detail-tab">
                    <template #label>
                      <el-button type="primary" size="small" @click="addButtonPageDetailTable">
                        <el-icon><Plus /></el-icon>
                        添加从表
                      </el-button>
                    </template>
                  </el-tab-pane>
                </template>
              </el-tabs>
            </template>
          </template>

          <template v-else>
            <el-form-item :label="getPageTypeLabel()">
              <el-input
                v-model="currentButtonConfig.pageValue"
                :placeholder="getPageTypePlaceholder()"
                clearable
              />
            </el-form-item>
            <el-alert
              title="提示"
              type="info"
              :closable="false"
              style="margin-top: 8px;"
            >
              <template v-if="currentButtonConfig?.pageType === 'component'">
                <strong>组件配置：</strong>输入组件名称（如 RoleMenuDialog），系统会在点击按钮时打开对应的弹窗组件。<br/>
                <span style="color: #E6A23C;">推荐：系统内实现的页面统一使用组件方式。</span>
              </template>
              <template v-else-if="currentButtonConfig?.pageType === 'url'">
                <strong>外部链接：</strong>输入完整的URL（如 https://www.example.com），系统会在弹窗中通过iframe嵌入外部页面。<br/>
                <span style="color: #F56C6C;">注意：仅用于外部链接，系统内页面请使用"组件"方式。</span>
              </template>
              <template v-else>
                <strong>弹窗配置页面：</strong>通过配置数据源、列、按钮等实现完整的弹窗页面功能
              </template>
            </el-alert>
          </template>
        </template>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="buttonConfigDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearButtonConfig">清空</el-button>
          <el-button v-if="buttonConfigType === 'sql'" type="primary" @click="copyButtonSql">
            <el-icon><DocumentCopy /></el-icon>
            复制SQL
          </el-button>
          <el-button type="success" @click="saveButtonConfig">
            <el-icon><Check /></el-icon>
            保存配置
          </el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 弹窗页面按钮配置对话框（嵌套对话框） -->
    <el-dialog
      v-model="nestedButtonConfigDialogVisible"
      title="弹窗页面按钮配置"
      width="800px"
      :fullscreen="nestedButtonConfigFullscreen"
      @close="handleNestedButtonConfigClose"
    >
      <template #header="{ titleId, titleClass }">
        <div class="dialog-header">
          <span :id="titleId" :class="titleClass">弹窗页面按钮配置</span>
          <el-button
            circle
            size="small"
            @click="nestedButtonConfigFullscreen = !nestedButtonConfigFullscreen"
            style="margin-left: auto;"
          >
            <el-icon v-if="nestedButtonConfigFullscreen"><Crop /></el-icon>
            <el-icon v-else><FullScreen /></el-icon>
          </el-button>
        </div>
      </template>
      <!-- 自定义操作按钮的按钮行为配置 -->
      <template v-if="nestedButtonConfig?.typeCode === 'ButtonType_OperationButton'">
        <el-divider content-position="left">按钮行为配置</el-divider>

        <!-- 是否显示表单 -->
        <el-form-item label="显示表单">
          <el-switch
            v-model="nestedButtonConfig.showForm"
            active-text="是"
            inactive-text="否"
          />
          <div class="form-tip">
            开启后点击按钮会显示表单，关闭则直接执行操作
          </div>
        </el-form-item>

        <!-- 选择要求配置 -->
        <el-form-item label="选择要求">
          <el-radio-group v-model="nestedButtonConfig.selectionMode">
            <el-radio value="none">无需选择</el-radio>
            <el-radio value="single">单选</el-radio>
            <el-radio value="multiple">多选</el-radio>
          </el-radio-group>
          <div class="form-tip">
            无需选择：不依赖表格数据；单选：只能选择一条数据；多选：可以选择多条数据
          </div>
        </el-form-item>

        <!-- 表单对话框配置（仅当 showForm 为 true 时显示） -->
        <template v-if="nestedButtonConfig.showForm">
          <el-form-item label="表单标题">
            <el-input v-model="nestedButtonConfig.formDialogTitle" placeholder="留空使用默认标题" />
          </el-form-item>

          <el-form-item label="提交按钮文本">
            <el-input v-model="nestedButtonConfig.formSubmitText" placeholder="留空使用默认文本" />
          </el-form-item>
        </template>

        <el-divider />
      </template>

      <el-form label-width="120px">
        <el-form-item label="按钮类型">
          <el-tag :type="getButtonTypeTag(nestedButtonConfig?.typeCode)">
            {{ getButtonTypeName(nestedButtonConfig?.typeCode) }}
          </el-tag>
        </el-form-item>

        <el-form-item label="配置方式">
          <el-radio-group v-model="nestedButtonConfigType">
            <el-radio value="sql">SQL语句</el-radio>
            <el-radio v-if="nestedButtonConfig?.typeCode !== 'ButtonType_DeleteButton'" value="api">API接口</el-radio>
            <el-radio v-if="nestedButtonConfig?.typeCode !== 'ButtonType_DeleteButton'" value="procedure">存储过程</el-radio>
          </el-radio-group>
          <div v-if="nestedButtonConfig?.typeCode === 'ButtonType_DeleteButton'" class="form-tip">
            删除按钮仅支持SQL配置，复杂删除逻辑请使用自定义操作按钮
          </div>
        </el-form-item>

        <!-- SQL配置 -->
        <template v-if="nestedButtonConfigType === 'sql'">
          <el-form-item label="SQL语句">
            <el-input
              v-model="editableNestedButtonSql"
              type="textarea"
              :rows="10"
              placeholder="请输入SQL语句"
              style="font-family: 'Courier New', monospace;"
            />

            <!-- SQL操作按钮 -->
            <div class="sql-actions">
              <el-button type="warning" link @click="regenerateNestedSqlFromFields">
                <el-icon><RefreshRight /></el-icon>
                从字段生成SQL
              </el-button>
            </div>
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowNestedButtonFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="nestedButtonConfig.formFields"
              :column-list="getNestedButtonColumnList()"
              :button-type-code="nestedButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>

        <!-- API配置 -->
        <template v-else-if="nestedButtonConfigType === 'api'">
          <el-form-item label="API地址">
            <el-input
              v-model="editableNestedButtonApiUrl"
              placeholder="例如: /api/wms/custom/process-order"
              clearable
            >
              <template #prepend>
                <el-icon><Link /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="请求方式">
            <el-select v-model="editableNestedButtonApiMethod" placeholder="选择请求方式" style="width: 200px;">
              <el-option label="GET" value="GET" />
              <el-option label="POST" value="POST" />
              <el-option label="PUT" value="PUT" />
              <el-option label="DELETE" value="DELETE" />
            </el-select>
          </el-form-item>
          <el-form-item label="请求参数">
            <el-input
              v-model="editableNestedButtonApiParams"
              type="textarea"
              :rows="4"
              placeholder="可选的JSON格式请求参数，例如: {&quot;param1&quot;: &quot;value1&quot;}"
              style="font-family: 'Courier New', monospace;"
            />
          </el-form-item>
          <el-form-item label="生成参数">
            <el-button
              type="primary"
              size="small"
              @click="generateAndSetNestedButtonApiParams"
            >
              <el-icon><MagicStick /></el-icon>
              根据字段配置生成参数
            </el-button>
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowNestedButtonFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="nestedButtonConfig.formFields"
              :column-list="getNestedButtonColumnList()"
              :button-type-code="nestedButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>

        <!-- 存储过程配置 -->
        <template v-else-if="nestedButtonConfigType === 'procedure'">
          <el-form-item label="存储过程名称" required>
            <el-input
              v-model="nestedButtonConfig.procedureName"
              placeholder="例如: sp_procedureName"
              clearable
            >
              <template #prepend>
                <el-icon><DataLine /></el-icon>
              </template>
            </el-input>
            <div class="form-tip">支持MySQL存储过程，使用CALL语法调用</div>
          </el-form-item>

          <el-form-item label="配置模式">
            <el-radio-group v-model="nestedProcedureConfigMode">
              <el-radio value="simple">简单模式</el-radio>
              <el-radio value="advanced">高级模式</el-radio>
            </el-radio-group>
          </el-form-item>

          <!-- 简单模式：只需填写参数占位符 -->
          <template v-if="nestedProcedureConfigMode === 'simple'">
            <el-form-item label="生成参数">
              <el-button type="primary" size="small" @click="generateAndSetNestedButtonProcedureParams">
                <el-icon><MagicStick /></el-icon>
                根据字段配置生成参数
              </el-button>
            </el-form-item>
            <el-form-item label="参数占位符">
              <el-input
                v-model="nestedSimpleProcedureParams"
                type="textarea"
                :rows="2"
                placeholder="例如: #{id}, #{name}, #{status}"
                style="font-family: 'Courier New', monospace;"
              />
              <div class="form-tip">使用 #{字段名} 格式，系统自动处理为IN参数</div>
            </el-form-item>
          </template>

          <!-- 高级模式：完整参数配置 -->
          <template v-else>
            <el-form-item label="参数配置">
              <el-collapse>
                <el-collapse-item title="参数配置（点击展开/收起）">
                  <ProcedureParamEditor v-model="nestedButtonConfig.procedureParams" />
                </el-collapse-item>
              </el-collapse>
            </el-form-item>
          </template>

          <el-form-item label="返回类型">
            <el-select
              v-model="nestedButtonConfig.procedureReturnType"
              placeholder="请选择返回类型"
              style="width: 100%;"
            >
              <el-option label="结果集（ResultSet）" value="resultSet">
                <div>返回SELECT查询结果集</div>
              </el-option>
              <el-option label="OUT参数" value="outParams">
                <div>返回OUT/INOUT参数的值</div>
              </el-option>
              <el-option label="两者都返回" value="both">
                <div>同时返回结果集和OUT参数</div>
              </el-option>
            </el-select>
          </el-form-item>

          <!-- 存储过程调用预览 -->
          <el-form-item label="调用预览">
            <el-input
              :model-value="generateNestedButtonProcedureCallPreview()"
              type="textarea"
              :rows="3"
              readonly
              style="font-family: 'Courier New', monospace;"
            />
          </el-form-item>

          <!-- 表单字段配置：只在需要表单输入的按钮类型中显示 -->
          <el-form-item
            v-if="shouldShowNestedButtonFormFieldConfig()"
            label="表单字段"
          >
            <ButtonFormFieldEditor
              v-model="nestedButtonConfig.formFields"
              :column-list="getNestedButtonColumnList()"
              :button-type-code="nestedButtonConfig?.typeCode"
            />
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-space>
          <el-button @click="nestedButtonConfigDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="clearNestedButtonConfig">清空</el-button>
          <el-button v-if="nestedButtonConfigType === 'sql'" type="primary" @click="copyNestedButtonSql">
            <el-icon><DocumentCopy /></el-icon>
            复制SQL
          </el-button>
          <el-button type="success" @click="saveNestedButtonConfig">
            <el-icon><Check /></el-icon>
            保存配置
          </el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 多语言配置对话框 -->
    <I18nConfigDialog
      v-model="showI18nDialog"
      :menu-id="menuForm.id"
      :page-name="menuForm.pageName"
      :i18n-json="menuForm.i18nJson"
      :column-list="columnList"
      :button-list="buttonList"
      :detail-table-list="detailTablesConfig"
      @save="handleSaveI18nConfig"
    />

    <!-- 表格设置对话框 -->
    <TableSettingsDialog
      v-model="showTableSettingsDialog"
      :title="getTableSettingsTitle()"
      :columns="getTableSettingsColumns()"
      :settings="currentTableSettings"
      @confirm="handleSaveTableSettings"
    />

    <!-- 历史记录对话框 -->
    <el-dialog v-model="archiveDialogVisible" title="配置历史记录" width="1000px">
      <el-table :data="archiveList" border max-height="500">
        <el-table-column label="归档时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.archiveTime) }}</template>
        </el-table-column>
        <el-table-column label="归档人" width="120" prop="archiveBy" />
        <el-table-column label="变更说明" min-width="200" prop="changeDescription">
          <template #default="{ row }">{{ row.changeDescription || '-' }}</template>
        </el-table-column>
        <el-table-column label="配置更新时间" width="180">
          <template #default="{ row }">{{ row.updateTime ? formatDateTime(row.updateTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleViewArchive(row)">
              <el-icon><View /></el-icon>查看详情
            </el-button>
            <el-button type="warning" link size="small" @click="handleRollback(row)">
              <el-icon><RefreshLeft /></el-icon>回滚
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer><el-button @click="archiveDialogVisible = false">关闭</el-button></template>
    </el-dialog>

    <!-- 历史详情预览对话框 -->
    <el-dialog v-model="archiveDetailDialogVisible" title="历史配置详情" width="800px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="页面名称">{{ currentArchive?.pageName }}</el-descriptions-item>
        <el-descriptions-item label="归档时间">{{ currentArchive?.archiveTime }}</el-descriptions-item>
        <el-descriptions-item label="变更说明">{{ currentArchive?.changeDescription || '-' }}</el-descriptions-item>
        <el-descriptions-item label="SQL语句">
          <el-input :model-value="currentArchive?.sqlText" type="textarea" :rows="3" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="配置JSON">
          <el-input :model-value="formatJson(currentArchive?.configJson)" type="textarea" :rows="5" readonly />
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-space>
          <el-button @click="archiveDetailDialogVisible = false">关闭</el-button>
          <el-button type="warning" @click="handleRollbackFromDetail">
            <el-icon><RefreshLeft /></el-icon>回滚到此版本
          </el-button>
        </el-space>
      </template>
    </el-dialog>

    <!-- 隐藏的文件输入 -->
    <input
      ref="fileInputRef"
      type="file"
      accept=".json"
      style="display: none"
      @change="handleFileChange"
    />

    <!-- 差异预览对话框 -->
    <el-dialog
      v-model="diffDialogVisible"
      title="配置差异预览"
      width="700px"
      :close-on-click-modal="false"
    >
      <el-alert
        :title="diffList.length > 0 ? '以下配置将被修改，请确认后执行覆盖操作' : '配置无变化，仍可继续导入'"
        :type="diffList.length > 0 ? 'warning' : 'info'"
        :closable="false"
        style="margin-bottom: 20px"
      />
      <el-table v-if="diffList.length > 0" :data="diffList" border max-height="400" size="small">
        <el-table-column label="字段" prop="field" width="120" />
        <el-table-column label="当前值" prop="oldValue" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span :class="{ 'diff-changed': row.oldValue !== row.newValue }">{{ row.oldValue || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="新值" prop="newValue" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="diff-new-value">{{ row.newValue || '-' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <el-alert
        v-else
        title="导入的配置与当前配置完全相同"
        type="info"
        :closable="false"
        style="margin-bottom: 20px"
      />
      <template #footer>
        <el-space>
          <el-button @click="diffDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="confirmOverwrite">
            <el-icon><Check /></el-icon>
            确认覆盖
          </el-button>
        </el-space>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox, ElLoading, type FormInstance, type FormRules } from 'element-plus'
import { Check, Switch, DocumentCopy, Setting, Clock, View, RefreshLeft, MoreFilled, Upload, Download, MagicStick, InfoFilled, Plus, Delete, Crop, FullScreen, Top, Bottom, Operation, Files, Grid, Link, DataLine } from '@element-plus/icons-vue'
import {
  menuApi,
  type Menu,
  type MenuArchive,
  type MenuExportData,
  type ConfigDiff
} from '@/modules/system/api/menu'
import I18nConfigDialog from '@/components/I18nConfigDialog.vue'
import TableSettingsDialog from '@/components/TableSettingsDialog.vue'
import ProcedureParamEditor from '@/components/ProcedureParamEditor.vue'
import ButtonFormFieldEditor from '@/components/ButtonFormFieldEditor.vue'

defineOptions({
  name: 'MenuManagement'
})

// 菜单树数据
const menuTreeData = ref<Menu[]>([])
const selectedMenu = ref<Menu | null>(null)
const showAddForm = ref(false)
const currentNode = ref<Menu | null>(null) // 当前悬停的菜单节点

// 历史记录相关
const archiveDialogVisible = ref(false)
const archiveDetailDialogVisible = ref(false)
const archiveList = ref<MenuArchive[]>([])
const currentArchive = ref<MenuArchive | null>(null)

// 配置标签页激活状态
const activeConfigTab = ref('database')

// 主表配置内部Tab激活状态
const activeMasterConfigTab = ref('database')

// 导入导出相关
const fileInputRef = ref<HTMLInputElement>()
const diffDialogVisible = ref(false)
const diffList = ref<ConfigDiff[]>([])
const pendingImportConfig = ref<MenuExportData | null>(null)

// 菜单表单
const menuFormRef = ref<FormInstance>()
const menuForm = reactive({
  id: undefined as string | undefined,
  parentId: undefined as string | undefined,
  pageName: '',
  icon: '',
  typeCode: 'MenuType_Menu',
  menuPositionCode: 'MenuPosition_Sidebar',
  sortNumber: 0,
  linkType: 'internal' as 'internal' | 'external' | 'iframe',
  url: '',
  sqlText: '',
  configJson: '',
  i18nJson: '',
  tableName: '',
  pageType: 'simple' as 'simple' | 'master_detail' | 'directory' | 'tree_table',
  status: 1,
  changeDescription: '',
  // 树表关联页面的主表树配置
  treeConfig: {
    parentField: 'parent_id',
    labelField: 'name',
    valueField: 'id',
    defaultExpandAll: true,
    // 分组模式字段
    groupField: '',
    groupLabels: ''
  }
})

// 树模式选择（parent=父子关系, group=分组模式）
const treeMode = ref('parent')

// 加载状态
const isLoadingConfig = ref(false)

// 从表配置列表
const detailTables = ref<any[]>([])

// 从表配置Tab索引
const activeDetailTabIndex = ref(0)

// 链接类型标签
const linkTypeLabel = computed(() => {
  switch (menuForm.linkType) {
    case 'internal':
      return '路由路径'
    case 'external':
      return '外部链接'
    case 'iframe':
      return '内嵌地址'
    default:
      return '地址'
  }
})

// URL占位符
const urlPlaceholder = computed(() => {
  switch (menuForm.linkType) {
    case 'internal':
      return '例如: /SystemDataPage 或 /system/user'
    case 'external':
      return '例如: https://www.baidu.com (将在新窗口打开)'
    case 'iframe':
      return '例如: https://www.baidu.com 或 /system/user (将在页面内嵌入显示)'
    default:
      return '请输入地址'
  }
})

// 列配置
const columnList = ref<any[]>([])

// 按钮配置
const buttonList = ref<any[]>([])

// 按钮配置对话框（主对话框）
const buttonConfigDialogVisible = ref(false)
const buttonConfigFullscreen = ref(true) // 默认全屏
const buttonConfigType = ref<'sql' | 'api' | 'page' | 'procedure'>('sql')
const currentButtonConfig = ref<any>(null)
const currentDetailTableIndex = ref<number>(-1) // 当前操作的从表索引，-1表示主表
// 标志位：打开按钮配置对话框加载已有配置期间为 true，阻止 formFields 的 watch
// 用自动重新生成的 SQL 覆盖用户手动修改并保存过的 sqlText（见下方 watch）。
const isLoadingButtonConfig = ref(false)

// 存储过程配置相关
const procedureConfigMode = ref<'simple' | 'advanced'>('simple')
const simpleProcedureParams = ref('')

// 弹窗页面的按钮配置对话框（嵌套对话框，独立状态）
const nestedButtonConfigDialogVisible = ref(false)
const nestedButtonConfigFullscreen = ref(true) // 默认全屏
const nestedButtonConfigType = ref<'sql' | 'api' | 'procedure'>('sql')
const nestedProcedureConfigMode = ref<'simple' | 'advanced'>('simple')
const nestedSimpleProcedureParams = ref('')
const nestedButtonConfig = ref<any>(null) // 弹窗页面中正在配置的按钮
const nestedButtonIndex = ref<number>(-1) // 弹窗页面按钮在列表中的索引
const nestedButtonDetailTableIndex = ref<number>(-1) // 标记嵌套对话框是否配置从表按钮，-1表示主表按钮

// 切换按钮配置对话框全屏
const toggleButtonConfigFullscreen = () => {
  buttonConfigFullscreen.value = !buttonConfigFullscreen.value
}

// 关闭按钮配置对话框时重置全屏状态
const handleButtonConfigClose = () => {
  buttonConfigFullscreen.value = true // 关闭后重置为全屏，下次打开默认全屏
}

// 关闭嵌套按钮配置对话框时重置全屏状态和从表索引
const handleNestedButtonConfigClose = () => {
  nestedButtonConfigFullscreen.value = true // 关闭后重置为全屏，下次打开默认全屏
  nestedButtonDetailTableIndex.value = -1 // 重置从表索引
}

// 弹窗页面配置相关
const buttonPageConfigTab = ref('basic')
const buttonPageMasterTab = ref('master') // 主从表/树表页面的主从Tab切换

// 数据映射列表（使用 ref 存储当前编辑的值，避免计算属性的响应式问题）
const dataMappingList = ref<any[]>([])

// 监听 currentButtonConfig 变化，同步 dataMappingList
watch(() => currentButtonConfig.value?.pageConfig?.dataMapping, (newDataMapping) => {
  if (!newDataMapping) {
    dataMappingList.value = []
    return
  }
  try {
    const parsed = JSON.parse(newDataMapping)
    dataMappingList.value = Array.isArray(parsed) ? parsed : []
  } catch {
    dataMappingList.value = []
  }
}, { immediate: true })

// 监听 dataMappingList 变化，同步到 pageConfig.dataMapping（过滤无效映射）
watch(dataMappingList, (newList) => {
  if (currentButtonConfig.value?.pageConfig) {
    // 过滤掉无效的映射（sourceField 和 targetField 都为空的）
    const validMappings = newList.filter(mapping =>
      mapping.sourceField?.trim() || mapping.targetField?.trim()
    )
    currentButtonConfig.value.pageConfig.dataMapping = validMappings.length > 0
      ? JSON.stringify(validMappings)
      : ''
  }
}, { deep: true })

// 添加数据映射
const addDataMapping = () => {
  dataMappingList.value.push({
    sourceField: '',
    targetField: '',
    description: ''
  })
}

// 移除数据映射
const removeDataMapping = (index: number) => {
  dataMappingList.value.splice(index, 1)
}

// ==================== 从表数据映射方法 ====================

// 添加从表数据映射
const addDetailDataMapping = (detailIndex: number) => {
  const detailTable = detailTables.value[detailIndex]
  if (detailTable) {
    if (!detailTable.dataMapping) {
      detailTable.dataMapping = []
    }
    detailTable.dataMapping.push({
      sourceField: '',
      targetField: '',
      description: ''
    })
  }
}

// 移除从表数据映射
const removeDetailDataMapping = (detailIndex: number, mappingIndex: number) => {
  const detailTable = detailTables.value[detailIndex]
  if (detailTable && detailTable.dataMapping) {
    detailTable.dataMapping.splice(mappingIndex, 1)
  }
}

// 清空从表数据映射
const clearDetailDataMapping = (detailIndex: number) => {
  const detailTable = detailTables.value[detailIndex]
  if (detailTable) {
    detailTable.dataMapping = []
  }
}

// 多语言配置对话框
const showI18nDialog = ref(false)

// 表格设置对话框
const showTableSettingsDialog = ref(false)
const tableSettingsTarget = ref<'master' | 'detail' | 'buttonDetail'>('master')
const tableSettingsDetailIndex = ref<number>(-1)
// 主表表格设置（独立存储，不会被从表设置覆盖）
const masterTableSettings = ref<any>({
  enableCheckbox: 0,
  enablePagination: 1,
  defaultPageSize: 10,
  sortField: '',
  sortOrder: 'ASC'
})
// 当前对话框的设置（临时使用，用于对话框显示）
const currentTableSettings = ref<any>({
  enableCheckbox: 0,
  enablePagination: 1,
  defaultPageSize: 10,
  sortField: '',
  sortOrder: 'ASC'
})

// 打开表格设置对话框
const openTableSettingsDialog = (target: 'master' | 'detail', detailIndex?: number) => {
  tableSettingsTarget.value = target
  tableSettingsDetailIndex.value = detailIndex ?? -1

  if (target === 'master') {
    // 主表设置 - 优先使用临时变量中的值（如果已编辑过）
    currentTableSettings.value = { ...masterTableSettings.value }
  } else {
    // 从表设置 - 直接使用从表配置中的值（已存储在 detailTables 中）
    const detailTable = detailTables.value[detailIndex!]
    currentTableSettings.value = {
      enableCheckbox: detailTable.enableCheckbox || 0,
      enablePagination: detailTable.enablePagination ?? 1,
      defaultPageSize: detailTable.defaultPageSize || 10,
      sortField: detailTable.sortField || '',
      sortOrder: detailTable.sortOrder || 'ASC'
    }
  }

  showTableSettingsDialog.value = true
}

// 保存表格设置
const handleSaveTableSettings = (settings: any) => {
  if (tableSettingsTarget.value === 'master' && tableSettingsDetailIndex.value === -3) {
    // 弹窗页面设置 - 保存到弹窗页面配置
    if (currentButtonConfig.value.pageConfig) {
      currentButtonConfig.value.pageConfig.enableCheckbox = settings.enableCheckbox
      currentButtonConfig.value.pageConfig.enablePagination = settings.enablePagination
      currentButtonConfig.value.pageConfig.defaultPageSize = settings.defaultPageSize
      currentButtonConfig.value.pageConfig.sortField = settings.sortField
      currentButtonConfig.value.pageConfig.sortOrder = settings.sortOrder
    }
  } else if (tableSettingsTarget.value === 'buttonDetail') {
    // 弹窗页面从表设置 - 保存到弹窗页面从表配置
    const index = tableSettingsDetailIndex.value
    if (currentButtonConfig.value.pageConfig?.detailTables?.[index]) {
      const detailTable = currentButtonConfig.value.pageConfig.detailTables[index]
      detailTable.enableCheckbox = settings.enableCheckbox
      detailTable.enablePagination = settings.enablePagination
      detailTable.defaultPageSize = settings.defaultPageSize
      detailTable.sortField = settings.sortField
      detailTable.sortOrder = settings.sortOrder
    }
  } else if (tableSettingsTarget.value === 'master') {
    // 主表设置 - 保存到独立的 masterTableSettings
    masterTableSettings.value = { ...settings }
  } else {
    // 从表设置 - 直接更新从表配置
    const index = tableSettingsDetailIndex.value
    if (detailTables.value[index]) {
      // 逐个字段更新，确保响应式
      detailTables.value[index].enableCheckbox = settings.enableCheckbox
      detailTables.value[index].enablePagination = settings.enablePagination
      detailTables.value[index].defaultPageSize = settings.defaultPageSize
      detailTables.value[index].sortField = settings.sortField
      detailTables.value[index].sortOrder = settings.sortOrder
    }
  }
  ElMessage.success('表格设置已保存')
}

// 获取表格设置对话框标题
const getTableSettingsTitle = () => {
  if (tableSettingsTarget.value === 'master' && tableSettingsDetailIndex.value === -3) {
    // 弹窗页面
    return `弹窗配置页面 - 表格设置`
  }
  if (tableSettingsTarget.value === 'buttonDetail') {
    // 弹窗页面从表
    return `${currentButtonConfig.value.pageConfig?.detailTables?.[tableSettingsDetailIndex.value]?.tableLabel || '从表'} - 表格设置`
  }
  if (tableSettingsTarget.value === 'master') {
    return `${menuForm.pageName || '主表'} - 表格设置`
  }
  return `${(detailTables.value as any)[tableSettingsDetailIndex.value]?.tableLabel || '从表'} - 表格设置`
}

// 获取表格设置对话框的列数据
const getTableSettingsColumns = () => {
  if (tableSettingsTarget.value === 'master' && tableSettingsDetailIndex.value === -3) {
    // 弹窗页面
    return currentButtonConfig.value.pageConfig?.columnList || []
  }
  if (tableSettingsTarget.value === 'buttonDetail') {
    // 弹窗页面从表
    return currentButtonConfig.value.pageConfig?.detailTables?.[tableSettingsDetailIndex.value]?.columnList || []
  }
  if (tableSettingsTarget.value === 'master') {
    return columnList
  }
  return (detailTables.value as any)[tableSettingsDetailIndex.value]?.columnList || []
}

// 从表配置（用于多语言对话框）
const detailTablesConfig = computed(() => {
  return detailTables.value.map(dt => ({
    tableLabel: dt.tableLabel,
    columnList: dt.columnList,
    buttonList: dt.buttonList,
    dataMapping: dt.dataMapping,
    tableName: dt.tableName,
    sqlText: dt.sqlText
  }))
})
const editableButtonSql = ref('') // 可编辑的SQL内容
const editableButtonApiUrl = ref('') // API地址
const editableButtonApiMethod = ref('POST') // API请求方式
const editableButtonApiParams = ref('') // API请求参数

// SQL验证结果
const sqlValidationResult = ref<{
  type: 'success' | 'warning' | 'error' | 'info'
  message: string
  details?: string
} | null>(null)

// 嵌套对话框的编辑变量
const editableNestedButtonSql = ref('') // 可编辑的SQL内容（嵌套）
const editableNestedButtonApiUrl = ref('') // API地址（嵌套）
const editableNestedButtonApiMethod = ref('POST') // API请求方式（嵌套）
const editableNestedButtonApiParams = ref('') // API请求参数（嵌套）

// 图标列表
const iconList = [
  { name: 'Menu', label: '菜单' },
  { name: 'Search', label: '搜索' },
  { name: 'Edit', label: '编辑' },
  { name: 'Delete', label: '删除' },
  { name: 'Plus', label: '加号' },
  { name: 'Minus', label: '减号' },
  { name: 'CirclePlus', label: '圆圈加号' },
  { name: 'Female', label: '女性' },
  { name: 'Male', label: '男性' },
  { name: 'Aim', label: '瞄准' },
  { name: 'House', label: '房屋' },
  { name: 'FullScreen', label: '全屏' },
  { name: 'Loading', label: '加载' },
  { name: 'Link', label: '链接' },
  { name: 'Service', label: '服务' },
  { name: 'Pointer', label: '指针' },
  { name: 'Star', label: '星星' },
  { name: 'Notification', label: '通知' },
  { name: 'Connection', label: '连接' },
  { name: 'ChatDotRound', label: '圆点聊天' },
  { name: 'Setting', label: '设置' },
  { name: 'Clock', label: '时钟' },
  { name: 'Position', label: '位置' },
  { name: 'Discount', label: '折扣' },
  { name: 'Odometer', label: '里程表' },
  { name: 'ChatSquare', label: '方形聊天' },
  { name: 'ChatRound', label: '圆形聊天' },
  { name: 'ChatLineRound', label: '圆形聊天线' },
  { name: 'ChatLineSquare', label: '方形聊天线' },
  { name: 'ChatDotSquare', label: '方点聊天' },
  { name: 'View', label: '查看' },
  { name: 'Hide', label: '隐藏' },
  { name: 'Unlock', label: '解锁' },
  { name: 'Lock', label: '锁定' },
  { name: 'RefreshRight', label: '右刷新' },
  { name: 'RefreshLeft', label: '左刷新' },
  { name: 'Refresh', label: '刷新' },
  { name: 'Bell', label: '铃铛' },
  { name: 'MuteNotification', label: '静音通知' },
  { name: 'User', label: '用户' },
  { name: 'Check', label: '检查' },
  { name: 'CircleCheck', label: '圆圈检查' },
  { name: 'Warning', label: '警告' },
  { name: 'CircleClose', label: '圆圈关闭' },
  { name: 'Close', label: '关闭' },
  { name: 'PieChart', label: '饼图' },
  { name: 'More', label: '更多' },
  { name: 'Compass', label: '指南针' },
  { name: 'Filter', label: '筛选' },
  { name: 'Switch', label: '开关' },
  { name: 'Select', label: '选择' },
  { name: 'SemiSelect', label: '半选' },
  { name: 'CloseBold', label: '粗体关闭' },
  { name: 'EditPen', label: '编辑笔' },
  { name: 'Message', label: '消息' },
  { name: 'MessageBox', label: '消息框' },
  { name: 'TurnOff', label: '关闭' },
  { name: 'Finished', label: '完成' },
  { name: 'Crop', label: '裁剪' },
  { name: 'SwitchButton', label: '开关按钮' },
  { name: 'Operation', label: '操作' },
  { name: 'Open', label: '打开' },
  { name: 'Remove', label: '移除' },
  { name: 'ZoomOut', label: '缩小' },
  { name: 'ZoomIn', label: '放大' },
  { name: 'InfoFilled', label: '信息填充' },
  { name: 'CircleCheckFilled', label: '圆圈检查填充' },
  { name: 'SuccessFilled', label: '成功填充' },
  { name: 'WarningFilled', label: '警告填充' },
  { name: 'CircleCloseFilled', label: '圆圈关闭填充' },
  { name: 'QuestionFilled', label: '问题填充' },
  { name: 'WarnTriangleFilled', label: '警告三角填充' },
  { name: 'UserFilled', label: '用户填充' },
  { name: 'MoreFilled', label: '更多填充' },
  { name: 'Tools', label: '工具' },
  { name: 'HomeFilled', label: '首页填充' },
  { name: 'UploadFilled', label: '上传填充' },
  { name: 'Avatar', label: '头像' },
  { name: 'HelpFilled', label: '帮助填充' },
  { name: 'Share', label: '分享' },
  { name: 'StarFilled', label: '星星填充' },
  { name: 'Comment', label: '评论' },
  { name: 'Histogram', label: '柱状图' },
  { name: 'Grid', label: '网格' },
  { name: 'Promotion', label: '促销' },
  { name: 'DeleteFilled', label: '删除填充' },
  { name: 'RemoveFilled', label: '移除填充' },
  { name: 'CirclePlusFilled', label: '圆圈加号填充' },
  { name: 'ArrowLeft', label: '左箭头' },
  { name: 'ArrowUp', label: '上箭头' },
  { name: 'ArrowRight', label: '右箭头' },
  { name: 'ArrowDown', label: '下箭头' },
  { name: 'ArrowLeftBold', label: '粗体左箭头' },
  { name: 'ArrowUpBold', label: '粗体上箭头' },
  { name: 'ArrowRightBold', label: '粗体右箭头' },
  { name: 'ArrowDownBold', label: '粗体下箭头' },
  { name: 'DArrowRight', label: '双右箭头' },
  { name: 'DArrowLeft', label: '双左箭头' },
  { name: 'Download', label: '下载' },
  { name: 'Upload', label: '上传' },
  { name: 'Top', label: '顶部' },
  { name: 'Bottom', label: '底部' },
  { name: 'Back', label: '返回' },
  { name: 'Right', label: '右' },
  { name: 'TopRight', label: '右上' },
  { name: 'TopLeft', label: '左上' },
  { name: 'BottomRight', label: '右下' },
  { name: 'BottomLeft', label: '左下' },
  { name: 'Sort', label: '排序' },
  { name: 'SortUp', label: '升序' },
  { name: 'SortDown', label: '降序' },
  { name: 'Rank', label: '排名' },
  { name: 'CaretLeft', label: '左三角' },
  { name: 'CaretTop', label: '上三角' },
  { name: 'CaretRight', label: '右三角' },
  { name: 'CaretBottom', label: '下三角' },
  { name: 'DCaret', label: '双三角' },
  { name: 'Expand', label: '展开' },
  { name: 'Fold', label: '折叠' },
  { name: 'DocumentAdd', label: '添加文档' },
  { name: 'Notebook', label: '笔记本' },
  { name: 'Tickets', label: '票券' },
  { name: 'Memo', label: '备忘录' },
  { name: 'Collection', label: '收藏' },
  { name: 'Postcard', label: '明信片' },
  { name: 'ScaleToOriginal', label: '缩放到原始' },
  { name: 'SetUp', label: '设置' },
  { name: 'DocumentDelete', label: '删除文档' },
  { name: 'DocumentChecked', label: '文档检查' },
  { name: 'DataBoard', label: '数据板' },
  { name: 'DataAnalysis', label: '数据分析' },
  { name: 'CopyDocument', label: '复制文档' },
  { name: 'FolderChecked', label: '文件夹检查' },
  { name: 'Files', label: '文件' },
  { name: 'Folder', label: '文件夹' },
  { name: 'FolderDelete', label: '删除文件夹' },
  { name: 'FolderRemove', label: '移除文件夹' },
  { name: 'FolderOpened', label: '打开文件夹' },
  { name: 'DocumentCopy', label: '复制文档' },
  { name: 'DocumentRemove', label: '移除文档' },
  { name: 'FolderAdd', label: '添加文件夹' },
  { name: 'FirstAidKit', label: '急救箱' },
  { name: 'Reading', label: '阅读' },
  { name: 'DataLine', label: '数据线' },
  { name: 'Management', label: '管理' },
  { name: 'Checked', label: '已检查' },
  { name: 'Ticket', label: '票' },
  { name: 'Failed', label: '失败' },
  { name: 'TrendCharts', label: '趋势图' },
  { name: 'List', label: '列表' },
  { name: 'Microphone', label: '麦克风' },
  { name: 'Mute', label: '静音' },
  { name: 'Mic', label: '麦克风' },
  { name: 'VideoPause', label: '视频暂停' },
  { name: 'VideoCamera', label: '摄像机' },
  { name: 'VideoPlay', label: '视频播放' },
  { name: 'Headset', label: '耳机' },
  { name: 'Monitor', label: '显示器' },
  { name: 'Film', label: '胶片' },
  { name: 'Camera', label: '相机' },
  { name: 'Picture', label: '图片' },
  { name: 'PictureRounded', label: '圆角图片' },
  { name: 'Iphone', label: '苹果手机' },
  { name: 'Cellphone', label: '手机' },
  { name: 'VideoCameraFilled', label: '摄像机填充' },
  { name: 'PictureFilled', label: '图片填充' },
  { name: 'Platform', label: '平台' },
  { name: 'CameraFilled', label: '相机填充' },
  { name: 'BellFilled', label: '铃铛填充' },
  { name: 'Location', label: '位置' },
  { name: 'LocationInformation', label: '位置信息' },
  { name: 'DeleteLocation', label: '删除位置' },
  { name: 'Coordinate', label: '坐标' },
  { name: 'Bicycle', label: '自行车' },
  { name: 'OfficeBuilding', label: '办公楼' },
  { name: 'School', label: '学校' },
  { name: 'Guide', label: '指南' },
  { name: 'AddLocation', label: '添加位置' },
  { name: 'MapLocation', label: '地图位置' },
  { name: 'Place', label: '地点' },
  { name: 'LocationFilled', label: '位置填充' },
  { name: 'Van', label: '货车' },
  { name: 'Watermelon', label: '西瓜' },
  { name: 'Pear', label: '梨' },
  { name: 'NoSmoking', label: '禁止吸烟' },
  { name: 'Smoking', label: '吸烟' },
  { name: 'Mug', label: '杯子' },
  { name: 'GobletSquareFull', label: '方杯满' },
  { name: 'GobletFull', label: '杯满' },
  { name: 'KnifeFork', label: '刀叉' },
  { name: 'Sugar', label: '糖' },
  { name: 'Bowl', label: '碗' },
  { name: 'MilkTea', label: '奶茶' },
  { name: 'Lollipop', label: '棒棒糖' },
  { name: 'Coffee', label: '咖啡' },
  { name: 'Chicken', label: '鸡' },
  { name: 'Dish', label: '盘子' },
  { name: 'IceTea', label: '冰茶' },
  { name: 'ColdDrink', label: '冷饮' },
  { name: 'CoffeeCup', label: '咖啡杯' },
  { name: 'DishDot', label: '点盘' },
  { name: 'IceDrink', label: '冰饮' },
  { name: 'IceCream', label: '冰淇淋' },
  { name: 'Dessert', label: '甜点' },
  { name: 'IceCreamSquare', label: '方冰淇淋' },
  { name: 'ForkSpoon', label: '叉勺' },
  { name: 'IceCreamRound', label: '圆冰淇淋' },
  { name: 'HotWater', label: '热水' },
  { name: 'Grape', label: '葡萄' },
  { name: 'Fries', label: '薯条' },
  { name: 'Apple', label: '苹果' },
  { name: 'Burger', label: '汉堡' },
  { name: 'Goblet', label: '酒杯' },
  { name: 'GobletSquare', label: '方酒杯' },
  { name: 'Orange', label: '橙子' },
  { name: 'Cherry', label: '樱桃' },
  { name: 'Printer', label: '打印机' },
  { name: 'Calendar', label: '日历' },
  { name: 'CreditCard', label: '信用卡' },
  { name: 'Box', label: '盒子' },
  { name: 'Money', label: '钱' },
  { name: 'Refrigerator', label: '冰箱' },
  { name: 'Cpu', label: 'CPU' },
  { name: 'Football', label: '足球' },
  { name: 'Brush', label: '刷子' },
  { name: 'Suitcase', label: '手提箱' },
  { name: 'SuitcaseLine', label: '手提箱线' },
  { name: 'Umbrella', label: '伞' },
  { name: 'AlarmClock', label: '闹钟' },
  { name: 'Medal', label: '奖牌' },
  { name: 'GoldMedal', label: '金牌' },
  { name: 'Present', label: '礼物' },
  { name: 'Mouse', label: '鼠标' },
  { name: 'Watch', label: '手表' },
  { name: 'QuartzWatch', label: '石英表' },
  { name: 'Magnet', label: '磁铁' },
  { name: 'Help', label: '帮助' },
  { name: 'Soccer', label: '英式足球' },
  { name: 'ToiletPaper', label: '卫生纸' },
  { name: 'ReadingLamp', label: '阅读灯' },
  { name: 'Paperclip', label: '回形针' },
  { name: 'MagicStick', label: '魔杖' },
  { name: 'Basketball', label: '篮球' },
  { name: 'Baseball', label: '棒球' },
  { name: 'Coin', label: '硬币' },
  { name: 'Goods', label: '商品' },
  { name: 'Sell', label: '出售' },
  { name: 'SoldOut', label: '售完' },
  { name: 'Key', label: '钥匙' },
  { name: 'ShoppingCart', label: '购物车' },
  { name: 'ShoppingCartFull', label: '购物车满' },
  { name: 'ShoppingTrolley', label: '购物手推车' },
  { name: 'Phone', label: '电话' },
  { name: 'Scissor', label: '剪刀' },
  { name: 'Handbag', label: '手提包' },
  { name: 'ShoppingBag', label: '购物袋' },
  { name: 'Trophy', label: '奖杯' },
  { name: 'TrophyBase', label: '奖杯基座' },
  { name: 'Stopwatch', label: '秒表' },
  { name: 'Timer', label: '计时器' },
  { name: 'CollectionTag', label: '收藏标签' },
  { name: 'TakeawayBox', label: '外卖盒' },
  { name: 'PriceTag', label: '价格标签' },
  { name: 'Wallet', label: '钱包' },
  { name: 'Opportunity', label: '机会' },
  { name: 'PhoneFilled', label: '电话填充' },
  { name: 'WalletFilled', label: '钱包填充' },
  { name: 'GoodsFilled', label: '商品填充' },
  { name: 'Flag', label: '旗帜' },
  { name: 'BrushFilled', label: '刷子填充' },
  { name: 'Briefcase', label: '公文包' },
  { name: 'Stamp', label: '邮票' },
  { name: 'Sunrise', label: '日出' },
  { name: 'Sunny', label: '晴天' },
  { name: 'Ship', label: '船' },
  { name: 'MostlyCloudy', label: '多云' },
  { name: 'PartlyCloudy', label: '部分多云' },
  { name: 'Sunset', label: '日落' },
  { name: 'Drizzling', label: '毛毛雨' },
  { name: 'Pouring', label: '倾盆大雨' },
  { name: 'Cloudy', label: '阴天' },
  { name: 'Moon', label: '月亮' },
  { name: 'MoonNight', label: '月夜' },
  { name: 'Lightning', label: '闪电' },
  { name: 'ChromeFilled', label: 'Chrome填充' },
  { name: 'Eleme', label: '饿了么' },
  { name: 'ElemeFilled', label: '饿了么填充' },
  { name: 'ElementPlus', label: 'Element Plus' },
  { name: 'Shop', label: '商店' },
  { name: 'SwitchFilled', label: '切换填充' },
  { name: 'WindPower', label: '风力' }
];

// 表单验证规则
const menuFormRules: FormRules = {
  pageName: [
    { required: true, message: '请输入中文名称', trigger: 'blur' }
  ],
  typeCode: [
    { required: true, message: '请选择类型', trigger: 'change' }
  ]
}

// 获取菜单树
const getMenuTree = async () => {
  try {
    const res = await menuApi.getAllMenuTree()
    menuTreeData.value = res.data || res
  } catch (error) {
    ElMessage.error('获取菜单树失败')
  }
}

// 节点点击事件
const handleNodeClick = (data: Menu) => {
  selectedMenu.value = data
  showAddForm.value = false

  // 显示加载状态
  isLoadingConfig.value = true

  // 使用 setTimeout 让 UI 先渲染骨架屏
  setTimeout(() => {
    // 填充表单
    Object.assign(menuForm, {
      id: data.id,
      parentId: data.parentId,
      pageName: data.pageName || '',
      icon: data.icon || '',
      typeCode: data.typeCode,
      menuPositionCode: data.menuPositionCode || 'MenuPosition_Sidebar',
      sortNumber: data.sortNumber || 0,
      linkType: (data as any).linkType || 'internal' as 'internal' | 'external' | 'iframe',
      url: data.url || '',
      sqlText: data.sqlText || '',
      configJson: data.configJson || '',
      i18nJson: (data as any).i18nJson || '',
      tableName: (data as any).tableName || '',
      pageType: (data as any).pageType || 'simple' as 'simple' | 'master_detail' | 'directory' | 'tree_table',
      status: (data as any).status ?? 1
    })

    // 解析列配置
    parseColumnConfig(data.configJson)

    // 隐藏加载状态
    isLoadingConfig.value = false
  }, 50) // 50ms 延迟，让骨架屏先显示
}

// 解析列配置和按钮配置
const parseColumnConfig = (configJson: string | undefined) => {
  // 如果是菜单目录，不解析配置
  if (menuForm.pageType === 'directory') {
    columnList.value = []
    buttonList.value = []
    detailTables.value = []
    masterTableSettings.value = {
      enableCheckbox: 0,
      enablePagination: 1,
      defaultPageSize: 10,
      sortField: '',
      sortOrder: 'ASC'
    }
    return
  }

  if (!configJson) {
    columnList.value = []
    buttonList.value = []
    detailTables.value = []
    return
  }

  try {
    const config = JSON.parse(configJson)
    const columns = config.columnList || []

    columnList.value = columns.map((col: any) => ({
      ...col
    }))

    // 解析主表树配置（树表关联页面）
    if (config.treeConfig) {
      menuForm.treeConfig = {
        ...menuForm.treeConfig,
        ...config.treeConfig
      }
      // 根据 treeConfig 推断 treeMode
      // 如果有 groupField，则是分组模式；否则是父子关系模式
      if (config.treeConfig.groupField) {
        treeMode.value = 'group'
      } else {
        treeMode.value = 'parent'
      }
    } else {
      // 没有 treeConfig 时，重置为默认值
      treeMode.value = 'parent'
    }

    // 解析主表表格设置
    if (config.enableCheckbox !== undefined || config.enablePagination !== undefined) {
      masterTableSettings.value = {
        enableCheckbox: config.enableCheckbox ?? 0,
        enablePagination: config.enablePagination ?? 1,
        defaultPageSize: config.defaultPageSize || 10,
        sortField: config.sortField || '',
        sortOrder: config.sortOrder || 'ASC'
      }
    }

    // 解析按钮配置
    const buttons = config.buttonList || []
    buttonList.value = buttons.map((btn: any) => ({
      id: btn.id || undefined,
      buttonCode: btn.buttonCode || '',
      buttonName: btn.buttonName || '',
      icon: btn.icon || '',
      typeCode: btn.typeCode || '',
      menuPositionCode: btn.menuPositionCode || undefined,
      sortNumber: btn.sortNumber || 0,
      pageType: btn.pageType || '',
      pageValue: btn.pageValue || '',
      sqlText: btn.sqlText || '',
      apiUrl: btn.apiUrl || '',
      apiMethod: btn.apiMethod || '',
      apiParams: btn.apiParams || '',
      pageConfig: btn.pageConfig || undefined,
      // 读取保存的配置类型，如果没有则默认为sql
      buttonConfigType: btn.buttonConfigType || 'sql',
      // 存储过程配置字段
      procedureName: btn.procedureName || '',
      procedureParams: btn.procedureParams || '[]',
      procedureReturnType: btn.procedureReturnType || 'resultSet',
      // 表单字段配置
      formFields: btn.formFields || '',
      // 自定义操作按钮配置字段
      showForm: btn.showForm !== undefined ? btn.showForm : false,
      selectionMode: btn.selectionMode !== undefined ? btn.selectionMode : 'none',
      formDialogTitle: btn.formDialogTitle || '',
      formSubmitText: btn.formSubmitText || '',
      // 按钮颜色
      colorType: btn.colorType || ''
    }))

    // 解析从表配置
    const detailTablesConfig = config.detailTables || []
    detailTables.value = detailTablesConfig.map((table: any) => {
      const detailTable: any = {
        tableLabel: table.tableLabel || '',
        tableName: table.tableName || '',
        masterKey: table.masterKey || '',
        foreignKey: table.foreignKey || '',
        sqlText: table.sqlText || '',
        activeTab: 'info',
        columnList: [],
        buttonList: [],
        // 数据映射配置
        dataMapping: table.dataMapping || [],
        // 从表表格设置
        enableCheckbox: table.enableCheckbox,
        enablePagination: table.enablePagination,
        defaultPageSize: table.defaultPageSize,
        sortField: table.sortField,
        sortOrder: table.sortOrder,
        // 树形配置（用于树表关联页面的第一个从表）
        treeConfig: table.treeConfig || {
          parentField: 'parent_id',
          labelField: 'name',
          valueField: 'id',
          showIcon: false,
          iconField: 'icon',
          defaultExpandAll: true
        },
        // 关联字段（用于树表关联页面的第二个从表或主从表页面）
        linkField: table.linkField || ''
      }

      // 解析从表列配置
      if (table.columnList && table.columnList.length > 0) {
        detailTable.columnList = table.columnList.map((col: any) => ({
          ...col
        }))
      }

      // 解析从表按钮配置
      if (table.buttonList && table.buttonList.length > 0) {
        detailTable.buttonList = table.buttonList.map((btn: any) => ({
          id: btn.id || undefined,
          buttonCode: btn.buttonCode || '',
          buttonName: btn.buttonName || '',
          icon: btn.icon || '',
          typeCode: btn.typeCode || '',
          menuPositionCode: btn.menuPositionCode || undefined,
          sortNumber: btn.sortNumber || 0,
          pageType: btn.pageType || '',
          pageValue: btn.pageValue || '',
          sqlText: btn.sqlText || '',
          apiUrl: btn.apiUrl || '',
          apiMethod: btn.apiMethod || '',
          apiParams: btn.apiParams || '',
          pageConfig: btn.pageConfig || undefined,
          // 读取保存的配置类型，如果没有则推断
          buttonConfigType: btn.buttonConfigType || 'sql',
          // 存储过程配置字段
          procedureName: btn.procedureName || '',
          procedureParams: btn.procedureParams || '[]',
          procedureReturnType: btn.procedureReturnType || 'resultSet',
          // 表单字段配置
          formFields: btn.formFields || '',
          // 自定义操作按钮配置字段
          showForm: btn.showForm !== undefined ? btn.showForm : false,
          selectionMode: btn.selectionMode !== undefined ? btn.selectionMode : 'none',
          formDialogTitle: btn.formDialogTitle || '',
          formSubmitText: btn.formSubmitText || '',
          // 按钮颜色
          colorType: btn.colorType || ''
        }))
      }

      return detailTable
    })
  } catch (error) {
    columnList.value = []
    buttonList.value = []
    detailTables.value = []
  }
}

// 下拉菜单操作处理
const handleMenuCommand = (command: string, menu: Menu) => {
  switch (command) {
    case 'add':
      handleAddMenu(menu)
      break
    case 'copy':
      handleCopyMenu(menu)
      break
    case 'delete':
      handleDeleteMenu(menu)
      break
  }
}

// 下拉菜单显示状态变化
const handleDropdownVisibleChange = (visible: boolean, menu: Menu) => {
  if (visible) {
    currentNode.value = menu
  } else if (currentNode.value?.id === menu.id) {
    currentNode.value = null
  }
}

// 右键菜单处理
const handleNodeContextMenu = (event: MouseEvent, data: any) => {
  event.preventDefault()
  event.stopPropagation()

  currentNode.value = data

  // 创建自定义右键菜单
  const contextMenu = document.createElement('div')
  contextMenu.className = 'tree-context-menu'
  contextMenu.style.left = `${event.clientX}px`
  contextMenu.style.top = `${event.clientY}px`

  const menuItems = [
    { icon: 'Plus', text: '添加子菜单', command: 'add' },
    { icon: 'DocumentCopy', text: '复制菜单', command: 'copy' },
    { icon: 'Edit', text: '编辑菜单', command: 'edit' },
    { icon: 'Delete', text: '删除菜单', command: 'delete' }
  ]

  menuItems.forEach(item => {
    const menuItem = document.createElement('div')
    menuItem.className = 'context-menu-item'
    menuItem.innerHTML = `
      <span class="context-menu-icon"><i class="el-icon-${item.icon.toLowerCase()}"></i></span>
      <span>${item.text}</span>
    `
    menuItem.onclick = () => {
      handleMenuCommand(item.command, data)
      document.body.removeChild(contextMenu)
    }
    contextMenu.appendChild(menuItem)
  })

  document.body.appendChild(contextMenu)

  // 点击其他地方关闭菜单
  const closeMenu = () => {
    document.body.removeChild(contextMenu)
    document.removeEventListener('click', closeMenu)
    currentNode.value = null
  }

  setTimeout(() => {
    document.addEventListener('click', closeMenu)
  }, 0)
}

// 添加根菜单
const handleAddRootMenu = () => {
  selectedMenu.value = null
  showAddForm.value = true
  resetForm()
  // 根菜单默认为菜单目录类型
  menuForm.pageType = 'directory'
}

// 添加子菜单
const handleAddMenu = (parentMenu: Menu) => {
  selectedMenu.value = null
  showAddForm.value = true
  resetForm()
  menuForm.parentId = parentMenu.id
}

// 删除菜单
const handleDeleteMenu = async (menu: Menu) => {
  try {
    await ElMessageBox.confirm(`确定要删除菜单"${menu.pageName}"吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await menuApi.deleteMenu(menu.id!)
    ElMessage.success('删除成功')
    await getMenuTree()

    if (selectedMenu.value?.id === menu.id) {
      selectedMenu.value = null
      showAddForm.value = false
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 复制菜单
const handleCopyMenu = async (menu: Menu) => {
  try {
    await ElMessageBox.confirm(`确定要复制菜单"${menu.pageName}"吗？复制后将自动添加"(副本)"标识，且默认禁用状态。`, '复制确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const loading = ElLoading.service({ fullscreen: true, text: '正在复制...' })
    try {
      await menuApi.copyMenu(menu.id!)
      ElMessage.success('复制成功')
      await getMenuTree()
    } finally {
      loading.close()
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('复制失败')
    }
  }
}

// 打开历史记录对话框
const openArchiveDialog = async () => {
  if (!menuForm.id) {
    ElMessage.warning('请先选择菜单')
    return
  }

  try {
    const loading = ElLoading.service({ fullscreen: true, text: '加载中...' })
    try {
      const data = await menuApi.getMenuArchiveList(menuForm.id) as any
      archiveList.value = data || []
      archiveDialogVisible.value = true
    } finally {
      loading.close()
    }
  } catch (error) {
    ElMessage.error('加载历史记录失败')
  }
}

// 查看历史详情
const handleViewArchive = (archive: MenuArchive) => {
  currentArchive.value = archive
  archiveDetailDialogVisible.value = true
}

// 回滚配置
const handleRollback = async (archive: MenuArchive) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入回滚原因（可选）', '确认回滚', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPattern: /^.{0,200}$/,
      inputErrorMessage: '原因长度不能超过200字符'
    })

    const loading = ElLoading.service({ fullscreen: true, text: '回滚中...' })
    try {
      await menuApi.rollbackMenuConfig({
        archiveId: archive.id,
        changeDescription: value || '手动回滚'
      })

      ElMessage.success('回滚成功')
      archiveDialogVisible.value = false
      await getMenuTree()

      if (selectedMenu.value) {
        await handleNodeClick(selectedMenu.value)
      }
    } finally {
      loading.close()
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('回滚失败')
    }
  }
}

const handleRollbackFromDetail = async () => {
  if (!currentArchive.value) return
  archiveDetailDialogVisible.value = false
  await handleRollback(currentArchive.value)
}

const formatDateTime = (dateTime: string | undefined) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

const formatJson = (jsonString: string | undefined) => {
  if (!jsonString) return ''
  try {
    return JSON.stringify(JSON.parse(jsonString), null, 2)
  } catch {
    return jsonString
  }
}

// ========== 工具函数 ==========

/**
 * 通用对象清理函数
 * 过滤 Vue 内部属性和废弃的业务字段，只保留有效的业务字段
 * 递归处理嵌套对象和数组
 */
const cleanObject = (obj: any): any => {
  if (!obj || typeof obj !== 'object') return obj

  const cleaned: any = Array.isArray(obj) ? [] : {}

  // Vue 内部属性黑名单
  const vueInternalKeys = [
    '__ob__', '_proxy', '_computedWatchers', '_watchers',
    'dep', '__v_raw', '__v_skip', '__v_isReadonly',
    '__v_isRef', '__v_isShallow'
  ]

  // 废弃的业务字段黑名单
  const deprecatedKeys = [
    'showInAdd',    // 已废弃，使用 isReadonly 和 isHidden 代替
    'showInEdit',   // 已废弃，使用 isReadonly 和 isHidden 代替
    'hiddenInForm'  // 已废弃，使用 isHidden 代替
  ]

  Object.keys(obj).forEach(key => {
    // 跳过 Vue 内部属性
    if (vueInternalKeys.some(vueKey => key.startsWith(vueKey))) {
      return
    }

    // 跳过废弃的业务字段
    if (deprecatedKeys.includes(key)) {
      return
    }

    const value = obj[key]

    // 递归处理嵌套对象和数组
    if (Array.isArray(value)) {
      cleaned[key] = value.map(item => cleanObject(item))
    } else if (value && typeof value === 'object' && !(value instanceof Date)) {
      cleaned[key] = cleanObject(value)
    } else {
      cleaned[key] = value
    }
  })

  return cleaned
}

// 保存菜单
const handleSaveMenu = async () => {
  if (!menuFormRef.value) return

  try {
    await menuFormRef.value.validate()

    // 检查主表按钮编码是否重复
    if (buttonList.value.length > 0) {
      const buttonCodeSet = new Set<string>()
      for (let i = 0; i < buttonList.value.length; i++) {
        const code = buttonList.value[i].buttonCode
        if (code) {
          if (buttonCodeSet.has(code)) {
            ElMessage.error(`主表按钮编码 "${code}" 重复，请修改后保存`)
            return
          }
          buttonCodeSet.add(code)
        }
      }
    }

    // 检查从表按钮编码是否重复
    if (detailTables.value.length > 0) {
      for (let tableIndex = 0; tableIndex < detailTables.value.length; tableIndex++) {
        const table = detailTables.value[tableIndex]
        if (table.buttonList && table.buttonList.length > 0) {
          const buttonCodeSet = new Set<string>()
          for (let btnIndex = 0; btnIndex < table.buttonList.length; btnIndex++) {
            const code = table.buttonList[btnIndex].buttonCode
            if (code) {
              if (buttonCodeSet.has(code)) {
                ElMessage.error(`从表 "${table.tableLabel || table.tableName}" 的按钮编码 "${code}" 重复，请修改后保存`)
                return
              }
              buttonCodeSet.add(code)
            }
          }
        }
      }
    }

    // 如果是菜单目录，保持原有 configJson 不变（避免误操作丢失配置）
    if (menuForm.pageType === 'directory') {
      // 不修改 configJson，保持原值
    } else {
      // 保存列配置和按钮配置到JSON
      const configToSave: any = {}

      // 树表关联页面：保存主表的树配置
      if (menuForm.pageType === 'tree_table') {
        // 根据 treeMode 构建正确的 treeConfig
        const treeConfigToSave: any = {
          labelField: menuForm.treeConfig.labelField,
          valueField: menuForm.treeConfig.valueField,
          defaultExpandAll: menuForm.treeConfig.defaultExpandAll
        }

        if (treeMode.value === 'parent') {
          // 父子关系模式：使用 parentField
          treeConfigToSave.parentField = menuForm.treeConfig.parentField
        } else {
          // 分组模式：使用 groupField 和 groupLabels
          treeConfigToSave.groupField = menuForm.treeConfig.groupField
          treeConfigToSave.groupLabels = menuForm.treeConfig.groupLabels
        }

        configToSave.treeConfig = treeConfigToSave
      }

      // 保存主表表格设置
      if (masterTableSettings.value) {
        configToSave.enableCheckbox = masterTableSettings.value.enableCheckbox
        configToSave.enablePagination = masterTableSettings.value.enablePagination
        configToSave.defaultPageSize = masterTableSettings.value.defaultPageSize
        if (masterTableSettings.value.sortField) {
          configToSave.sortField = masterTableSettings.value.sortField
          configToSave.sortOrder = masterTableSettings.value.sortOrder
        }
      }

      if (columnList.value.length > 0) {
        // 使用通用清理函数，自动过滤 Vue 内部属性
        configToSave.columnList = columnList.value.map(col => cleanObject(col))
      }

      if (buttonList.value.length > 0) {
        // 深拷贝按钮配置，确保 pageConfig.dataMapping 被正确序列化
        configToSave.buttonList = buttonList.value.map(btn => {
          // 调试日志：输出按钮配置
          const button: any = {
            id: btn.id || undefined,
            buttonCode: btn.buttonCode || '',
            buttonName: btn.buttonName || '',
            icon: btn.icon || '',
            typeCode: btn.typeCode || '',
            menuPositionCode: btn.menuPositionCode || undefined,
            sortNumber: btn.sortNumber || 0,
            pageType: btn.pageType || '',
            pageValue: btn.pageValue || '',
            sqlText: btn.sqlText || '',
            apiUrl: btn.apiUrl || '',
            apiMethod: btn.apiMethod || '',
            apiParams: btn.apiParams || '',
            buttonConfigType: btn.buttonConfigType || 'sql',
            // 存储过程配置字段
            procedureName: btn.procedureName || undefined,
            procedureParams: btn.procedureParams ? JSON.stringify(JSON.parse(btn.procedureParams)) : undefined,
            procedureReturnType: btn.procedureReturnType || undefined,
            // 表单字段配置
            formFields: btn.formFields ? JSON.stringify(JSON.parse(btn.formFields)) : undefined,
            // 自定义操作按钮配置字段
            showForm: btn.showForm !== undefined ? btn.showForm : undefined,
            selectionMode: btn.selectionMode !== undefined ? btn.selectionMode : undefined,
            formDialogTitle: btn.formDialogTitle || undefined,
            formSubmitText: btn.formSubmitText || undefined,
            // 按钮颜色
            colorType: btn.colorType || ''
          }
          // 确保 pageConfig 被正确复制，特别是 dataMapping、pageType、detailTables 等字段
          if (btn.pageConfig) {
            // 使用深拷贝确保 detailTables 等嵌套对象被正确复制
            button.pageConfig = JSON.parse(JSON.stringify(btn.pageConfig))
            // 删除内部使用的 _configType 标记
            delete button.pageConfig._configType

            // 使用通用清理函数，自动过滤 Vue 内部属性
            if (button.pageConfig.columnList && Array.isArray(button.pageConfig.columnList)) {
              button.pageConfig.columnList = button.pageConfig.columnList.map(col => cleanObject(col))
            }

            // 清理弹窗页面从表列配置
            if (button.pageConfig.detailTables && Array.isArray(button.pageConfig.detailTables)) {
              button.pageConfig.detailTables = button.pageConfig.detailTables.map((dt: any) => {
                if (dt.columnList && Array.isArray(dt.columnList)) {
                  dt.columnList = dt.columnList.map(col => cleanObject(col))
                }
                return dt
              })
            }

            // 处理 dataMapping：过滤无效映射
            if (btn.pageConfig.dataMapping && btn.pageConfig.dataMapping.trim()) {
              try {
                const mappings = JSON.parse(btn.pageConfig.dataMapping)
                                
                // 过滤掉 sourceField 和 targetField 都为空的映射
                const validMappings = mappings.filter((m: any) =>
                  (m.sourceField && m.sourceField.trim()) ||
                  (m.targetField && m.targetField.trim())
                )

                
                if (validMappings.length > 0) {
                  button.pageConfig.dataMapping = JSON.stringify(validMappings)
                                  } else {
                  button.pageConfig.dataMapping = undefined
                                  }
              } catch (e) {
                console.error('解析 dataMapping 失败:', e, btn.pageConfig.dataMapping)
                button.pageConfig.dataMapping = undefined
              }
            } else {
              button.pageConfig.dataMapping = undefined
            }

            // 确保 pageType、detailTables、treeConfig 等字段被正确保存
            console.log(`主表按钮 ${btn.buttonCode} 的 pageConfig.pageType:`, button.pageConfig.pageType)
            console.log(`主表按钮 ${btn.buttonCode} 的 pageConfig.detailTables:`, button.pageConfig.detailTables)
            console.log(`主表按钮 ${btn.buttonCode} 的 pageConfig.treeConfig:`, button.pageConfig.treeConfig)
          }
          return button
        })
      }

      // 保存从表配置
      if (detailTables.value.length > 0) {
        configToSave.detailTables = detailTables.value.map((table, _index) => {
          // 调试：输出 dataMapping
          
          const detailTable: any = {
            tableLabel: table.tableLabel,
            tableName: table.tableName,
            masterKey: table.masterKey,
            foreignKey: table.foreignKey,
            sqlText: table.sqlText || '',
            // 使用通用清理函数，自动过滤 Vue 内部属性
            columnList: (table.columnList || []).map(col => cleanObject(col)),
            // 保存 dataMapping 配置 - 使用 JSON 序列化确保 Proxy 被正确处理
            dataMapping: table.dataMapping && table.dataMapping.length > 0
              ? (Array.isArray(table.dataMapping) ? [...table.dataMapping] : JSON.parse(JSON.stringify(table.dataMapping)))
              : undefined,
            // 深拷贝按钮配置，确保 pageConfig.dataMapping 被正确序列化
            buttonList: (table.buttonList || []).map((btn: any) => {
              // 调试日志：输出从表按钮配置
              const button: any = {
                id: btn.id || undefined,
                buttonCode: btn.buttonCode || '',
                buttonName: btn.buttonName || '',
                icon: btn.icon || '',
                typeCode: btn.typeCode || '',
                menuPositionCode: btn.menuPositionCode || undefined,
                sortNumber: btn.sortNumber || 0,
                pageType: btn.pageType || '',
                pageValue: btn.pageValue || '',
                sqlText: btn.sqlText || '',
                apiUrl: btn.apiUrl || '',
                apiMethod: btn.apiMethod || '',
                apiParams: btn.apiParams || '',
                buttonConfigType: btn.buttonConfigType || 'sql',
                // 存储过程配置字段
                procedureName: btn.procedureName || undefined,
                procedureParams: btn.procedureParams ? JSON.stringify(JSON.parse(btn.procedureParams)) : undefined,
                procedureReturnType: btn.procedureReturnType || undefined,
                // 表单字段配置
                formFields: btn.formFields ? JSON.stringify(JSON.parse(btn.formFields)) : undefined,
                // 自定义操作按钮配置字段
                showForm: btn.showForm !== undefined ? btn.showForm : undefined,
                selectionMode: btn.selectionMode !== undefined ? btn.selectionMode : undefined,
                formDialogTitle: btn.formDialogTitle || undefined,
                formSubmitText: btn.formSubmitText || undefined,
                // 按钮颜色
                colorType: btn.colorType || ''
              }
              // 确保 pageConfig 被正确复制，特别是 dataMapping 字段和 detailTables
              if (btn.pageConfig) {

                // 使用深拷贝确保 detailTables 等嵌套对象被正确复制
                button.pageConfig = JSON.parse(JSON.stringify(btn.pageConfig))

                // 删除内部使用的 _configType 标记
                delete button.pageConfig._configType

                // 使用通用清理函数，自动过滤 Vue 内部属性
                if (button.pageConfig.columnList && Array.isArray(button.pageConfig.columnList)) {
                  button.pageConfig.columnList = button.pageConfig.columnList.map(col => cleanObject(col))
                }

                // 清理弹窗页面从表列配置
                if (button.pageConfig.detailTables && Array.isArray(button.pageConfig.detailTables)) {
                  button.pageConfig.detailTables = button.pageConfig.detailTables.map((dt: any) => {
                    if (dt.columnList && Array.isArray(dt.columnList)) {
                      dt.columnList = dt.columnList.map(col => cleanObject(col))
                    }
                    return dt
                  })
                }

                // 处理 dataMapping：过滤无效映射
                if (btn.pageConfig.dataMapping && btn.pageConfig.dataMapping.trim()) {
                  try {
                    const mappings = JSON.parse(btn.pageConfig.dataMapping)
                    
                    // 过滤掉 sourceField 和 targetField 都为空的映射
                    const validMappings = mappings.filter((m: any) =>
                      (m.sourceField && m.sourceField.trim()) ||
                      (m.targetField && m.targetField.trim())
                    )

                    
                    if (validMappings.length > 0) {
                      button.pageConfig.dataMapping = JSON.stringify(validMappings)
                                          } else {
                      button.pageConfig.dataMapping = undefined
                                          }
                  } catch (e) {
                    console.error('解析 dataMapping 失败:', e, btn.pageConfig.dataMapping)
                    button.pageConfig.dataMapping = undefined
                  }
                } else {
                  button.pageConfig.dataMapping = undefined
                }
              }
              return button
            }),
            // 从表表格设置
            enableCheckbox: table.enableCheckbox,
            enablePagination: table.enablePagination,
            defaultPageSize: table.defaultPageSize,
            sortField: table.sortField,
            sortOrder: table.sortOrder
          }

          
          return detailTable
        })

        // 检查保存后的 detailTables
                configToSave.detailTables.forEach((_dt: any, _idx: number) => {
                  })

        // 序列化测试
                console.log('  完整 JSON:', JSON.stringify(configToSave, null, 2))
              }

      // 压缩JSON存储，去掉空格和换行符节省空间
      menuForm.configJson = Object.keys(configToSave).length > 0
        ? JSON.stringify(configToSave)
        : ''

      // 调试：输出最终保存的 configJson
            
      // 检查 detailTables 是否在 configJson 中
      try {
        const parsed = JSON.parse(menuForm.configJson)
        console.log('[保存] 解析 configJson 后的 detailTables:', parsed.detailTables)
        if (parsed.detailTables && parsed.detailTables[0]) {
                  }
      } catch (e) {
        console.error('[保存] 解析 configJson 失败:', e)
      }
    }

    if (menuForm.id) {
      // 编辑时，提示输入变更说明
      let changeDescription = ''
      try {
        const { value } = await ElMessageBox.prompt('请输入变更说明（可选）', '保存变更说明', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          inputPattern: /^.{0,200}$/,
          inputErrorMessage: '说明长度不能超过200字符',
          inputPlaceholder: '描述本次修改的内容，用于历史记录追溯'
        })
        changeDescription = value || ''
      } catch {
        // 用户取消输入，停止保存操作
        return false
      }

      menuForm.changeDescription = changeDescription

      // 压缩 i18nJson（如果存在且不是空字符串）
      if (menuForm.i18nJson && menuForm.i18nJson.trim()) {
        try {
          const parsed = JSON.parse(menuForm.i18nJson)
          menuForm.i18nJson = JSON.stringify(parsed) // 压缩存储
        } catch (e) {
          console.warn('[保存] i18nJson 解析失败，保持原样:', e)
        }
      }

      // 调试：记录发送给API的完整数据
                  
      // 验证 configJson 中的 dataMapping
      try {
        const parsedConfig = JSON.parse(menuForm.configJson || '{}')
                if (parsedConfig.detailTables && parsedConfig.detailTables[0]) {
                  }
      } catch (e) {
        console.error('[API调用] 解析 configJson 失败:', e)
      }

      // 构建只包含后端支持字段的请求对象
      // 注意：treeConfig 是前端表单字段，不应该发送给后端
      const updateData: any = {
        id: menuForm.id,
        parentId: menuForm.parentId,
        pageName: menuForm.pageName,
        icon: menuForm.icon,
        typeCode: menuForm.typeCode,
        menuPositionCode: menuForm.menuPositionCode,
        sortNumber: menuForm.sortNumber,
        linkType: menuForm.linkType,
        url: menuForm.url,
        sqlText: menuForm.sqlText,
        configJson: menuForm.configJson,
        i18nJson: menuForm.i18nJson,
        tableName: menuForm.tableName,
        pageType: menuForm.pageType,
        status: menuForm.status,
        changeDescription: menuForm.changeDescription
      }
      await menuApi.updateMenu(updateData)
      ElMessage.success('修改成功')
    } else {
      // 压缩 i18nJson（如果存在且不是空字符串）
      if (menuForm.i18nJson && menuForm.i18nJson.trim()) {
        try {
          const parsed = JSON.parse(menuForm.i18nJson)
          menuForm.i18nJson = JSON.stringify(parsed) // 压缩存储
        } catch (e) {
          console.warn('[保存-新增] i18nJson 解析失败，保持原样:', e)
        }
      }

      // 调试：记录发送给API的完整数据（新增）
            
      // 构建只包含后端支持字段的请求对象
      // 注意：treeConfig 是前端表单字段，不应该发送给后端
      const createData: any = {
        parentId: menuForm.parentId,
        pageName: menuForm.pageName,
        icon: menuForm.icon,
        typeCode: menuForm.typeCode,
        menuPositionCode: menuForm.menuPositionCode,
        sortNumber: menuForm.sortNumber,
        linkType: menuForm.linkType,
        url: menuForm.url,
        sqlText: menuForm.sqlText,
        configJson: menuForm.configJson,
        i18nJson: menuForm.i18nJson,
        tableName: menuForm.tableName,
        pageType: menuForm.pageType,
        status: menuForm.status
      }
      await menuApi.createMenu(createData)
      ElMessage.success('新增成功')
    }

    await getMenuTree()
    handleCancel()
  } catch (error) {
    if (error !== false) {
      ElMessage.error('保存失败')
    }
    return false
  }
}

// 取消
const handleCancel = () => {
  selectedMenu.value = null
  showAddForm.value = false
  resetForm()
}

// 重置表单
const resetForm = () => {
  Object.assign(menuForm, {
    id: undefined,
    parentId: undefined,
    pageName: '',
    icon: '',
    typeCode: 'MenuType_Menu',
    menuPositionCode: 'MenuPosition_Sidebar',
    sortNumber: 0,
    linkType: 'internal' as 'internal' | 'external' | 'iframe',
    url: '',
    sqlText: '',
    configJson: '',
    i18nJson: '',
    tableName: '',
    pageType: 'simple' as 'simple' | 'master_detail' | 'directory' | 'tree_table',
    enableCheckbox: 0,
    status: 1
  })
  columnList.value = []
  buttonList.value = []
  detailTables.value = []
  menuFormRef.value?.clearValidate()
}

// ========== 多语言配置相关 ==========

// 打开多语言配置对话框
const openI18nConfigDialog = () => {
  if (!menuForm.id) {
    ElMessage.warning('请先保存菜单后再配置多语言')
    return
  }
  showI18nDialog.value = true
}

// 保存多语言配置
const handleSaveI18nConfig = async (i18nJson: string) => {
  try {
    menuForm.i18nJson = i18nJson

    // 保存到后端
    await menuApi.saveI18nConfig(menuForm.id!, JSON.parse(i18nJson))

    ElMessage.success('多语言配置保存成功')
  } catch (error) {
    ElMessage.error('保存多语言配置失败：' + (error as Error).message)
  }
}

// ========== 从表管理相关 ==========

// 添加从表
const addDetailTable = () => {
  const newDetailTable = {
    tableLabel: '',
    tableName: '',
    masterKey: '',
    foreignKey: '',
    sqlText: '',
    activeTab: 'info',
    columnList: [],
    buttonList: [],
    enableCheckbox: 0,
    enablePagination: 1,
    defaultPageSize: 10,
    sortField: '',
    sortOrder: 'ASC',
    // 树配置（用于树表关联页面的第一个从表）
    treeConfig: {
      parentField: 'parent_id',
      labelField: 'name',
      valueField: 'id',
      defaultExpandAll: true
    },
    // 关联字段
    linkField: ''
  }
  detailTables.value.push(newDetailTable)
  activeDetailTabIndex.value = detailTables.value.length - 1
}

// 删除从表
const removeDetailTable = (index: number) => {
  detailTables.value.splice(index, 1)
  if (activeDetailTabIndex.value >= detailTables.value.length) {
    activeDetailTabIndex.value = Math.max(0, detailTables.value.length - 1)
  }
}

// 从表添加列
const addDetailColumn = (tableIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table) {
    table.columnList.push({
      field: '',
      width: '',
      controlTypeCode: 'ControlType_String',
      dataSource: '',
      isHidden: false,
      isSearchable: false,
      isAdvancedSearch: false,
      isFuzzySearchable: false
    })
  }
}

// 从表删除列
const removeDetailColumn = (tableIndex: number, columnIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table) {
    table.columnList.splice(columnIndex, 1)
  }
}

// 处理从表主键勾选变化 - 确保只有一个主键
const handleDetailPrimaryKeyChange = (tableIndex: number, row: any) => {
  if (row.isPrimaryKey) {
    // 如果勾选了主键，取消同一从表其他所有列的主键标记
    const table = detailTables.value[tableIndex]
    if (table && table.columnList) {
      table.columnList.forEach((col: any) => {
        if (col !== row) {
          col.isPrimaryKey = false
        }
      })
    }
  }
}

// 处理从表查询勾选变化 - 取消查询时同时取消高级查询和模糊查询
const handleDetailSearchableChange = (_tableIndex: number, row: any) => {
  if (!row.isSearchable) {
    row.isAdvancedSearch = false
    row.isFuzzySearchable = false
  }
}

// 从表上移列
const moveUpDetailColumn = (tableIndex: number, columnIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table && columnIndex > 0) {
    const temp = table.columnList[columnIndex]
    table.columnList[columnIndex] = table.columnList[columnIndex - 1]
    table.columnList[columnIndex - 1] = temp
  }
}

// 从表下移列
const moveDownDetailColumn = (tableIndex: number, columnIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table && columnIndex < table.columnList.length - 1) {
    const temp = table.columnList[columnIndex]
    table.columnList[columnIndex] = table.columnList[columnIndex + 1]
    table.columnList[columnIndex + 1] = temp
  }
}

// 从表根据SQL生成列配置
const generateDetailColumns = async (tableIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (!table || !table.sqlText) {
    ElMessage.warning('请先输入SQL查询语句')
    return
  }

  // 检查SQL语句是否以分号结尾（包括中文分号和英文分号）
  const trimmedSql = table.sqlText.trim()
  if (trimmedSql.endsWith(';') || trimmedSql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号(; 或 ；)结尾，请删除末尾的分号后再生成配置')
    return
  }

  try {
    const res = await menuApi.generateColumnsFromSql(table.sqlText)

    // 创建现有列配置的映射
    const existingColumnMap = new Map<string, any>()
    table.columnList.forEach((col: any) => {
      existingColumnMap.set(col.field, col)
    })

    // 智能合并
    const mergedColumns: any[] = []
    const newFields = new Set<string>()

    res.forEach((newCol: any) => {
      const fieldName = newCol.field
      newFields.add(fieldName)

      const existingCol = existingColumnMap.get(fieldName)

      if (existingCol) {
        mergedColumns.push({
          ...existingCol
        })
      } else {
        const fieldNameLower = newCol.field.toLowerCase()
        const isSystemField = ['id', 'status', 'deleted', 'create_time', 'create_by', 'update_time', 'update_by', 'remark'].includes(fieldNameLower)

        let defaultControlType = 'ControlType_String'
        if (fieldNameLower === 'status' || fieldNameLower === 'deleted') {
          defaultControlType = 'ControlType_Boolean'
        } else if (fieldNameLower === 'create_time' || fieldNameLower === 'update_time') {
          defaultControlType = 'ControlType_DateTime'
        }

        // 自动设置主键：如果是 id 字段，默认标记为主键
        const isPrimaryKey = fieldNameLower === 'id'

        // 系统字段默认列名映射
        const systemFieldNameMap: Record<string, string> = {
          id: 'ID',
          create_time: '创建时间',
          create_by: '创建人',
          update_time: '更新时间',
          update_by: '更新人',
          deleted: '删除标记',
          status: '状态',
          remark: '备注'
        }

        mergedColumns.push({
          field: newCol.field,
          columnName: newCol.columnName || systemFieldNameMap[fieldNameLower] || '', // 系统字段使用默认列名
          width: newCol.width || '',
          controlTypeCode: newCol.controlTypeCode || defaultControlType,
          isPrimaryKey: isPrimaryKey, // id 字段默认为主键
          isHidden: isSystemField,
          isSearchable: newCol.isSearchable || false,
          isFuzzySearchable: newCol.isFuzzySearchable || false
        })
      }
    })

    table.columnList = mergedColumns

    const preservedCount = Array.from(existingColumnMap.keys()).filter(field => newFields.has(field)).length
    const addedCount = Math.max(0, res.length - preservedCount)

    ElMessage.success(`从表列配置更新成功! 共 ${res.length} 列 (保留 ${preservedCount} 列配置, 新增 ${addedCount} 列)`)
  } catch (error) {
    ElMessage.error('生成列配置失败')
  }
}

// 从表添加按钮
const addDetailButton = (tableIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table) {
    const maxSortNumber = table.buttonList && table.buttonList.length > 0
      ? Math.max(...table.buttonList.map((btn: any) => btn.sortNumber || 0))
      : 0
    table.buttonList.push({
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_operation_`,
      buttonName: '',
      typeCode: 'ButtonType_OperationButton',
      icon: '',
      sortNumber: maxSortNumber + 1,
      menuPositionCode: 'MenuPosition_ButtonBar',
      pageType: '',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      // 自定义操作按钮配置字段
      showForm: false,
      selectionMode: 'none',
      formDialogTitle: '',
      formSubmitText: '',
      colorType: ''
    })
  }
}

// 从表删除按钮
const removeDetailButton = (tableIndex: number, buttonIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table) {
    table.buttonList.splice(buttonIndex, 1)
  }
}

// 从表上移按钮
const moveUpDetailButton = (tableIndex: number, buttonIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table && buttonIndex > 0) {
    const temp = table.buttonList[buttonIndex]
    table.buttonList[buttonIndex] = table.buttonList[buttonIndex - 1]
    table.buttonList[buttonIndex - 1] = temp
  }
}

// 从表下移按钮
const moveDownDetailButton = (tableIndex: number, buttonIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (table && buttonIndex < table.buttonList.length - 1) {
    const temp = table.buttonList[buttonIndex]
    table.buttonList[buttonIndex] = table.buttonList[buttonIndex + 1]
    table.buttonList[buttonIndex + 1] = temp
  }
}

// 生成从表默认按钮
const generateDetailDefaultButtons = (tableIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (!table) return

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = table.tableName
  if (!tableName) {
    tableName = extractTableName(table.sqlText)
  }

  if (!tableName) {
    ElMessage.warning('请先输入数据库表名或配置SQL语句')
    return
  }

  const tableLabel = table.tableLabel || '从表'

  // 获取映射字段的目标字段列表（用于数据关联的字段）
  const mappingTargetFields = (table.dataMapping || []).map((m: any) => m.targetField || '')

  // 从列配置中获取可编辑的字段（排除系统字段、隐藏字段和只读字段）
  // 但包含：1.映射字段 2.主键字段
  const editableColumns = (table.columnList || []).filter((col: any) => {
    const fieldNameLower = (col.field || '').toLowerCase()
    const isSystemField = ['id', 'create_time', 'create_by', 'update_time', 'update_by', 'deleted', 'status'].includes(fieldNameLower)
    const isPrimaryKey = col.isPrimaryKey === true
    const isMappingField = mappingTargetFields.includes(col.field)

    // 主键字段和映射字段即使被标记为隐藏，也要包含在SQL中
    if (isPrimaryKey || isMappingField) {
      return !isSystemField && col.isReadonly !== true
    }
    // 其他字段：排除隐藏字段和只读字段
    return !isSystemField && col.isHidden !== true && col.isReadonly !== true
  })

  // 生成字段列表字符串
  const fieldNames = editableColumns.map((col: any) => col.field).filter(Boolean)
  const fieldsStr = fieldNames.length > 0 ? fieldNames.join(',\n    ') : '字段1, 字段2, 字段3'
  const valuesStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `#{${f}}`).join(',\n    ') : '#{字段1}, #{字段2}, #{字段3}'
  const setStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `${f} = #{${f}}`).join(',\n    ') : '字段1 = #{字段1}, 字段2 = #{字段2}'

  // 获取主键字段名
  const primaryKeyColumn = (table.columnList || []).find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  // 编辑按钮使用单条记录，使用 =
  const whereClause = `WHERE ${primaryKeyField} = #{${primaryKeyField}};`
  // 删除按钮使用 IN 子句，支持批量操作，单条和多条性能一样
  const whereStr = `WHERE ${primaryKeyField} IN (#{${primaryKeyField}});`

  const defaultButtons = [
    {
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_add`,
      buttonName: '新增',
      icon: 'Plus',
      typeCode: 'ButtonType_AddButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 1,
      pageType: '',
      pageValue: '',
      sqlText: `INSERT INTO ${tableName} (\n    ${fieldsStr}\n)\nVALUES (\n    ${valuesStr}\n);`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    },
    {
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_edit`,
      buttonName: '编辑',
      icon: 'Edit',
      typeCode: 'ButtonType_EditButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 2,
      pageType: '',
      pageValue: '',
      sqlText: `UPDATE ${tableName}\nSET\n    ${setStr}\n${whereClause}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    },
    {
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_delete`,
      buttonName: '删除',
      icon: 'Delete',
      typeCode: 'ButtonType_DeleteButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 3,
      pageType: '',
      pageValue: '',
      sqlText: `DELETE FROM ${tableName}\n${whereStr}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'danger'
    },
    {
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_export`,
      buttonName: '导出',
      icon: 'Download',
      typeCode: 'ButtonType_ExportButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 4,
      pageType: '',
      pageValue: '',
      sqlText: `SELECT * FROM ${tableName};`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'success'
    },
    {
      id: undefined,
      buttonCode: `btn_detail_${tableIndex}_custom`,
      buttonName: '自定义操作',
      icon: 'Operation',
      typeCode: 'ButtonType_OperationButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 5,
      pageType: '',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    },
    {
      id: undefined,
      buttonCode: `btn_${tableIndex}_${tableName}_dialog`,
      buttonName: `${tableLabel}配置`,
      icon: 'Setting',
      typeCode: 'ButtonType_CustomDialog',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 6,
      pageType: 'component',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    }
  ]

  // 合并已有按钮和默认按钮,避免重复
  const existingTypes = new Set(table.buttonList.map((b: any) => b.typeCode))
  defaultButtons.forEach(btn => {
    if (!existingTypes.has(btn.typeCode)) {
      table.buttonList.push({ ...btn })
    }
  })

  // 按sortNumber排序
  table.buttonList.sort((a: any, b: any) => (a.sortNumber || 0) - (b.sortNumber || 0))

  ElMessage.success('从表默认按钮生成成功')
}

// 从表数据源配置对话框
const openDetailDataSourceDialog = async (tableIndex: number, columnIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (!table) return

  const column = table.columnList[columnIndex]
  if (!column) return

  currentColumn.value = column
  currentColumnField.value = column.field || '未命名字段'

  // 加载数据字典列表
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getAllDictTypes() as any
    dictTypes.value = data
  } catch (error) {
    ElMessage.error('加载数据字典失败')
  }

  // 解析已有数据源配置
  const dataSource = column.dataSource || ''
  if (dataSource.startsWith('DIC:')) {
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = String(parseInt(dataSource.substring(4)))
    dataSourceForm.sql = ''
  } else if (dataSource.startsWith('SQL:')) {
    dataSourceForm.type = 'sql'
    dataSourceForm.sql = dataSource.substring(4)
    dataSourceForm.dictTypeId = null
  } else {
    // 默认数据字典类型
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = ''
  }

  dataSourceDialogVisible.value = true
}

// 从表按钮配置对话框
const openDetailButtonConfigDialog = (tableIndex: number, buttonIndex: number) => {
  const table = detailTables.value[tableIndex]
  if (!table) return

  const button = table.buttonList[buttonIndex]
  if (!button) return

  // 加载期间禁止 formFields 的 watch 自动重新生成 SQL，避免覆盖已有 sqlText
  isLoadingButtonConfig.value = true

  currentButtonConfig.value = button
  currentDetailTableIndex.value = tableIndex

  // 使用通用清理函数，自动过滤 Vue 内部属性和废弃字段
  if (currentButtonConfig.value.formFields) {
    try {
      const formFields = JSON.parse(currentButtonConfig.value.formFields)
      if (Array.isArray(formFields)) {
        const cleanedFields = formFields.map(field => cleanObject(field))
        currentButtonConfig.value.formFields = JSON.stringify(cleanedFields, null, 2)
      }
    } catch (e) {
      console.error('清理formFields失败:', e)
    }
  }

  // 使用保存的 buttonConfigType，如果没有则默认为sql
  const configType = currentButtonConfig.value.buttonConfigType || 'sql'

  if (configType === 'api') {
    buttonConfigType.value = 'api'
    editableButtonSql.value = ''
  } else if (configType === 'page') {
    buttonConfigType.value = 'page'
    editableButtonSql.value = button.pageConfig?.sqlText || ''
  } else if (configType === 'procedure') {
    buttonConfigType.value = 'procedure'
    // 确保存储过程字段存在
    if (!currentButtonConfig.value.procedureName) {
      currentButtonConfig.value.procedureName = ''
    }
    if (!currentButtonConfig.value.procedureParams) {
      currentButtonConfig.value.procedureParams = '[]'
    }
    if (!currentButtonConfig.value.procedureReturnType) {
      currentButtonConfig.value.procedureReturnType = 'resultSet'
    }
    // 初始化存储过程配置
    if (button.procedureParams && button.procedureParams !== '[]') {
      try {
        const params = JSON.parse(button.procedureParams)
        // 检查是否为简单模式格式（只有 name, type, dataType, value 字段）
        const isSimpleMode = params.every((p: any) =>
          p.name && p.type && p.dataType && p.value && p.value.startsWith('#')
        )
        if (isSimpleMode) {
          procedureConfigMode.value = 'simple'
          // 将参数转换回简单模式的占位符格式
          simpleProcedureParams.value = params.map((p: any) => p.value).join(', ')
        } else {
          procedureConfigMode.value = 'advanced'
        }
      } catch (e) {
        // 解析失败，默认简单模式
        procedureConfigMode.value = 'simple'
        simpleProcedureParams.value = ''
      }
    } else {
      procedureConfigMode.value = 'simple'
      simpleProcedureParams.value = ''
    }
    editableButtonSql.value = ''
  } else {
    buttonConfigType.value = 'sql'
    const existingSql = button.sqlText || (button.url && !button.url.includes('字段1') ? button.url : '')
    editableButtonSql.value = existingSql || generateDetailButtonSql(tableIndex, button)
  }

  editableButtonApiUrl.value = button.apiUrl || ''
  editableButtonApiMethod.value = button.apiMethod || 'POST'
  editableButtonApiParams.value = button.apiParams || ''

  buttonConfigDialogVisible.value = true

  // 加载完成：延迟解除禁用（同主表 openButtonConfigDialog）
  nextTick(() => {
    isLoadingButtonConfig.value = false
  })
}

// 生成从表按钮SQL语句
const generateDetailButtonSql = (tableIndex: number, button: any) => {
  const table = detailTables.value[tableIndex]
  if (!table) return ''

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = table.tableName
  if (!tableName) {
    tableName = extractTableName(table.sqlText)
  }

  // 从列配置中查找主键字段
  const primaryKeyColumn = table.columnList?.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id' // 默认为 id

  // 根据按钮类型获取需要包含的字段
  let formColumns: any[] = []

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增: 只包含非只读、非隐藏的字段
      formColumns = (table.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
        if (isPrimaryKey) return true
        return hasField && col.isReadonly !== true && col.isHidden !== true
      })
      break

    case 'ButtonType_EditButton':
      // 编辑: 只包含非只读、非隐藏的字段
      formColumns = (table.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
        if (isPrimaryKey) return true
        return hasField && col.isReadonly !== true && col.isHidden !== true
      })
      break

    default:
      // 其他操作包含所有非隐藏字段
      formColumns = (table.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        return hasField && col.isHidden !== true
      })
  }

  const columnNames = formColumns.map((col: any) => col.field)

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 新增${table.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！
--
-- 请先在从表"列配置"中找到主键字段，
-- 在"列表属性"中勾选"主键"复选框，然后重新生成按钮SQL。`
      }

      if (columnNames.length === 0) {
        return `-- 新增${table.tableLabel}
INSERT INTO ${tableName} (${primaryKeyField}, 字段1, 字段2)
VALUES (#{${primaryKeyField}}, #{字段1}, #{字段2});`
      }
      return `INSERT INTO ${tableName} (${primaryKeyField}, ${columnNames.join(', ')})
VALUES (#{${primaryKeyField}}, ${columnNames.map((col: string) => `#{${col}}`).join(', ')});`

    case 'ButtonType_EditButton':
      // 编辑SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 更新${table.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！`
      }

      if (columnNames.length === 0) {
        return `-- 更新${table.tableLabel}
UPDATE ${tableName}
SET 字段1 = #{字段1}, 字段2 = #{字段2}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`
      }
      return `UPDATE ${tableName}
SET ${columnNames.map((col: string) => `${col} = #{${col}}`).join(',\n    ')}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    case 'ButtonType_DeleteButton':
      // 删除SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 删除${table.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！`
      }
      return `DELETE FROM ${tableName}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    default:
      return `-- ${button.buttonCode || '自定义操作'}的SQL语句
-- 请根据实际需求编写`
  }
}

// 移除Tab (仅允许移除从表Tab)
const removeTab = (targetName: string) => {
  // 检查是否是从表Tab (格式: detail-0, detail-1, ...)
  if (targetName.startsWith('detail-')) {
    const index = parseInt(targetName.replace('detail-', ''))
    removeDetailTable(index)

    // 如果当前激活的Tab是被删除的Tab，切换到master Tab
    if (activeConfigTab.value === targetName) {
      activeConfigTab.value = 'master'
    }
  }
}

// 根据SQL生成列配置(智能合并模式)
const generateColumnsFromSql = async () => {
  if (!menuForm.sqlText) {
    ElMessage.warning('请先输入SQL查询语句')
    return
  }

  // 检查SQL语句是否以分号结尾（包括中文分号和英文分号）
  const trimmedSql = menuForm.sqlText.trim()
  if (trimmedSql.endsWith(';') || trimmedSql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号(; 或 ；)结尾，请删除末尾的分号后再生成配置')
    return
  }

  try {
    const res = await menuApi.generateColumnsFromSql(menuForm.sqlText)

    // 创建现有列配置的映射(按字段名索引)
    const existingColumnMap = new Map<string, any>()
    columnList.value.forEach(col => {
      existingColumnMap.set(col.field, col)
    })

    // 智能合并: 新增字段、删除不存在的字段、保留已有配置
    const mergedColumns: any[] = []
    const newFields = new Set<string>()

    // 第一遍: 按SQL顺序处理,保留已有配置
    res.forEach((newCol: any) => {
      const fieldName = newCol.field
      newFields.add(fieldName)

      // 查找是否已存在该字段的配置
      const existingCol = existingColumnMap.get(fieldName)

      if (existingCol) {
        // 已存在: 保留所有配置
        mergedColumns.push({
          ...existingCol
        })
      } else {
        // 不存在: 新增列,使用默认配置
        // 判断是否是系统字段，系统字段默认不显示在表单中
        const fieldNameLower = newCol.field.toLowerCase()
        const isSystemField = ['id', 'status', 'deleted', 'create_time', 'create_by', 'update_time', 'update_by', 'remark'].includes(fieldNameLower)

        // 根据字段名自动设置控件类型
        let defaultControlType = 'ControlType_String'
        if (fieldNameLower === 'status' || fieldNameLower === 'deleted') {
          defaultControlType = 'ControlType_Boolean'
        } else if (fieldNameLower === 'create_time' || fieldNameLower === 'update_time') {
          defaultControlType = 'ControlType_DateTime'
        }

        // 自动设置主键：如果是 id 字段，默认标记为主键
        const isPrimaryKey = fieldNameLower === 'id'

        // 系统字段默认列名映射
        const systemFieldNameMap: Record<string, string> = {
          id: 'ID',
          create_time: '创建时间',
          create_by: '创建人',
          update_time: '更新时间',
          update_by: '更新人',
          deleted: '删除标记',
          status: '状态',
          remark: '备注'
        }

        mergedColumns.push({
          field: newCol.field,
          columnName: newCol.columnName || systemFieldNameMap[fieldNameLower] || '', // 系统字段使用默认列名
          width: newCol.width || '',
          controlTypeCode: newCol.controlTypeCode || defaultControlType,
          isPrimaryKey: isPrimaryKey, // id 字段默认为主键
          isHidden: isSystemField, // 系统字段默认隐藏
          isSearchable: newCol.isSearchable || false,
          isFuzzySearchable: newCol.isFuzzySearchable || false
        })
      }
    })

    // 第二遍: 删除SQL中不存在的字段
    // 注意: 由于我们是按SQL顺序重建列列表,所以不需要额外删除操作

    // 更新列配置
    columnList.value = mergedColumns

    // 统计信息
    const preservedCount = Array.from(existingColumnMap.keys()).filter(field => newFields.has(field)).length
    const addedCount = Math.max(0, res.length - preservedCount)

    ElMessage.success(`列配置更新成功! 共 ${res.length} 列 (保留 ${preservedCount} 列配置, 新增 ${addedCount} 列)`)
  } catch (error) {
    ElMessage.error('生成列配置失败')
  }
}

// 添加列
const addColumn = () => {
  columnList.value.push({
    field: '',
    width: '',
    controlTypeCode: 'ControlType_String',
    dataSource: '',
    isHidden: false,
    isSearchable: false,
    isAdvancedSearch: false,
    isFuzzySearchable: false
  })
}

// 删除列
const removeColumn = (index: number) => {
  columnList.value.splice(index, 1)
}

// 处理主键勾选变化 - 确保只有一个主键
const handlePrimaryKeyChange = (source: 'master' | 'detail' | 'buttonPage', tableIndex: number | null | undefined, row: any) => {
  if (row.isPrimaryKey) {
    let targetList: any[] = []

    if (source === 'master') {
      targetList = columnList.value
    } else if (source === 'detail' && tableIndex !== null && tableIndex !== undefined) {
      targetList = (detailTables.value as any)[tableIndex]?.columnList || []
    } else if (source === 'buttonPage') {
      targetList = currentButtonConfig.value?.pageConfig?.columnList || []
    }

    // 如果勾选了主键，取消其他所有列的主键标记
    targetList.forEach((col: any) => {
      if (col !== row) {
        col.isPrimaryKey = false
      }
    })
  }
}

// 处理查询勾选变化 - 取消查询时同时取消高级查询和模糊查询
const handleSearchableChange = (row: any) => {
  if (!row.isSearchable) {
    row.isAdvancedSearch = false
    row.isFuzzySearchable = false
  }
}

// 上移列
const moveUpColumn = (index: number) => {
  if (index > 0) {
    const temp = columnList.value[index]
    columnList.value[index] = columnList.value[index - 1]
    columnList.value[index - 1] = temp
  }
}

// 下移列
const moveDownColumn = (index: number) => {
  if (index < columnList.value.length - 1) {
    const temp = columnList.value[index]
    columnList.value[index] = columnList.value[index + 1]
    columnList.value[index + 1] = temp
  }
}

// ========== 验证规则相关 ==========

// 验证规则对话框控制
const validationDialogVisible = ref(false)
const currentColumn = ref<any>(null)
const currentColumnField = ref('')

// 验证规则表单
const validationForm = reactive({
  required: false,
  requiredMessage: '',
  maxLength: null as number | null,
  maxLengthMessage: '',
  minLength: null as number | null,
  minLengthMessage: '',
  exactLength: null as number | null,
  exactLengthMessage: '',
  maxValue: null as number | null,
  maxValueMessage: '',
  minValue: null as number | null,
  minValueMessage: '',
  pattern: '',
  patternMessage: ''
})

// 应用预设正则表达式
const applyPattern = (_type: string, pattern: string, message: string) => {
  validationForm.pattern = pattern
  validationForm.patternMessage = message
  ElMessage.success(`已应用${message}`)
}

// 保存验证规则
const saveValidationRules = () => {
  if (!currentColumn.value) return

  // 构建验证规则对象
  const rules: any = {}

  // 只保存已配置的规则
  if (validationForm.required) {
    rules.required = true
    if (validationForm.requiredMessage) {
      rules.requiredMessage = validationForm.requiredMessage
    }
  }

  if (validationForm.maxLength !== null && validationForm.maxLength !== undefined) {
    rules.maxLength = validationForm.maxLength
    if (validationForm.maxLengthMessage) {
      rules.maxLengthMessage = validationForm.maxLengthMessage
    }
  }

  if (validationForm.minLength !== null && validationForm.minLength !== undefined) {
    rules.minLength = validationForm.minLength
    if (validationForm.minLengthMessage) {
      rules.minLengthMessage = validationForm.minLengthMessage
    }
  }

  if (validationForm.exactLength !== null && validationForm.exactLength !== undefined) {
    rules.exactLength = validationForm.exactLength
    if (validationForm.exactLengthMessage) {
      rules.exactLengthMessage = validationForm.exactLengthMessage
    }
  }

  if (validationForm.maxValue !== null && validationForm.maxValue !== undefined) {
    rules.maxValue = validationForm.maxValue
    if (validationForm.maxValueMessage) {
      rules.maxValueMessage = validationForm.maxValueMessage
    }
  }

  if (validationForm.minValue !== null && validationForm.minValue !== undefined) {
    rules.minValue = validationForm.minValue
    if (validationForm.minValueMessage) {
      rules.minValueMessage = validationForm.minValueMessage
    }
  }

  if (validationForm.pattern) {
    rules.pattern = validationForm.pattern
    if (validationForm.patternMessage) {
      rules.patternMessage = validationForm.patternMessage
    }
  }

  // 保存到当前列
  currentColumn.value.validationRules = Object.keys(rules).length > 0 ? rules : undefined

  validationDialogVisible.value = false
  ElMessage.success('验证规则保存成功')
}

// 清空验证规则
const clearValidationRules = () => {
  if (!currentColumn.value) return

  currentColumn.value.validationRules = undefined
  validationDialogVisible.value = false
  ElMessage.success('已清空验证规则')
}

// ========== 数据源配置相关 ==========

// 数据源对话框控制
const dataSourceDialogVisible = ref(false)
const dataSourceForm = reactive({
  type: 'dict', // dict 或 sql
  dictTypeId: null as string | null,
  sql: ''
})
const dictTypes = ref<any[]>([])
const dictItems = ref<any[]>([])

// 检查是否已配置数据源
const hasDataSource = (row: any) => {
  return row.dataSource && row.dataSource.trim() !== ''
}

// 打开数据源配置对话框
const openDataSourceDialog = async (row: any) => {
  currentColumn.value = row
  currentColumnField.value = row.field || '未命名字段'

  // 加载数据字典列表
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getAllDictTypes() as any
    dictTypes.value = data
  } catch (error) {
    ElMessage.error('加载数据字典失败')
  }

  // 解析已有的数据源配置
  const dataSource = row.dataSource || ''
  if (dataSource.startsWith('DIC:')) {
    // 数据字典类型
    const dictId = parseInt(dataSource.substring(4))
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = String(dictId)
    dataSourceForm.sql = ''

    // 加载字典项
    if (dictId) {
      loadDictItems(String(dictId))
    }
  } else if (dataSource.startsWith('SQL:')) {
    // SQL类型
    dataSourceForm.type = 'sql'
    dataSourceForm.sql = dataSource.substring(4)
    dataSourceForm.dictTypeId = null
  } else {
    // 默认数据字典类型
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = ''
  }

  dataSourceDialogVisible.value = true
}

// 加载字典项
const loadDictItems = async (dictTypeId: string) => {
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getDictItemsByTypeId(dictTypeId) as any
    dictItems.value = data
  } catch (error) {
    ElMessage.error('加载字典项失败')
  }
}

// 数据源类型切换
const onDataSourceTypeChange = () => {
  // 切换类型时清空配置
  if (dataSourceForm.type === 'dict') {
    dataSourceForm.sql = ''
  } else {
    dataSourceForm.dictTypeId = null
  }
  dictItems.value = []
}

// 字典类型切换
const onDictTypeChange = (dictTypeId: string) => {
  if (dictTypeId) {
    loadDictItems(dictTypeId)
  } else {
    dictItems.value = []
  }
}

// 保存数据源配置
const saveDataSource = () => {
  if (!currentColumn.value) return

  let dataSource = ''
  if (dataSourceForm.type === 'dict') {
    if (!dataSourceForm.dictTypeId) {
      ElMessage.warning('请选择数据字典')
      return
    }
    dataSource = `DIC:${dataSourceForm.dictTypeId}`
  } else {
    if (!dataSourceForm.sql || dataSourceForm.sql.trim() === '') {
      ElMessage.warning('请输入SQL语句')
      return
    }
    dataSource = `SQL:${dataSourceForm.sql}`
  }

  currentColumn.value.dataSource = dataSource
  dataSourceDialogVisible.value = false
  ElMessage.success('数据源配置保存成功')
}

// 清空数据源配置
const clearDataSource = () => {
  if (!currentColumn.value) return

  currentColumn.value.dataSource = ''
  dataSourceDialogVisible.value = false
  ElMessage.success('已清空数据源配置')
}

// ========== 按钮配置相关 ==========

// 检查主表按钮编码是否重复
const checkButtonCodeDuplicate = (code: string, currentIndex: number) => {
  if (!code) return false
  return buttonList.value.some((btn, index) => index !== currentIndex && btn.buttonCode === code)
}

// 检查从表按钮编码是否重复
const checkDetailButtonCodeDuplicate = (tableIndex: number, code: string, currentButtonIndex: number) => {
  if (!code) return false
  const table = detailTables.value[tableIndex]
  if (!table || !table.buttonList) return false
  return table.buttonList.some((btn: any, index: number) => index !== currentButtonIndex && btn.buttonCode === code)
}

// 添加按钮
const addButton = () => {
  const maxSortNumber = buttonList.value.length > 0
    ? Math.max(...buttonList.value.map(btn => btn.sortNumber || 0))
    : 0
  buttonList.value.push({
    id: undefined,
    buttonCode: 'btn_operation_',
    buttonName: '',
    icon: 'Operation',
    typeCode: 'ButtonType_OperationButton',
    menuPositionCode: 'MenuPosition_ButtonBar',
    sortNumber: maxSortNumber + 1,
    pageType: '',
    pageValue: '',
    sqlText: '',
    apiUrl: '',
    apiMethod: '',
    apiParams: '',
    // 自定义操作按钮配置字段
    showForm: false,
    selectionMode: 'none',
    formDialogTitle: '',
    formSubmitText: '',
    colorType: ''
  })
}

// 删除按钮
const removeButton = (index: number) => {
  buttonList.value.splice(index, 1)
}

// 上移按钮
const moveUpButton = (index: number) => {
  if (index > 0) {
    const temp = buttonList.value[index]
    buttonList.value[index] = buttonList.value[index - 1]
    buttonList.value[index - 1] = temp
  }
}

// 下移按钮
const moveDownButton = (index: number) => {
  if (index < buttonList.value.length - 1) {
    const temp = buttonList.value[index]
    buttonList.value[index] = buttonList.value[index + 1]
    buttonList.value[index + 1] = temp
  }
}

// 生成默认按钮
const generateDefaultButtons = () => {
  // 优先使用配置的表名，否则从SQL中提取
  let tableName = menuForm.tableName
  if (!tableName) {
    tableName = extractTableName(menuForm.sqlText)
  }

  if (!tableName) {
    ElMessage.warning('请先输入数据库表名或配置SQL语句')
    return
  }

  // 从列配置中查找主键字段
  const primaryKeyColumn = (columnList.value || []).find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  // 从列配置中获取可编辑的字段（排除系统字段、隐藏字段、只读字段和主键字段）
  const editableColumns = (columnList.value || []).filter((col: any) => {
    const isPrimaryKey = col.isPrimaryKey === true
    return !isPrimaryKey && col.isHidden !== true && col.isReadonly !== true
  })

  // 生成字段列表字符串（新增时需要包含主键字段）
  const fieldNames = editableColumns.map((col: any) => col.field).filter(Boolean)

  // 新增按钮：主键字段 + 其他可编辑字段
  const addFieldNames = primaryKeyField ? [primaryKeyField, ...fieldNames] : fieldNames
  const addFieldsStr = addFieldNames.length > 0 ? addFieldNames.join(',\n    ') : '字段1, 字段2, 字段3'
  const addValuesStr = addFieldNames.length > 0 ? addFieldNames.map(f => `#{${f}}`).join(',\n    ') : '#{字段1}, #{字段2}, #{字段3}'

  // 编辑/删除/查看按钮：只需要其他可编辑字段，WHERE条件使用主键
  const setStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `${f} = #{${f}}`).join(',\n    ') : '字段1 = #{字段1}, 字段2 = #{字段2}'
  // 编辑按钮使用单条记录，使用 =
  const whereClause = `WHERE ${primaryKeyField} = #{${primaryKeyField}};`
  // 删除按钮使用 IN 子句，支持批量操作，单条和多条性能一样
  const whereStr = `WHERE ${primaryKeyField} IN (#{${primaryKeyField}});`

  const defaultButtons = [
    {
      id: undefined,
      buttonCode: 'btn_add',
      buttonName: '新增',
      icon: 'Plus',
      typeCode: 'ButtonType_AddButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 1,
      pageType: '',
      pageValue: '',
      sqlText: `INSERT INTO ${tableName} (\n    ${addFieldsStr}\n)\nVALUES (\n    ${addValuesStr}\n);`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    },
    {
      id: undefined,
      buttonCode: 'btn_edit',
      buttonName: '编辑',
      icon: 'Edit',
      typeCode: 'ButtonType_EditButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 2,
      pageType: '',
      pageValue: '',
      sqlText: `UPDATE ${tableName}\nSET\n    ${setStr}\n${whereClause}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    },
    {
      id: undefined,
      buttonCode: 'btn_delete',
      buttonName: '删除',
      icon: 'Delete',
      typeCode: 'ButtonType_DeleteButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 3,
      pageType: '',
      pageValue: '',
      sqlText: `DELETE FROM ${tableName}\n${whereStr}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'danger'
    },
    {
      id: undefined,
      buttonCode: 'btn_export',
      buttonName: '导出',
      icon: 'Download',
      typeCode: 'ButtonType_ExportButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 4,
      pageType: '',
      pageValue: '',
      sqlText: `SELECT * FROM ${tableName};`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'success'
    },
    {
      id: undefined,
      buttonCode: 'btn_custom',
      buttonName: '自定义操作',
      icon: 'Operation',
      typeCode: 'ButtonType_OperationButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 5,
      pageType: '',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    },
    {
      id: undefined,
      buttonCode: `btn_${tableName}_dialog`,
      buttonName: `${menuForm.pageName}配置`,
      icon: 'Setting',
      typeCode: 'ButtonType_CustomDialog',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 6,
      pageType: 'component',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    }
  ]

  // 合并已有按钮和默认按钮,避免重复
  const existingTypes = new Set(buttonList.value.map(b => b.typeCode))
  defaultButtons.forEach(btn => {
    if (!existingTypes.has(btn.typeCode)) {
      buttonList.value.push({ ...btn })
    }
  })

  // 按sortNumber排序
  buttonList.value.sort((a, b) => (a.sortNumber || 0) - (b.sortNumber || 0))

  ElMessage.success('默认按钮生成成功')
}

// 获取按钮类型名称
const getButtonTypeName = (typeCode: string | undefined) => {
  const typeMap: Record<string, string> = {
    'ButtonType_AddButton': '新增按钮',
    'ButtonType_EditButton': '编辑按钮',
    'ButtonType_DeleteButton': '删除按钮',
    'ButtonType_ExportButton': '导出按钮',
    'ButtonType_OperationButton': '自定义操作',
    'ButtonType_CustomDialog': '自定义弹窗'
  }
  return typeMap[typeCode || ''] || '未知类型'
}

// 获取按钮类型标签样式
const getButtonTypeTag = (typeCode: string | undefined) => {
  const tagMap: Record<string, string> = {
    'ButtonType_AddButton': 'success',
    'ButtonType_EditButton': 'primary',
    'ButtonType_DeleteButton': 'danger',
    'ButtonType_SoftDeleteButton': 'warning',
    'ButtonType_ExportButton': 'warning',
    'ButtonType_OperationButton': 'default',
    'ButtonType_CustomDialog': 'success'
  }
  return tagMap[typeCode || ''] || 'info'
}

// 获取页面类型标签
const getPageTypeLabel = () => {
  switch (currentButtonConfig.value?.pageType) {
    case 'component':
      return '组件名'
    case 'url':
      return '外部链接URL'
    case 'configPage':
      return '页面配置'
    default:
      return '组件名/链接'
  }
}

// 获取页面类型占位符
const getPageTypePlaceholder = () => {
  switch (currentButtonConfig.value?.pageType) {
    case 'component':
      return '例如: RoleMenuDialog'
    case 'url':
      return '例如: https://www.example.com'
    case 'configPage':
      return '请在下方配置页面详情'
    default:
      return '请选择页面类型'
  }
}

/**
 * 获取当前按钮对应的列配置
 * 根据按钮所在的位置（主表/从表/弹窗页面）返回相应的列配置
 */
const getButtonColumnList = () => {
  // currentDetailTableIndex.value:
  // -2: 弹窗页面中的按钮（pageConfig.buttonList）
  // -1: 主表按钮
  // >=0: 从表按钮（detailTables[index]）

  if (currentDetailTableIndex.value === -2) {
    // 弹窗页面按钮：使用弹窗页面的列配置
    return currentButtonConfig.value?.pageConfig?.columnList || []
  } else if (currentDetailTableIndex.value === -1) {
    // 主表按钮：使用主表列配置
    return columnList.value || []
  } else {
    // 从表按钮：使用从表列配置
    const detailIndex = currentDetailTableIndex.value
    if (detailTablesConfig.value && detailTablesConfig.value[detailIndex]) {
      return detailTablesConfig.value[detailIndex].columnList || []
    }
  }

  return []
}

/**
 * 判断是否应该显示表单字段配置
 * 删除类型的按钮不需要请求API和存储过程，所以不需要显示表单字段配置
 */
const shouldShowFormFieldConfig = () => {
  if (!currentButtonConfig.value) {
    return false
  }

  const typeCode = currentButtonConfig.value.typeCode

  // 删除按钮不显示表单字段配置
  if (typeCode === 'ButtonType_DeleteButton') {
    return false
  }

  // 其他按钮类型都显示表单字段配置
  return true
}

/**
 * 判断弹窗页面按钮是否需要显示表单字段配置
 * 弹窗页面按钮需要表单字段配置的情况：
 * 1. 新增按钮 (ButtonType_AddButton)
 * 2. 编辑按钮 (ButtonType_EditButton)
 * 3. 自定义操作按钮 (ButtonType_OperationButton)
 */
const shouldShowNestedButtonFormFieldConfig = () => {
  if (!nestedButtonConfig.value) {
    return false
  }

  const typeCode = nestedButtonConfig.value.typeCode

  // 需要表单输入的按钮类型
  return [
    'ButtonType_AddButton',
    'ButtonType_EditButton',
    'ButtonType_OperationButton'
  ].includes(typeCode)
}

/**
 * 获取弹窗页面按钮对应的列配置
 * 根据嵌套按钮所在的位置（主表/从表）返回相应的列配置
 */
const getNestedButtonColumnList = () => {
  // nestedButtonDetailTableIndex.value:
  // -2: 弹窗页面中的主表按钮（pageConfig.buttonList）
  // -1: (未使用)
  // >=0: 弹窗页面中的从表按钮（pageConfig.detailTables[index]）

  if (nestedButtonDetailTableIndex.value === -2) {
    // 弹窗页面主表按钮：使用弹窗页面的列配置
    return currentButtonConfig.value?.pageConfig?.columnList || []
  } else if (nestedButtonDetailTableIndex.value >= 0) {
    // 弹窗页面从表按钮：使用弹窗页面内对应从表的列配置
    const detailIndex = nestedButtonDetailTableIndex.value
    const pageDetailTables = currentButtonConfig.value?.pageConfig?.detailTables
    if (pageDetailTables && pageDetailTables[detailIndex]) {
      return pageDetailTables[detailIndex].columnList || []
    }
  }

  return []
}

/**
 * 根据SQL生成弹窗页面按钮的表单字段配置（智能合并模式）
 * 新增字段、删除不存在的字段、保留已有配置
 */
const generateNestedButtonFormFieldsFromSql = async () => {
  if (!editableNestedButtonSql.value) {
    ElMessage.warning('请先输入SQL查询语句')
    return
  }

  // 检查SQL语句是否以分号结尾（包括中文分号和英文分号）
  const trimmedSql = editableNestedButtonSql.value.trim()
  if (trimmedSql.endsWith(';') || trimmedSql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号(; 或 ；)结尾，请删除末尾的分号后再生成配置')
    return
  }

  try {
    const res = await menuApi.generateColumnsFromSql(editableNestedButtonSql.value)

    if (!res || !Array.isArray(res) || res.length === 0) {
      ElMessage.warning('SQL未返回字段信息，请检查SQL语句')
      return
    }

    // 解析现有的表单字段配置
    let existingFormFields: any[] = []
    if (nestedButtonConfig.value?.formFields) {
      try {
        existingFormFields = JSON.parse(nestedButtonConfig.value.formFields)
      } catch (e) {
        console.error('解析表单字段配置失败:', e)
      }
    }

    // 创建现有表单字段的映射（按字段名索引）
    const existingFieldMap = new Map<string, any>()
    existingFormFields.forEach(field => {
      if (field.field) {
        existingFieldMap.set(field.field, field)
      }
    })

    // 智能合并：新增字段、删除不存在的字段、保留已有配置
    const mergedFields: any[] = []
    const newFields = new Set<string>()

    // 第一遍：按SQL顺序处理，保留已有配置
    res.forEach((newCol: any) => {
      const fieldName = newCol.field
      newFields.add(fieldName)

      // 查找是否已存在该字段的配置
      const existingField = existingFieldMap.get(fieldName)

      if (existingField) {
        // 字段已存在，保留原有配置
        mergedFields.push({
          ...existingField
        })
      } else {
        // 新字段，使用默认配置
        mergedFields.push({
          field: fieldName,
          columnName: newCol.columnName || fieldName?.toUpperCase(),
          controlTypeCode: getDefaultControlTypeForField(newCol),
          dataSource: '',
          isHidden: false,
          isReadonly: false
        })
      }
    })

    // 更新表单字段配置
    nestedButtonConfig.value.formFields = JSON.stringify(mergedFields, null, 2)

    const addedCount = mergedFields.length - existingFormFields.length
    const removedCount = existingFormFields.length - (mergedFields.length - addedCount)

    let message = `已生成表单字段配置，共 ${mergedFields.length} 个字段`
    if (addedCount > 0) {
      message += `，新增 ${addedCount} 个字段`
    }
    if (removedCount > 0) {
      message += `，删除 ${removedCount} 个字段`
    }

    ElMessage.success(message)
  } catch (error) {
    console.error('根据SQL生成表单字段失败:', error)
    ElMessage.error('生成表单字段配置失败，请检查SQL语句')
  }
}

/**
 * 根据字段类型获取默认控件类型
 */
const getDefaultControlTypeForField = (column: any) => {
  const fieldType = (column.fieldType || column.type || '').toUpperCase()
  const fieldName = (column.field || '').toLowerCase()

  // 根据字段名称推断控件类型
  if (fieldName.includes('password') || fieldName.includes('passwd') || fieldName.includes('pwd')) {
    return 'ControlType_Password'
  }
  if (fieldName.includes('email')) {
    return 'ControlType_String'
  }
  if (fieldName.includes('phone') || fieldName.includes('mobile') || fieldName.includes('tel')) {
    return 'ControlType_String'
  }
  if (fieldName.includes('date') && !fieldName.includes('time')) {
    return 'ControlType_Date'
  }
  if (fieldName.includes('time') && fieldName.includes('date')) {
    return 'ControlType_DateTime'
  }
  if (fieldName.includes('image') || fieldName.includes('img') || fieldName.includes('photo')) {
    return 'ControlType_String'
  }
  if (fieldName.includes('file') || fieldName.includes('attach')) {
    return 'ControlType_String'
  }

  // 根据数据库字段类型推断控件类型
  if (fieldType.includes('INT') || fieldType.includes('DECIMAL') || fieldType.includes('NUMERIC') || fieldType.includes('FLOAT') || fieldType.includes('DOUBLE')) {
    return 'ControlType_Number'
  }
  if (fieldType.includes('DATE') && fieldType.includes('TIME')) {
    return 'ControlType_DateTime'
  }
  if (fieldType.includes('DATE')) {
    return 'ControlType_Date'
  }
  if (fieldType.includes('TEXT') || fieldType.includes('CLOB')) {
    return 'ControlType_MultiLineText'
  }
  if (fieldType.includes('BOOL') || fieldType.includes('BIT')) {
    return 'ControlType_Boolean'
  }

  // 默认使用文本框
  return 'ControlType_String'
}

/**
 * 生成弹窗页面按钮的API参数
 */
const generateAndSetNestedButtonApiParams = () => {
  const params = generateNestedButtonApiParams(nestedButtonConfig.value)
  editableNestedButtonApiParams.value = params
  ElMessage.success('已生成API请求参数')
}

/**
 * 生成弹窗页面按钮的API参数（基于按钮表单字段配置或对应列配置）
 */
const generateNestedButtonApiParams = (button: any) => {
  // 获取对应的列配置
  const columnList = getNestedButtonColumnList()

  // 从列配置中查找主键字段
  const primaryKeyColumn = columnList.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置，过滤掉隐藏的字段
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          const notPrimaryKey = hasField && field.field.toLowerCase() !== primaryKeyField.toLowerCase()
          // 排除隐藏的字段
          return hasField && notPrimaryKey && !field.isHidden
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
    }
  }

  // 如果没有按钮专用配置，使用对应列配置
  if (formColumns.length === 0) {
    formColumns = columnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const notPrimaryKey = hasField && col.field.toLowerCase() !== primaryKeyField.toLowerCase()
      return hasField && notPrimaryKey && col.isHidden !== true
    })
  }

  // 构建参数对象
  const params: Record<string, string> = {}
  formColumns.forEach(col => {
    const fieldName = col.field || col.columnName
    params[fieldName] = `#{${fieldName}}`
  })

  // 返回格式化的JSON字符串
  return JSON.stringify(params, null, 2)
}

/**
 * 生成弹窗页面按钮的存储过程参数（基于按钮表单字段配置或对应列配置）
 * 与API参数生成逻辑相同，但输出格式为逗号分隔的占位符
 */
const generateNestedButtonProcedureParams = (button: any) => {
  // 获取对应的列配置
  const columnList = getNestedButtonColumnList()

  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置，过滤掉隐藏的字段
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          // 排除隐藏的字段（但保留用于WHERE条件的字段）
          const includeField = !field.isHidden
          return hasField && includeField
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
      // 解析失败，回退到全局配置
    }
  }

  // 如果没有按钮专用配置，使用对应列配置（原有逻辑）
  if (formColumns.length === 0) {
    // 过滤出可用于存储过程的字段
    formColumns = columnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      return hasField && col.isHidden !== true
    })
  }

  // 生成参数占位符数组
  const params: string[] = []
  formColumns.forEach(col => {
    const fieldName = col.field || col.columnName
    const placeholder = `#{${fieldName}}`
    params.push(placeholder)
  })

  // 返回逗号分隔的参数字符串
  return params.join(', ')
}

/**
 * 生成并设置弹窗页面按钮的存储过程参数
 */
const generateAndSetNestedButtonProcedureParams = () => {
  const params = generateNestedButtonProcedureParams(nestedButtonConfig.value)
  nestedSimpleProcedureParams.value = params
  ElMessage.success('已生成存储过程参数')
}

/**
 * 生成弹窗页面按钮的存储过程调用预览
 */
const generateNestedButtonProcedureCallPreview = () => {
  if (!nestedButtonConfig.value?.procedureName) {
    return '请先输入存储过程名称'
  }

  let preview = `CALL ${nestedButtonConfig.value.procedureName}(`

  if (nestedProcedureConfigMode.value === 'simple') {
    // 简单模式：显示参数占位符
    if (nestedSimpleProcedureParams.value) {
      const params = nestedSimpleProcedureParams.value.split(',').map(p => p.trim()).filter(p => p)
      preview += params.join(', ')
    }
  } else {
    // 高级模式：解析参数配置
    try {
      if (nestedButtonConfig.value?.procedureParams) {
        const paramConfigs = JSON.parse(nestedButtonConfig.value.procedureParams)
        const paramStr = paramConfigs.map((p: any) => {
          const direction = p.type === 'OUT' ? 'OUT' : p.type === 'INOUT' ? 'INOUT' : 'IN'
          return `${direction} ${p.name} ${p.dataType || 'VARCHAR'}`
        }).join(', ')
        preview += paramStr
      }
    } catch {
      preview += '?'
    }
  }

  preview += ');'
  return preview
}

/**
 * 生成弹窗页面按钮的SQL语句（基于按钮表单字段配置或对应列配置）
 */
const generateNestedButtonSql = (button: any) => {
  // 获取对应的列配置
  const columnList = getNestedButtonColumnList()

  // 从列配置中查找主键字段
  const primaryKeyColumn = columnList.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  // 获取映射字段的目标字段列表（用于数据关联的字段）
  let mappingTargetFields: string[] = []
  if (nestedButtonDetailTableIndex.value === -2) {
    // 弹窗页面主表按钮
    // 主表通常没有dataMapping，但为了完整性保留这个分支
    mappingTargetFields = []
  } else if (nestedButtonDetailTableIndex.value >= 0) {
    // 弹窗页面从表按钮
    const detailIndex = nestedButtonDetailTableIndex.value
    const pageDetailTables = currentButtonConfig.value?.pageConfig?.detailTables
    if (pageDetailTables && pageDetailTables[detailIndex]) {
      mappingTargetFields = (pageDetailTables[detailIndex].dataMapping || []).map((m: any) => m.targetField || '')
    }
  }

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = ''
  if (nestedButtonDetailTableIndex.value === -2) {
    // 弹窗页面按钮：使用弹窗页面的表名
    tableName = currentButtonConfig.value?.pageConfig?.tableName || ''
  } else if (nestedButtonDetailTableIndex.value === -1) {
    // 主表按钮：使用主表的表名
    tableName = menuForm.tableName || ''
  } else {
    // 从表按钮：使用从表的表名
    const detailIndex = nestedButtonDetailTableIndex.value
    if (detailTablesConfig.value && detailTablesConfig.value[detailIndex]) {
      tableName = detailTablesConfig.value[detailIndex].tableName || ''
    }
  }

  // 如果没有配置表名，尝试从现有SQL中提取
  if (!tableName && button.sqlText) {
    const match = button.sqlText.match(/(?:INSERT INTO|UPDATE|DELETE FROM)\s+([^\s(]+)/i)
    if (match) {
      tableName = match[1]
    }
  }

  if (!tableName) {
    tableName = 'table_name'
  }

  // 根据按钮类型获取需要包含的字段
  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          const notPrimaryKey = hasField && field.field.toLowerCase() !== primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(field.field)

          // 映射字段即使被标记为隐藏，也要包含在SQL中
          if (isMappingField) {
            return hasField && notPrimaryKey
          }
          // 其他字段：排除隐藏的字段
          const includeField = !field.isHidden
          return hasField && notPrimaryKey && includeField
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
      // 解析失败，回退到全局配置
    }
  }

  // 如果没有按钮专用配置，使用对应列配置（原有逻辑）
  if (formColumns.length === 0) {
    switch (button.typeCode) {
      case 'ButtonType_AddButton':
        // 新增: 只包含非只读、非隐藏的字段
        formColumns = columnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(col.field)

          // 主键字段和映射字段始终包含
          if (isPrimaryKey || isMappingField) {
            return hasField && col.isReadonly !== true
          }
          // 其他字段：排除隐藏字段和只读字段
          return hasField && col.isReadonly !== true && col.isHidden !== true
        })
        break

      case 'ButtonType_EditButton':
        // 编辑: 只包含非只读、非隐藏的字段
        formColumns = columnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(col.field)

          // 主键字段和映射字段始终包含
          if (isPrimaryKey || isMappingField) {
            return hasField && col.isReadonly !== true
          }
          // 其他字段：排除隐藏字段和只读字段
          return hasField && col.isReadonly !== true && col.isHidden !== true
        })
        break

      default:
        // 其他操作包含所有非隐藏字段
        formColumns = columnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const isMappingField = mappingTargetFields.includes(col.field)

          // 映射字段即使被标记为隐藏，也要包含在SQL中
          if (isMappingField) {
            return hasField
          }
          // 其他字段：排除隐藏字段
          return hasField && col.isHidden !== true
        })
    }
  }

  const columnNames = formColumns.map((col: any) => col.field)

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增SQL
      if (!primaryKeyColumn) {
        // 没有配置主键，提示错误
        return `-- 请先配置主键`
      }

      if (columnNames.length === 0) {
        // 如果没有配置字段，返回默认SQL模板
        return `INSERT INTO ${tableName} (${primaryKeyField}, 字段1, 字段2, 字段3)
VALUES (#{${primaryKeyField}}, #{字段1}, #{字段2}, #{字段3});`
      }
      return `INSERT INTO ${tableName} (${primaryKeyField}, ${columnNames.join(', ')})
VALUES (#{${primaryKeyField}}, ${columnNames.map(col => `#{${col}}`).join(', ')});`

    case 'ButtonType_EditButton':
      // 编辑SQL
      if (!primaryKeyColumn) {
        // 没有配置主键，提示错误
        return `-- 请先配置主键`
      }

      if (columnNames.length === 0) {
        // 如果没有配置字段，返回默认SQL模板
        return `UPDATE ${tableName}
SET 字段1 = #{字段1}, 字段2 = #{字段2}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`
      }
      return `UPDATE ${tableName}
SET ${columnNames.map(col => `${col} = #{${col}}`).join(',\n    ')}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    case 'ButtonType_DeleteButton':
      // 删除SQL（支持批量删除，使用IN条件）
      if (!primaryKeyColumn) {
        return `-- 请先配置主键`
      }
      return `DELETE FROM ${tableName}
WHERE ${primaryKeyField} IN (\${ids});`

    case 'ButtonType_ExportButton':
      // 导出SQL（使用查询语句）
      if (columnNames.length === 0) {
        return `SELECT * FROM ${tableName}`
      }
      return `SELECT ${primaryKeyField}, ${columnNames.join(', ')} FROM ${tableName}`

    default:
      // 默认返回查询语句
      if (columnNames.length === 0) {
        return `SELECT * FROM ${tableName}`
      }
      return `SELECT ${primaryKeyField}, ${columnNames.join(', ')} FROM ${tableName}`
  }
}

/**
 * 获取当前编辑的按钮的原始配置
 * 用于判断是否为首次配置
 */
const getCurrentOriginalButton = () => {
  if (!currentButtonConfig.value?.buttonCode) return null

  // 判断是主表按钮还是从表按钮
  if (currentDetailTableIndex.value === -1) {
    // 主表按钮
    const buttons = buttonList.value || []
    return buttons.find((btn: any) => btn.buttonCode === currentButtonConfig.value.buttonCode)
  } else if (currentDetailTableIndex.value >= 0) {
    // 从表按钮
    const table = detailTables.value[currentDetailTableIndex.value]
    if (table?.buttonList) {
      return table.buttonList.find((btn: any) => btn.buttonCode === currentButtonConfig.value.buttonCode)
    }
  } else if (currentDetailTableIndex.value === -2 && currentButtonConfig.value.pageConfig?.buttonList) {
    // 弹窗页面按钮
    return currentButtonConfig.value.pageConfig.buttonList.find(
      (btn: any) => btn.buttonCode === currentButtonConfig.value.buttonCode
    )
  }

  return null
}

/**
 * 自动为按钮加载表单字段配置（从列配置复制）
 * 只对新增和编辑按钮自动加载
 * 根据按钮所在位置（主表/从表/弹窗页面）使用正确的列配置
 */
const autoLoadFormFieldsForButton = (button: any) => {
  // 获取当前按钮对应的列配置
  let sourceColumnList: any[] = []
  let sourceTableName = ''

  // 判断按钮所在位置
  if (currentDetailTableIndex.value === -2) {
    // 弹窗页面主表按钮
    sourceColumnList = currentButtonConfig.value?.pageConfig?.columnList || []
    sourceTableName = '弹窗页面主表'
  } else if (currentDetailTableIndex.value === -1) {
    // 主表按钮
    sourceColumnList = columnList.value || []
    sourceTableName = '主表'
  } else if (currentDetailTableIndex.value >= 0) {
    // 从表按钮
    const detailIndex = currentDetailTableIndex.value
    if (detailTablesConfig.value && detailTablesConfig.value[detailIndex]) {
      sourceColumnList = detailTablesConfig.value[detailIndex].columnList || []
      sourceTableName = `从表[${detailIndex}]`
    }
  }

  if (!sourceColumnList || sourceColumnList.length === 0) {
    console.warn(`${sourceTableName}没有可用的列配置，跳过自动加载`)
    return
  }

  const typeCode = button.typeCode

  // 只对新增和编辑按钮自动加载表单字段
  if (typeCode !== 'ButtonType_AddButton' && typeCode !== 'ButtonType_EditButton') {
    return
  }

  let filteredColumns: any[] = []

  // 根据按钮类型过滤列（只使用实际存在的字段属性）
  const primaryKeyField = sourceColumnList.find((col: any) => col.isPrimaryKey)?.field || ''

  if (typeCode === 'ButtonType_AddButton') {
    // 新增按钮：只显示非只读、非隐藏的字段，排除主键
    filteredColumns = sourceColumnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()

      if (isPrimaryKey) return true
      return hasField && col.isReadonly !== true && col.isHidden !== true
    })
  } else if (typeCode === 'ButtonType_EditButton') {
    // 编辑按钮：只显示非只读、非隐藏的字段
    filteredColumns = sourceColumnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()

      if (isPrimaryKey) return true
      return hasField && col.isReadonly !== true && col.isHidden !== true
    })
  }

  if (filteredColumns.length === 0) {
    console.warn(`${sourceTableName}没有找到符合条件的列配置`)
    return
  }

  // Convert to ButtonFormFieldConfig format
  const formFields = filteredColumns.map(col => ({
    field: col.field,
    columnName: col.columnName || col.field?.toUpperCase(),
    controlTypeCode: col.controlTypeCode || 'ControlType_String',
    dataSource: col.dataSource || '',
    validationRules: col.rules || [],
    isHidden: col.hiddenInForm || false,
    isReadonly: col.isReadonly || false
  }))

  // Save to button's formFields
  button.formFields = JSON.stringify(formFields, null, 2)

  }

/**
 * 自动为弹窗页面按钮加载表单字段配置（从列配置复制）
 * 专门用于嵌套对话框（弹窗页面按钮配置）
 */
const autoLoadNestedButtonFormFields = (button: any) => {
  // 获取弹窗页面按钮对应的列配置
  let sourceColumnList: any[] = []
  let sourceTableName = ''

  // 根据 nestedButtonDetailTableIndex 判断按钮所在位置
  if (nestedButtonDetailTableIndex.value === -2) {
    // 弹窗页面主表按钮
    sourceColumnList = currentButtonConfig.value?.pageConfig?.columnList || []
    sourceTableName = '弹窗页面主表'
  } else if (nestedButtonDetailTableIndex.value >= 0) {
    // 弹窗页面从表按钮
    const detailIndex = nestedButtonDetailTableIndex.value
    const pageDetailTables = currentButtonConfig.value?.pageConfig?.detailTables
    if (pageDetailTables && pageDetailTables[detailIndex]) {
      sourceColumnList = pageDetailTables[detailIndex].columnList || []
      sourceTableName = `弹窗页面从表[${detailIndex}]`
    }
  }

  if (!sourceColumnList || sourceColumnList.length === 0) {
    console.warn(`${sourceTableName}没有可用的列配置，跳过自动加载`)
    return
  }

  const typeCode = button.typeCode

  // 只对新增和编辑按钮自动加载表单字段
  if (typeCode !== 'ButtonType_AddButton' && typeCode !== 'ButtonType_EditButton') {
    return
  }

  let filteredColumns: any[] = []

  // 根据按钮类型过滤列（只使用实际存在的字段属性）
  const primaryKeyField = sourceColumnList.find((col: any) => col.isPrimaryKey)?.field || ''

  if (typeCode === 'ButtonType_AddButton') {
    // 新增按钮：只显示非只读、非隐藏的字段，排除主键
    filteredColumns = sourceColumnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()

      if (isPrimaryKey) return true
      return hasField && col.isReadonly !== true && col.isHidden !== true
    })
  } else if (typeCode === 'ButtonType_EditButton') {
    // 编辑按钮：只显示非只读、非隐藏的字段
    filteredColumns = sourceColumnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()

      if (isPrimaryKey) return true
      return hasField && col.isReadonly !== true && col.isHidden !== true
    })
  }

  if (filteredColumns.length === 0) {
    console.warn(`${sourceTableName}没有找到符合条件的列配置`)
    return
  }

  // Convert to ButtonFormFieldConfig format
  const formFields = filteredColumns.map(col => {
    return {
      field: col.field,
      columnName: col.columnName || col.field?.toUpperCase(),
      controlTypeCode: col.controlTypeCode || 'ControlType_String',
      dataSource: col.dataSource || '',
      validationRules: col.rules || [],
      // 映射: 列配置属性 → 按钮formFields属性
      isHidden: col.hiddenInForm || false,   // 表单隐藏
      isReadonly: col.isReadonly || false      // 只读
    }
  })

  // Save to button's formFields
  button.formFields = JSON.stringify(formFields, null, 2)

  }

// 监听按钮类型变化，删除按钮自动切换到SQL配置
watch(() => currentButtonConfig.value?.typeCode, (newTypeCode) => {
  if (newTypeCode === 'ButtonType_DeleteButton' && buttonConfigType.value !== 'sql') {
    buttonConfigType.value = 'sql'
  }
})

// 监听弹窗页面按钮类型变化，删除按钮自动切换到SQL配置
watch(() => nestedButtonConfig.value?.typeCode, (newTypeCode) => {
  if (newTypeCode === 'ButtonType_DeleteButton' && nestedButtonConfigType.value !== 'sql') {
    nestedButtonConfigType.value = 'sql'
  }
})

// 说明：按钮的 formFields 变化不再自动重新生成 SQL。
// 原因：自动生成会覆盖用户在 SQL 里手动添加的内容（如 WHERE 后的额外条件、复杂表达式）。
// 改为用户主动点击"从字段生成SQL"按钮（regenerateSqlFromFields）触发，避免静默丢失手动修改。
// isLoadingButtonConfig 标志位仍保留，供打开对话框加载时使用。

// 说明：弹窗页面按钮（nestedButton）的 formFields 变化同样不再自动重新生成 SQL，
// 原因同主表/从表按钮（避免覆盖用户手动修改的 SQL，如 WHERE 后的额外条件、复杂表达式）。
// 改为用户主动点击"从字段生成SQL"按钮（regenerateNestedSqlFromFields）触发。

// 生成按钮SQL语句
const generateButtonSql = (button: any) => {
  // 根据按钮所在位置获取正确的表名
  let tableName = ''

  if (currentDetailTableIndex.value === -2) {
    // 弹窗页面按钮：使用弹窗页面的表名
    tableName = currentButtonConfig.value?.pageConfig?.tableName || ''
    if (!tableName) {
      tableName = extractTableName(currentButtonConfig.value?.pageConfig?.sqlText || '')
    }
  } else if (currentDetailTableIndex.value === -1) {
    // 主表按钮：使用主表表名
    tableName = menuForm.tableName || ''
    if (!tableName) {
      tableName = extractTableName(menuForm.sqlText || '')
    }
  } else if (currentDetailTableIndex.value >= 0) {
    // 从表按钮：使用从表表名
    const detailIndex = currentDetailTableIndex.value
    if (detailTables.value && detailTables.value[detailIndex]) {
      tableName = detailTables.value[detailIndex].tableName || ''
      if (!tableName) {
        tableName = extractTableName(detailTables.value[detailIndex].sqlText || '')
      }
    }
  }

  // 如果仍然没有表名，使用主表表名作为后备
  if (!tableName) {
    tableName = menuForm.tableName || ''
    if (!tableName) {
      tableName = extractTableName(menuForm.sqlText || '')
    }
  }

  // 获取当前按钮对应的列配置
  const currentColumnList = getButtonColumnList()

  // 获取映射字段的目标字段列表（用于数据关联的字段）
  let mappingTargetFields: string[] = []
  if (currentDetailTableIndex.value === -2) {
    // 弹窗页面从表按钮
    const nestedIndex = nestedButtonDetailTableIndex.value
    if (nestedIndex >= 0) {
      const pageDetailTables = currentButtonConfig.value?.pageConfig?.detailTables
      if (pageDetailTables && pageDetailTables[nestedIndex]) {
        mappingTargetFields = (pageDetailTables[nestedIndex].dataMapping || []).map((m: any) => m.targetField || '')
      }
    }
  } else if (currentDetailTableIndex.value >= 0) {
    // 从表按钮
    const detailIndex = currentDetailTableIndex.value
    if (detailTablesConfig.value && detailTablesConfig.value[detailIndex]) {
      mappingTargetFields = (detailTablesConfig.value[detailIndex].dataMapping || []).map((m: any) => m.targetField || '')
    }
  }

  // 从列配置中查找主键字段
  const primaryKeyColumn = currentColumnList.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id' // 默认为 id

  // 根据按钮类型获取需要包含的字段
  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          const notPrimaryKey = hasField && field.field.toLowerCase() !== primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(field.field)

          // 映射字段即使被标记为隐藏，也要包含在SQL中
          if (isMappingField) {
            return hasField && notPrimaryKey
          }
          // 其他字段：排除隐藏的字段
          const includeField = !field.isHidden
          return hasField && notPrimaryKey && includeField
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
      // 解析失败，回退到全局配置
    }
  }

  // 如果没有按钮专用配置，使用全局列配置（原有逻辑）
  if (formColumns.length === 0) {
    switch (button.typeCode) {
      case 'ButtonType_AddButton':
        // 新增: 只包含非只读、非隐藏的字段（包括主键用于WHERE条件）
        formColumns = currentColumnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(col.field)

          // 主键字段和映射字段始终包含
          if (isPrimaryKey || isMappingField) {
            return hasField && col.isReadonly !== true
          }
          // 其他字段：排除隐藏字段和只读字段
          return hasField && col.isReadonly !== true && col.isHidden !== true
        })
        break

      case 'ButtonType_EditButton':
        // 编辑: 只包含非只读、非隐藏的字段（包括主键用于WHERE条件）
        formColumns = currentColumnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(col.field)

          // 主键字段和映射字段始终包含
          if (isPrimaryKey || isMappingField) {
            return hasField && col.isReadonly !== true
          }
          // 其他字段：排除隐藏字段和只读字段
          return hasField && col.isReadonly !== true && col.isHidden !== true
        })
        break

      default:
        // 其他操作包含所有非主键、非隐藏字段
        formColumns = currentColumnList.filter((col: any) => {
          const hasField = col.field && col.field.trim() !== ''
          const notPrimaryKey = hasField && col.field.toLowerCase() !== primaryKeyField.toLowerCase()
          const isMappingField = mappingTargetFields.includes(col.field)

          // 映射字段即使被标记为隐藏，也要包含在SQL中
          if (isMappingField) {
            return hasField && notPrimaryKey
          }
          // 其他字段：排除隐藏字段
          return hasField && notPrimaryKey && col.isHidden !== true
        })
    }
  }

  const columnNames = formColumns.map(col => col.field)

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增SQL
      if (!primaryKeyColumn) {
        // 没有配置主键，提示错误
        return `-- 请先配置主键`
      }

      if (columnNames.length === 0) {
        // 如果没有配置字段，返回默认SQL模板
        return `INSERT INTO ${tableName} (${primaryKeyField}, 字段1, 字段2, 字段3)
VALUES (#{${primaryKeyField}}, #{字段1}, #{字段2}, #{字段3});`
      }
      return `INSERT INTO ${tableName} (${primaryKeyField}, ${columnNames.join(', ')})
VALUES (#{${primaryKeyField}}, ${columnNames.map(col => `#{${col}}`).join(', ')});`

    case 'ButtonType_EditButton':
      // 编辑SQL
      if (!primaryKeyColumn) {
        // 没有配置主键，提示错误
        return `-- 请先配置主键`
      }

      if (columnNames.length === 0) {
        // 如果没有配置字段，返回默认SQL模板
        return `UPDATE ${tableName}
SET 字段1 = #{字段1}, 字段2 = #{字段2}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`
      }
      return `UPDATE ${tableName}
SET ${columnNames.map(col => `${col} = #{${col}}`).join(',\n    ')}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    case 'ButtonType_DeleteButton':
      // 删除SQL（支持批量删除，使用IN条件）
      if (!primaryKeyColumn) {
        return `-- 请先配置主键`
      }
      return `DELETE FROM ${tableName}
WHERE ${primaryKeyField} IN (\${ids});`

    case 'ButtonType_ExportButton':
      // 导出SQL
      const exportPageName = currentDetailTableIndex.value >= 0
        ? (detailTables.value[currentDetailTableIndex.value]?.tableLabel || menuForm.pageName)
        : menuForm.pageName
      return `-- 导出${exportPageName}数据
SELECT *
FROM ${tableName}
WHERE 1 = 1
ORDER BY ${primaryKeyField} DESC;`

    default:
      return `-- ${button.buttonCode || '自定义操作'}的自定义SQL语句
-- 请根据实际需求编写`
  }
}

/**
 * 用户主动触发：根据当前表单字段配置重新生成 SQL，覆盖 editableButtonSql。
 * 会弹出确认框，因为此操作会覆盖用户手动修改过的 SQL 内容（如 WHERE 后的额外条件）。
 * 取代原先 formFields 变化时自动重新生成的 watch，避免静默丢失手动修改。
 */
const regenerateSqlFromFields = async () => {
  if (!currentButtonConfig.value) {
    ElMessage.warning('请先选择按钮')
    return
  }
  try {
    await ElMessageBox.confirm(
      '将根据当前表单字段配置重新生成 SQL，这会覆盖现有的 SQL 内容（包括你手动添加的 WHERE 条件等）。是否继续？',
      '从字段生成SQL',
      {
        confirmButtonText: '确定生成',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    const newSql = generateButtonSql(currentButtonConfig.value)
    if (!newSql || newSql.startsWith('--')) {
      ElMessage.warning(newSql || '无法生成SQL，请检查字段配置')
      return
    }
    editableButtonSql.value = newSql
    ElMessage.success('已根据字段配置生成SQL')
  } catch {
    // 用户取消，不做任何操作
  }
}

/**
 * 生成API请求参数（基于按钮表单字段配置或全局列配置）
 * @param button 按钮配置对象
 * @returns API请求参数JSON字符串
 */
const generateApiParams = (button: any) => {
  // 获取当前按钮对应的列配置
  const currentColumnList = getButtonColumnList()

  // 从列配置中查找主键字段
  const primaryKeyColumn = currentColumnList.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置，过滤掉隐藏的字段
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          const notPrimaryKey = hasField && field.field.toLowerCase() !== primaryKeyField.toLowerCase()
          // 排除隐藏的字段
          return hasField && notPrimaryKey && !field.isHidden
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
    }
  }

  // 如果没有按钮专用配置，使用全局列配置
  if (formColumns.length === 0) {
    formColumns = currentColumnList.filter((col: any) => {
      const hasField = col.field && col.field.trim() !== ''
      const notPrimaryKey = hasField && col.field.toLowerCase() !== primaryKeyField.toLowerCase()

      // 根据按钮类型过滤（使用实际存在的字段属性）
      if (button.typeCode === 'ButtonType_AddButton') {
        return hasField && notPrimaryKey && col.isReadonly !== true && col.isHidden !== true
      } else if (button.typeCode === 'ButtonType_EditButton') {
        return hasField && notPrimaryKey && col.isReadonly !== true && col.isHidden !== true
      }

      return hasField && notPrimaryKey && col.isHidden !== true
    })
  }

  // 生成参数对象，使用占位符格式
  const params: Record<string, any> = {}
  formColumns.forEach(col => {
    const fieldName = col.field || col.columnName
    if (fieldName) {
      // 使用 #{fieldName} 格式作为占位符
      params[fieldName] = `#{${fieldName}}`
    }
  })

  return JSON.stringify(params, null, 2)
}

/**
 * 生成并设置API请求参数
 */
const generateAndSetApiParams = () => {
  const params = generateApiParams(currentButtonConfig.value)
  editableButtonApiParams.value = params
  ElMessage.success('已生成API请求参数')
}

/**
 * 生成存储过程参数（基于按钮表单字段配置或全局列配置）
 * 与API参数生成逻辑相同，但输出格式为逗号分隔的占位符
 */
const generateProcedureParams = (button: any) => {
  let formColumns: any[] = []

  // 优先使用按钮专用的表单字段配置
  if (button.formFields && button.formFields.trim() !== '') {
    try {
      const buttonFormFields = JSON.parse(button.formFields)
      if (Array.isArray(buttonFormFields) && buttonFormFields.length > 0) {
        // 使用按钮专用配置，过滤掉隐藏的字段
        formColumns = buttonFormFields.filter((field: any) => {
          const hasField = field.field && field.field.trim() !== ''
          // 排除隐藏的字段（但保留用于WHERE条件的字段）
          const includeField = !field.isHidden
          return hasField && includeField
        })
      }
    } catch (e) {
      console.error('解析按钮表单字段配置失败:', e)
      // 解析失败，回退到全局配置
    }
  }

  // 如果没有按钮专用配置，使用全局列配置（原有逻辑）
  if (formColumns.length === 0) {
    // 过滤出可用于存储过程的字段
    formColumns = columnList.value.filter(col => {
      const hasField = col.field && col.field.trim() !== ''
      return hasField && col.hiddenInForm !== true
    })
  }

  // 生成参数占位符数组
  const params: string[] = []
  formColumns.forEach(col => {
    const fieldName = col.field || col.columnName
    const placeholder = `#{${fieldName}}`
    params.push(placeholder)
  })

  // 返回逗号分隔的参数字符串
  return params.join(', ')
}

/**
 * 生成并设置存储过程参数
 */
const generateAndSetProcedureParams = () => {
  const params = generateProcedureParams(currentButtonConfig.value)
  simpleProcedureParams.value = params
  ElMessage.success('已生成存储过程参数')
}

// 从SQL中提取表名
const extractTableName = (sql: string) => {
  if (!sql) return 'table_name'
  const match = sql.match(/FROM\s+([^\s,]+)/i)
  return match ? match[1] : 'table_name'
}

// 检查按钮是否已配置
const hasButtonConfig = (button: any) => {
  // 检查是否配置了SQL
  if (button.sqlText && button.sqlText.trim()) {
    return true
  }
  // 检查是否配置了API
  if (button.apiUrl && button.apiUrl.trim()) {
    return true
  }
  // 检查是否配置了页面（组件或URL）
  if (button.pageType && button.pageType.trim() && button.pageValue && button.pageValue.trim()) {
    return true
  }
  // 兼容旧的url字段（存储SQL）
  if (button.url && button.url.trim() && !button.url.includes('字段1')) {
    return true
  }
  return false
}

// 打开按钮配置对话框
const openButtonConfigDialog = (button: any) => {
  // 加载期间禁止 formFields 的 watch 自动重新生成 SQL，避免覆盖已有 sqlText
  isLoadingButtonConfig.value = true
  // 使用深拷贝确保 pageConfig 等嵌套对象被正确复制
  currentButtonConfig.value = JSON.parse(JSON.stringify(button))
  currentDetailTableIndex.value = -1 // 标记为主表按钮

  // 使用通用清理函数，自动过滤 Vue 内部属性和废弃字段
  if (currentButtonConfig.value.formFields) {
    try {
      const formFields = JSON.parse(currentButtonConfig.value.formFields)
      if (Array.isArray(formFields)) {
        const cleanedFields = formFields.map(field => cleanObject(field))
        currentButtonConfig.value.formFields = JSON.stringify(cleanedFields, null, 2)
      }
    } catch (e) {
      console.error('清理formFields失败:', e)
    }
  }


  // 直接使用保存的 buttonConfigType，如果是自定义弹窗按钮强制使用页面配置
  let configType = currentButtonConfig.value.buttonConfigType

  // 自定义弹窗按钮强制使用页面配置
  if (currentButtonConfig.value.typeCode === 'ButtonType_CustomDialog') {
    configType = 'page'
  }

  if (configType === 'api') {
    buttonConfigType.value = 'api'
    editableButtonApiUrl.value = button.apiUrl || ''
    editableButtonApiMethod.value = button.apiMethod || 'POST'
    editableButtonApiParams.value = button.apiParams || ''
    editableButtonSql.value = ''
  } else if (configType === 'page') {
    buttonConfigType.value = 'page'
    editableButtonSql.value = button.pageConfig?.sqlText || ''
    editableButtonApiUrl.value = ''
    editableButtonApiMethod.value = 'POST'
    editableButtonApiParams.value = ''
  } else if (configType === 'procedure') {
    buttonConfigType.value = 'procedure'
    // 确保存储过程字段存在
    if (!currentButtonConfig.value.procedureName) {
      currentButtonConfig.value.procedureName = ''
    }
    if (!currentButtonConfig.value.procedureParams) {
      currentButtonConfig.value.procedureParams = '[]'
    }
    if (!currentButtonConfig.value.procedureReturnType) {
      currentButtonConfig.value.procedureReturnType = 'resultSet'
    }
    // 初始化存储过程配置
    if (button.procedureParams && button.procedureParams !== '[]') {
      try {
        const params = JSON.parse(button.procedureParams)
        // 检查是否为简单模式格式（只有 name, type, dataType, value 字段）
        const isSimpleMode = params.every((p: any) =>
          p.name && p.type && p.dataType && p.value && p.value.startsWith('#')
        )
        if (isSimpleMode) {
          procedureConfigMode.value = 'simple'
          // 将参数转换回简单模式的占位符格式
          simpleProcedureParams.value = params.map((p: any) => p.value).join(', ')
        } else {
          procedureConfigMode.value = 'advanced'
        }
      } catch (e) {
        // 解析失败，默认简单模式
        procedureConfigMode.value = 'simple'
        simpleProcedureParams.value = ''
      }
    } else {
      procedureConfigMode.value = 'simple'
      simpleProcedureParams.value = ''
    }
    editableButtonSql.value = ''
    editableButtonApiUrl.value = ''
    editableButtonApiMethod.value = 'POST'
    editableButtonApiParams.value = ''
  } else {
    buttonConfigType.value = 'sql'
    const existingSql = button.sqlText || (button.url && !button.url.includes('字段1') ? button.url : '')
    editableButtonSql.value = existingSql || generateButtonSql(button)
    editableButtonApiUrl.value = ''
    editableButtonApiMethod.value = 'POST'
    editableButtonApiParams.value = ''
  }

  // 确保 pageType 有默认值，以便在切换到页面配置时能正常显示
  if (!currentButtonConfig.value.pageType) {
    currentButtonConfig.value.pageType = 'component'
  }

  // 如果是新增或编辑按钮，且没有表单字段配置，自动从列配置加载
  if ((currentButtonConfig.value.typeCode === 'ButtonType_AddButton' ||
       currentButtonConfig.value.typeCode === 'ButtonType_EditButton') &&
      (!currentButtonConfig.value.formFields || currentButtonConfig.value.formFields.trim() === '')) {
    // 自动从列配置加载表单字段
    autoLoadFormFieldsForButton(currentButtonConfig.value)
  }

  buttonConfigDialogVisible.value = true

  // 加载完成：延迟到下一个事件循环解除禁用，确保本轮同步赋值 + 异步 watch flush
  // 不会用自动生成的 SQL 覆盖刚加载的 sqlText。之后用户编辑 formFields 才触发重新生成。
  nextTick(() => {
    isLoadingButtonConfig.value = false
  })
}

// 监听 pageType 变化，当选择 configPage 时自动初始化 pageConfig
watch(() => currentButtonConfig.value?.pageType, (newPageType) => {
  if (newPageType === 'configPage' && currentButtonConfig.value) {
    // 确保 pageConfig 存在且初始化
    if (!currentButtonConfig.value.pageConfig) {
      currentButtonConfig.value.pageConfig = {
        pageType: 'simple', // 默认简单页面
        dialogType: 'dialog',
        drawerDirection: 'rtl',
        enableCheckbox: 0,
        enablePagination: 1,
        defaultPageSize: 20,
        columnList: [],
        buttonList: [],
        detailTables: [], // 从表配置
        treeConfig: { // 树配置
          parentField: '',
          labelField: '',
          valueField: '',
          defaultExpandAll: true
        }
      }
    } else {
      // 如果 pageConfig 已存在，只确保必需字段存在，不要覆盖已有的配置
      // 只在字段不存在时才设置默认值
      if (!currentButtonConfig.value.pageConfig.pageType) {
        currentButtonConfig.value.pageConfig.pageType = 'simple'
      }
      if (!currentButtonConfig.value.pageConfig.dialogType) {
        currentButtonConfig.value.pageConfig.dialogType = 'dialog'
      }
      if (!currentButtonConfig.value.pageConfig.drawerDirection) {
        currentButtonConfig.value.pageConfig.drawerDirection = 'rtl'
      }
      if (currentButtonConfig.value.pageConfig.enableCheckbox === undefined) {
        currentButtonConfig.value.pageConfig.enableCheckbox = 0
      }
      if (currentButtonConfig.value.pageConfig.enablePagination === undefined) {
        currentButtonConfig.value.pageConfig.enablePagination = 1
      }
      if (!currentButtonConfig.value.pageConfig.defaultPageSize) {
        currentButtonConfig.value.pageConfig.defaultPageSize = 20
      }
      if (!currentButtonConfig.value.pageConfig.columnList) {
        currentButtonConfig.value.pageConfig.columnList = []
      }
      if (!currentButtonConfig.value.pageConfig.buttonList) {
        currentButtonConfig.value.pageConfig.buttonList = []
      }
      if (!currentButtonConfig.value.pageConfig.detailTables) {
        currentButtonConfig.value.pageConfig.detailTables = []
      }
      if (!currentButtonConfig.value.pageConfig.treeConfig) {
        currentButtonConfig.value.pageConfig.treeConfig = {
          parentField: '',
          labelField: '',
          valueField: '',
          defaultExpandAll: true
        }
      }
    }
  }
})

// 清空按钮配置
const clearButtonConfig = () => {
  if (!currentButtonConfig.value) return

  const button = currentButtonConfig.value
  // 清空所有配置字段，但保留字段结构
  button.id = button.id || undefined
  button.buttonCode = button.buttonCode || ''
  button.buttonName = button.buttonName || ''
  button.icon = button.icon || ''
  button.typeCode = button.typeCode || ''
  button.menuPositionCode = button.menuPositionCode || undefined
  button.sortNumber = button.sortNumber || 0
  button.pageType = ''
  button.pageValue = ''
  button.pageConfig = undefined
  button.sqlText = ''
  button.apiUrl = ''
  button.apiMethod = ''
  button.apiParams = ''

  editableButtonSql.value = generateButtonSql(button)
  editableButtonApiUrl.value = ''
  editableButtonApiMethod.value = 'POST'
  editableButtonApiParams.value = ''

  ElMessage.success('配置已清空')
}

// 复制按钮SQL
const copyButtonSql = async () => {
  if (!editableButtonSql.value) return

  try {
    await navigator.clipboard.writeText(editableButtonSql.value)
    ElMessage.success('SQL已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败,请手动复制')
  }
}

// ==================== SQL格式化和验证功能 ====================

/**
 * 格式化SQL文本
 * 按分号分割多条SQL,格式化排版
 */
const formatSqlText = () => {
  if (!editableButtonSql.value || !editableButtonSql.value.trim()) {
    ElMessage.warning('请先输入SQL语句')
    return
  }

  try {
    // 按分号分割SQL
    const sqlStatements = editableButtonSql.value
      .split(';')
      .map(sql => sql.trim())
      .filter(sql => sql.length > 0)

    if (sqlStatements.length === 0) {
      ElMessage.warning('未检测到有效的SQL语句')
      return
    }

    // 检查SQL数量
    if (sqlStatements.length > 10) {
      ElMessage.warning(`检测到${sqlStatements.length}条SQL,超过最大限制10条`)
      sqlValidationResult.value = {
        type: 'error',
        message: 'SQL数量超过限制',
        details: `当前检测到${sqlStatements.length}条SQL,最多允许10条。请减少SQL数量。`
      }
      return
    }

    // 格式化SQL - 每条SQL一行,用分号分隔
    let formattedSql = sqlStatements.join(';\n')

    // 如果最后没有分号,添加分号
    if (!formattedSql.endsWith(';')) {
      formattedSql += ';'
    }

    editableButtonSql.value = formattedSql

    // 显示成功提示
    sqlValidationResult.value = {
      type: 'success',
      message: 'SQL格式化成功',
      details: `共${sqlStatements.length}条SQL语句`
    }

    ElMessage.success(`已格式化${sqlStatements.length}条SQL语句`)
  } catch (error: any) {
    ElMessage.error('格式化失败: ' + error.message)
  }
}

/**
 * 验证SQL文本
 * 检查SQL语法、参数占位符和SQL数量
 */
const validateSqlText = () => {
  if (!editableButtonSql.value || !editableButtonSql.value.trim()) {
    ElMessage.warning('请先输入SQL语句')
    return
  }

  try {
    // 按分号分割SQL
    const sqlStatements = editableButtonSql.value
      .split(';')
      .map(sql => sql.trim())
      .filter(sql => sql.length > 0)

    if (sqlStatements.length === 0) {
      sqlValidationResult.value = {
        type: 'error',
        message: '未检测到有效的SQL语句',
        details: '请输入至少一条SQL语句'
      }
      return
    }

    // 检查SQL数量
    if (sqlStatements.length > 10) {
      sqlValidationResult.value = {
        type: 'error',
        message: 'SQL数量超过限制',
        details: `当前检测到${sqlStatements.length}条SQL,最多允许10条。请减少SQL数量。`
      }
      return
    }

    // 验证每条SQL
    const issues: string[] = []
    const allowedTypes = ['SELECT', 'INSERT', 'UPDATE', 'DELETE']
    const dangerousKeywords = ['DROP', 'TRUNCATE', 'ALTER', 'CREATE', 'GRANT', 'REVOKE']

    sqlStatements.forEach((sql, index) => {
      const upperSql = sql.toUpperCase().trim()
      const firstWord = upperSql.split(/\s+/)[0]

      // 检查SQL类型
      if (!allowedTypes.includes(firstWord)) {
        issues.push(`第${index + 1}条: 不支持的SQL类型"${firstWord}",只支持SELECT/INSERT/UPDATE/DELETE`)
      }

      // 检查危险关键字
      for (const keyword of dangerousKeywords) {
        if (upperSql.includes(keyword)) {
          issues.push(`第${index + 1}条: 包含危险关键字"${keyword}",已拒绝执行`)
          break
        }
      }

      // 检查参数占位符
      const paramMatches = sql.match(/#\{(\w+)\}/g)
      if (paramMatches) {
        const params = new Set<string>()
        paramMatches.forEach(match => {
          const paramName = match.match(/#\{(\w+)\}/)?.[1]
          if (paramName) {
            params.add(paramName)
          }
        })

        if (params.size > 0) {
          issues.push(`第${index + 1}条: 检测到${params.size}个参数占位符: ${Array.from(params).join(', ')}`)
        }
      }
    })

    // 显示验证结果
    if (issues.length === 0) {
      sqlValidationResult.value = {
        type: 'success',
        message: 'SQL验证通过',
        details: `共${sqlStatements.length}条SQL语句,语法正确,参数占位符格式有效`
      }
      ElMessage.success('SQL验证通过')
    } else {
      sqlValidationResult.value = {
        type: 'warning',
        message: `检测到${issues.length}个问题`,
        details: issues.join('\n')
      }
      ElMessage.warning(`检测到${issues.length}个问题,请查看详细信息`)
    }
  } catch (error: any) {
    sqlValidationResult.value = {
      type: 'error',
      message: '验证失败',
      details: error.message
    }
    ElMessage.error('验证失败: ' + error.message)
  }
}

/**
 * 显示SQL使用帮助对话框
 */
const showSqlHelp = () => {
  ElMessageBox.alert(
    `
    <div style="text-align: left; line-height: 1.8;">
      <h3>多条SQL使用说明</h3>
      <p>您可以在单个按钮配置中通过分号(;)分隔多条SQL语句,系统将按顺序在事务中执行这些语句。</p>

      <h4>基本语法</h4>
      <ul>
        <li>使用分号(;)分隔多条SQL</li>
        <li>最多支持10条SQL语句</li>
        <li>所有SQL在单个事务中执行,任何失败全部回滚</li>
        <li>多条SQL共享同一参数上下文</li>
      </ul>

      <h4>参数占位符</h4>
      <ul>
        <li>使用#{fieldName}格式引用参数</li>
        <li>参数会自动替换为实际值</li>
        <li>支持字符串、数字、日期、布尔值等类型</li>
      </ul>

      <h4>常见场景示例</h4>

      <strong>1. 级联删除</strong>
      <pre style="background: #f5f5f5; padding: 10px; border-radius: 4px; margin: 10px 0;">
DELETE FROM order_details WHERE order_id = #{id};
DELETE FROM orders WHERE id = #{id};</pre>

      <strong>2. 数据同步</strong>
      <pre style="background: #f5f5f5; padding: 10px; border-radius: 4px; margin: 10px 0;">
UPDATE inventory SET quantity = quantity - #{qty} WHERE product_id = #{productId};
INSERT INTO inventory_log (product_id, quantity, type, create_time)
VALUES (#{productId}, #{qty}, 'out', NOW());</pre>

      <strong>3. 状态更新</strong>
      <pre style="background: #f5f5f5; padding: 10px; border-radius: 4px; margin: 10px 0;">
UPDATE orders SET status = #{status}, update_time = NOW() WHERE id = #{id};
INSERT INTO order_status_log (order_id, old_status, new_status, create_time)
VALUES (#{id}, #{oldStatus}, #{status}, NOW());</pre>

      <h4>注意事项</h4>
      <ul>
        <li>只支持SELECT/INSERT/UPDATE/DELETE操作</li>
        <li>禁止使用DROP/TRUNCATE/ALTER等危险操作</li>
        <li>中间某条SQL失败会触发整个事务回滚</li>
        <li>建议先使用"验证SQL"功能检查语法</li>
      </ul>
    </div>
    `,
    '多条SQL使用帮助',
    {
      dangerouslyUseHTMLString: true,
      customClass: 'sql-help-dialog'
    }
  )
}

// 保存按钮配置
const saveButtonConfig = async () => {
  if (!currentButtonConfig.value) {
    ElMessage.error('未找到对应的按钮')
    return
  }

  const button = currentButtonConfig.value
  const typeCode = button.typeCode

  try {
    // 新增/编辑按钮首次保存时自动配置 formFields（删除和导出按钮不自动配置）
    if (['ButtonType_AddButton', 'ButtonType_EditButton'].includes(typeCode)) {
      const originalButton = getCurrentOriginalButton()
      const isFirstTimeConfig = !originalButton?.formFields || originalButton.formFields.trim() === ''
      const isCurrentEmpty = !button.formFields || button.formFields.trim() === ''

      if (isFirstTimeConfig && isCurrentEmpty) {
        // 首次配置且当前为空，自动从列配置加载
        autoLoadFormFieldsForButton(button)
      }
    }

    // 保存配置类型
    button.buttonConfigType = buttonConfigType.value

    if (buttonConfigType.value === 'sql') {
      // 保存SQL配置
      if (!editableButtonSql.value) {
        ElMessage.error('请输入SQL语句')
        return
      }
      button.sqlText = editableButtonSql.value
      // 如果是弹窗配置页面，同步SQL到pageConfig
      if (button.pageType === 'configPage' && button.pageConfig) {
        button.pageConfig.sqlText = editableButtonSql.value
      }
      // SQL配置时，清空页面和API相关参数（除非是configPage）
      if (button.pageType !== 'configPage') {
        button.pageType = ''
        button.pageValue = ''
        button.pageConfig = undefined
      }
      button.apiUrl = ''
      button.apiMethod = ''
      button.apiParams = ''

      // 更新原按钮配置
      updateOriginalButtonFromConfig(button)
      ElMessage.success('SQL配置已保存')
    } else if (buttonConfigType.value === 'api') {
      // 保存API配置
      if (!editableButtonApiUrl.value || !editableButtonApiUrl.value.trim()) {
        ElMessage.error('请输入API地址')
        return
      }
      button.apiUrl = editableButtonApiUrl.value.trim()
      button.apiMethod = editableButtonApiMethod.value
      button.apiParams = editableButtonApiParams.value
      // API配置时，清空页面和SQL相关参数
      button.pageType = ''
      button.pageValue = ''
      button.pageConfig = undefined
      button.sqlText = ''

      // 更新原按钮配置
      updateOriginalButtonFromConfig(button)
      ElMessage.success('API配置已保存')
    } else if (buttonConfigType.value === 'procedure') {
      // 保存存储过程配置
      // 直接从 currentButtonConfig 读取值，因为 button 就是 currentButtonConfig.value

      const procedureName = currentButtonConfig.value.procedureName?.trim() || ''
      if (!procedureName) {
        ElMessage.error('请输入存储过程名称')
        return
      }

      // 显式设置值到 button 对象
      button.procedureName = procedureName
      button.procedureReturnType = currentButtonConfig.value.procedureReturnType || 'resultSet'

      // 根据配置模式保存参数
      if (procedureConfigMode.value === 'simple') {
        // 简单模式：将参数占位符保存到 procedureParams（格式化为JSON）
        const params = simpleProcedureParams.value.split(',')
          .map(p => p.trim())
          .filter(p => p)
          .map(p => ({
            name: p.replace(/^[#{]+|[}]+$/g, ''),
            type: 'IN',
            dataType: 'VARCHAR',
            value: p
          }))
        button.procedureParams = JSON.stringify(params)
      } else {
        // 高级模式：直接使用 procedureParams
        button.procedureParams = currentButtonConfig.value.procedureParams || '[]'
      }


      // 存储过程配置时，清空页面和SQL、API相关参数
      button.pageType = ''
      button.pageValue = ''
      button.pageConfig = undefined
      button.sqlText = ''
      button.apiUrl = ''
      button.apiMethod = ''
      button.apiParams = ''

      // 更新原按钮配置
      updateOriginalButtonFromConfig(button)
      ElMessage.success('存储过程配置已保存')
    } else {
      // 页面配置

      // 页面配置时，清空SQL和API相关参数
      button.sqlText = ''
      button.apiUrl = ''
      button.apiMethod = ''
      button.apiParams = ''

      // 根据按钮配置类型决定是否保留 pageConfig
      if (buttonConfigType.value === 'page') {
        // 页面配置类型：保留 pageConfig
        // 确保 pageType 为 configPage
        if (button.pageType !== 'configPage') {
          button.pageType = 'configPage'
        }
      } else {
        // SQL 或 API 配置类型：清空 pageConfig
        button.pageConfig = undefined
      }

      // 更新原按钮配置
      updateOriginalButtonFromConfig(button)

      ElMessage.success('页面配置已保存')
    }

    // 确保所有字段都存在（即使为空）
    button.id = button.id || undefined
    button.buttonCode = button.buttonCode || ''
    button.buttonName = button.buttonName || ''
    button.icon = button.icon || ''
    button.typeCode = button.typeCode || ''
    button.menuPositionCode = button.menuPositionCode || undefined
    button.sortNumber = button.sortNumber || 0
    button.pageType = button.pageType || ''
    button.pageValue = button.pageValue || ''
    button.pageConfig = button.pageConfig || undefined
    button.sqlText = button.sqlText || ''
    button.apiUrl = button.apiUrl || ''
    button.apiMethod = button.apiMethod || ''
    button.apiParams = button.apiParams || ''
    // 存储过程相关字段 - 只有在 procedure 配置类型时才保存
    if (button.buttonConfigType === 'procedure') {
      button.procedureName = button.procedureName || ''
      button.procedureParams = button.procedureParams || '[]'
      button.procedureReturnType = button.procedureReturnType || 'resultSet'
    } else {
      delete button.procedureName
      delete button.procedureParams
      delete button.procedureReturnType
    }
    button.formFields = button.formFields || ''

    buttonConfigDialogVisible.value = false
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

// 更新原始按钮配置
const updateOriginalButtonFromConfig = (button: any) => {
  // 使用通用清理函数，自动过滤 Vue 内部属性和废弃字段
  const cleanButton = { ...button }
  if (cleanButton.formFields) {
    try {
      const formFields = JSON.parse(cleanButton.formFields)
      if (Array.isArray(formFields)) {
        const cleanedFields = formFields.map(field => cleanObject(field))
        cleanButton.formFields = JSON.stringify(cleanedFields)
      }
    } catch (e) {
      console.error('清理formFields失败:', e)
    }
  }

  if (currentDetailTableIndex.value === -2 && currentButtonConfig.value.pageConfig?.buttonList) {
    // 弹窗页面中的按钮：更新 pageConfig.buttonList 中的原按钮
    const originalButtonIndex = currentButtonConfig.value.pageConfig.buttonList.findIndex(
      (btn: any) => btn.buttonCode === button.buttonCode || btn === currentButtonConfig.value
    )
    if (originalButtonIndex >= 0) {
      Object.assign(currentButtonConfig.value.pageConfig.buttonList[originalButtonIndex], cleanButton)
    }
  } else if (currentDetailTableIndex.value === -1) {
    // 主表按钮：更新 buttonList 中的原按钮
    const originalButtonIndex = buttonList.value.findIndex(
      (btn: any) => btn.buttonCode === button.buttonCode || btn === currentButtonConfig.value
    )
    if (originalButtonIndex >= 0) {
      Object.assign(buttonList.value[originalButtonIndex], cleanButton)
    } else {
    }
  } else if (currentDetailTableIndex.value >= 0) {
    // 从表按钮：更新 detailTables 中的原按钮
    const table = detailTables.value[currentDetailTableIndex.value]
    if (table && table.buttonList) {
      const originalButtonIndex = table.buttonList.findIndex(
        (btn: any) => btn.buttonCode === button.buttonCode || btn === currentButtonConfig.value
      )
      if (originalButtonIndex >= 0) {
        Object.assign(table.buttonList[originalButtonIndex], cleanButton)
      }
    }
  }
}

// ==================== 嵌套对话框（弹窗页面按钮配置）函数 ====================

/**
 * 获取弹窗页面当前编辑的按钮的原始配置
 * 用于判断是否为首次配置
 */
const getCurrentNestedOriginalButton = () => {
  if (!nestedButtonConfig.value?.buttonCode) return null

  const button = nestedButtonConfig.value
  let buttonList: any[]

  // 判断是主表按钮还是从表按钮
  if (nestedButtonDetailTableIndex.value >= 0) {
    // 从表按钮
    if (!currentButtonConfig.value.pageConfig?.detailTables) return null
    const detailTable = currentButtonConfig.value.pageConfig.detailTables[nestedButtonDetailTableIndex.value]
    if (!detailTable?.buttonList) return null
    buttonList = detailTable.buttonList
  } else {
    // 主表按钮
    if (!currentButtonConfig.value.pageConfig?.buttonList) return null
    buttonList = currentButtonConfig.value.pageConfig.buttonList
  }

  return buttonList.find((btn: any) => btn.buttonCode === button.buttonCode)
}

// 清空嵌套对话框按钮配置
const clearNestedButtonConfig = () => {
  if (!nestedButtonConfig.value) return

  const button = nestedButtonConfig.value
  // 清空所有配置字段，但保留字段结构
  button.sqlText = ''
  button.apiUrl = ''
  button.apiMethod = ''
  button.apiParams = ''

  editableNestedButtonSql.value = ''
  editableNestedButtonApiUrl.value = ''
  editableNestedButtonApiMethod.value = 'POST'
  editableNestedButtonApiParams.value = ''

  ElMessage.success('配置已清空')
}

// 复制嵌套对话框按钮SQL
/**
 * 用户主动触发：根据当前表单字段配置重新生成弹窗页面按钮的 SQL，覆盖 editableNestedButtonSql。
 * 会弹出确认框，因为此操作会覆盖用户手动修改过的 SQL 内容（如 WHERE 后的额外条件）。
 * 与主表/从表按钮的 regenerateSqlFromFields 行为一致。
 */
const regenerateNestedSqlFromFields = async () => {
  if (!nestedButtonConfig.value) {
    ElMessage.warning('请先选择按钮')
    return
  }
  try {
    await ElMessageBox.confirm(
      '将根据当前表单字段配置重新生成 SQL，这会覆盖现有的 SQL 内容（包括你手动添加的 WHERE 条件等）。是否继续？',
      '从字段生成SQL',
      {
        confirmButtonText: '确定生成',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    const newSql = generateNestedButtonSql(nestedButtonConfig.value)
    if (!newSql || newSql.startsWith('--')) {
      ElMessage.warning(newSql || '无法生成SQL，请检查字段配置')
      return
    }
    editableNestedButtonSql.value = newSql
    ElMessage.success('已根据字段配置生成SQL')
  } catch {
    // 用户取消，不做任何操作
  }
}

const copyNestedButtonSql = async () => {
  if (!editableNestedButtonSql.value) return

  try {
    await navigator.clipboard.writeText(editableNestedButtonSql.value)
    ElMessage.success('SQL已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败,请手动复制')
  }
}

// 保存嵌套对话框按钮配置
const saveNestedButtonConfig = async () => {
  if (!nestedButtonConfig.value) {
    ElMessage.error('未找到对应的按钮')
    return
  }

  const button = nestedButtonConfig.value
  let targetButton: any
  let buttonList: any[]

  // 判断是主表按钮还是从表按钮
  if (nestedButtonDetailTableIndex.value >= 0) {
    // 从表按钮
    if (!currentButtonConfig.value.pageConfig?.detailTables) {
      ElMessage.error('未找到从表配置')
      return
    }
    const detailTable = currentButtonConfig.value.pageConfig.detailTables[nestedButtonDetailTableIndex.value]
    if (!detailTable?.buttonList) {
      ElMessage.error('未找到从表按钮列表')
      return
    }
    buttonList = detailTable.buttonList
    targetButton = buttonList[nestedButtonIndex.value]
  } else {
    // 主表按钮
    if (nestedButtonIndex.value < 0 || !currentButtonConfig.value.pageConfig?.buttonList) {
      ElMessage.error('未找到父级按钮列表')
      return
    }
    buttonList = currentButtonConfig.value.pageConfig.buttonList
    targetButton = buttonList[nestedButtonIndex.value]
  }

  if (!targetButton) {
    ElMessage.error('未找到目标按钮')
    return
  }

  try {
    const typeCode = button.typeCode

    // 新增/编辑按钮首次保存时自动配置 formFields（删除和导出按钮不自动配置）
    if (['ButtonType_AddButton', 'ButtonType_EditButton'].includes(typeCode)) {
      const originalButton = getCurrentNestedOriginalButton()
      const isFirstTimeConfig = !originalButton?.formFields || originalButton.formFields.trim() === ''
      const isCurrentEmpty = !button.formFields || button.formFields.trim() === ''

      if (isFirstTimeConfig && isCurrentEmpty) {
        // 首次配置且当前为空，自动从列配置加载
        autoLoadNestedButtonFormFields(button)
      }
    }

    // 保存配置类型
    button.buttonConfigType = nestedButtonConfigType.value

    if (nestedButtonConfigType.value === 'sql') {
      // 保存SQL配置
      if (!editableNestedButtonSql.value) {
        ElMessage.error('请输入SQL语句')
        return
      }
      button.sqlText = editableNestedButtonSql.value
      button.apiUrl = ''
      button.apiMethod = ''
      button.apiParams = ''
      ElMessage.success('SQL配置已保存')
    } else if (nestedButtonConfigType.value === 'api') {
      // 保存API配置
      if (!editableNestedButtonApiUrl.value || !editableNestedButtonApiUrl.value.trim()) {
        ElMessage.error('请输入API地址')
        return
      }
      button.apiUrl = editableNestedButtonApiUrl.value.trim()
      button.apiMethod = editableNestedButtonApiMethod.value
      button.apiParams = editableNestedButtonApiParams.value
      button.sqlText = ''
      ElMessage.success('API配置已保存')
    } else if (nestedButtonConfigType.value === 'page') {
      // 保存页面配置
      button.pageConfig = button.pageConfig || {}
      button.pageConfig.sqlText = editableNestedButtonSql.value
      ElMessage.success('页面配置已保存')
    }

    // 确保所有字段都存在（即使为空）
    button.id = button.id || undefined
    button.buttonCode = button.buttonCode || ''
    button.buttonName = button.buttonName || ''
    button.icon = button.icon || ''
    button.typeCode = button.typeCode || ''
    button.menuPositionCode = button.menuPositionCode || undefined
    button.sortNumber = button.sortNumber || 0
    button.pageType = button.pageType || ''
    button.pageValue = button.pageValue || ''
    button.pageConfig = button.pageConfig || undefined

    // 使用通用清理函数，自动过滤 Vue 内部属性和废弃字段
    if (button.formFields) {
      try {
        const formFields = JSON.parse(button.formFields)
        if (Array.isArray(formFields)) {
          const cleanedFields = formFields.map(field => cleanObject(field))
          button.formFields = JSON.stringify(cleanedFields)
        }
      } catch (e) {
        console.error('清理formFields失败:', e)
      }
    }

    // 更新父级列表中的按钮
    Object.assign(targetButton, button)

    // 关闭嵌套对话框
    nestedButtonConfigDialogVisible.value = false
    nestedButtonDetailTableIndex.value = -1 // 重置从表索引
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

// 弹窗页面列操作
const addButtonPageColumn = () => {
  if (!currentButtonConfig.value.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }
  if (!currentButtonConfig.value.pageConfig.columnList) {
    currentButtonConfig.value.pageConfig.columnList = []
  }
  currentButtonConfig.value.pageConfig.columnList.push({
    field: '',
    columnName: '',
    controlTypeCode: 'ControlType_String',
    width: '',
    dataSource: '',
    isPrimaryKey: false,
    isHidden: false,
    isSearchable: false,
    isFuzzySearchable: false
  })
}

const removeButtonPageColumn = (index: number) => {
  currentButtonConfig.value.pageConfig?.columnList?.splice(index, 1)
}

// const editButtonPageColumn = (_index: number) => {
//   ElMessage.info('列编辑功能：可直接在表格中编辑列信息')
// }

// 弹窗页面按钮操作
const addButtonPageButton = () => {
  if (!currentButtonConfig.value.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }
  if (!currentButtonConfig.value.pageConfig.buttonList) {
    currentButtonConfig.value.pageConfig.buttonList = []
  }
  const maxSortNumber = currentButtonConfig.value.pageConfig.buttonList.length > 0
    ? Math.max(...currentButtonConfig.value.pageConfig.buttonList.map((btn: any) => btn.sortNumber || 0))
    : 0
  currentButtonConfig.value.pageConfig.buttonList.push({
    id: undefined,
    buttonCode: `btn_page_operation_${Date.now()}`,
    buttonName: '',
    icon: '',
    typeCode: 'ButtonType_OperationButton',
    sortNumber: maxSortNumber + 1,
    menuPositionCode: 'MenuPosition_ButtonBar',
    pageType: '',
    pageValue: '',
    sqlText: '',
    apiUrl: '',
    apiMethod: '',
    apiParams: '',
    // 自定义操作按钮配置字段
    showForm: false,
    selectionMode: 'none',
    formDialogTitle: '',
    formSubmitText: '',
    colorType: ''
  })
}

const removeButtonPageButton = (index: number) => {
  currentButtonConfig.value.pageConfig?.buttonList?.splice(index, 1)
}

// 按钮字段映射操作
const addButtonFieldMapping = () => {
  if (!currentButtonConfig.value.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }
  if (!currentButtonConfig.value.pageConfig.buttonFieldMapping) {
    currentButtonConfig.value.pageConfig.buttonFieldMapping = []
  }
  currentButtonConfig.value.pageConfig.buttonFieldMapping.push({
    sourceField: '',
    targetParam: '',
    valueType: 'field',
    constantValue: ''
  })
}

const removeButtonFieldMapping = (index: number) => {
  currentButtonConfig.value.pageConfig?.buttonFieldMapping?.splice(index, 1)
}

// 根据SQL生成列配置
const generateColumnsFromButtonPageSql = async () => {
  const sqlText = currentButtonConfig.value?.pageConfig?.sqlText
  if (!sqlText || !sqlText.trim()) {
    ElMessage.warning('请先输入SQL查询语句')
    return
  }

  // 检查SQL语句是否以分号结尾
  const trimmedSql = sqlText.trim()
  if (trimmedSql.endsWith(';') || trimmedSql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号(; 或 ；)结尾，请删除末尾的分号后再生成配置')
    return
  }

  try {
    const res = await menuApi.generateColumnsFromSql(sqlText)

    if (!currentButtonConfig.value.pageConfig) {
      currentButtonConfig.value.pageConfig = {}
    }
    if (!currentButtonConfig.value.pageConfig.columnList) {
      currentButtonConfig.value.pageConfig.columnList = []
    }

    // 创建现有列配置的映射
    const existingColumnMap = new Map<string, any>()
    currentButtonConfig.value.pageConfig.columnList.forEach((col: any) => {
      existingColumnMap.set(col.field, col)
    })

    // 智能合并
    const mergedColumns: any[] = []
    const newFields = new Set<string>()

    res.forEach((newCol: any) => {
      const fieldName = newCol.field
      newFields.add(fieldName)

      const existingCol = existingColumnMap.get(fieldName)

      if (existingCol) {
        mergedColumns.push({
          ...existingCol
        })
      } else {
        const fieldNameLower = newCol.field.toLowerCase()
        const isSystemField = ['id', 'status', 'deleted', 'create_time', 'create_by', 'update_time', 'update_by', 'remark'].includes(fieldNameLower)

        let defaultControlType = 'ControlType_String'
        if (fieldNameLower === 'status' || fieldNameLower === 'deleted') {
          defaultControlType = 'ControlType_Boolean'
        } else if (fieldNameLower === 'create_time' || fieldNameLower === 'update_time') {
          defaultControlType = 'ControlType_DateTime'
        }

        // 自动设置主键：如果是 id 字段，默认标记为主键
        const isPrimaryKey = fieldNameLower === 'id'

        // 系统字段默认列名映射
        const systemFieldNameMap: Record<string, string> = {
          id: 'ID',
          create_time: '创建时间',
          create_by: '创建人',
          update_time: '更新时间',
          update_by: '更新人',
          deleted: '删除标记',
          status: '状态',
          remark: '备注'
        }

        mergedColumns.push({
          field: newCol.field,
          columnName: newCol.columnName || systemFieldNameMap[fieldNameLower] || '',
          width: newCol.width || '',
          controlTypeCode: newCol.controlTypeCode || defaultControlType,
          dataSource: newCol.dataSource || '',
          isPrimaryKey: isPrimaryKey,
          isHidden: isSystemField,
          isSearchable: newCol.isSearchable || false,
          isFuzzySearchable: newCol.isFuzzySearchable || false
        })
      }
    })

    currentButtonConfig.value.pageConfig.columnList = mergedColumns

    const preservedCount = Array.from(existingColumnMap.keys()).filter(field => newFields.has(field)).length
    const addedCount = Math.max(0, res.length - preservedCount)

    ElMessage.success(`列配置更新成功! 共 ${res.length} 列 (保留 ${preservedCount} 列配置, 新增 ${addedCount} 列)`)
  } catch (error: any) {
    ElMessage.error(error.message || '生成列配置失败')
  }
}

// 弹窗页面列上移
const moveUpButtonPageColumn = (index: number) => {
  if (index > 0 && currentButtonConfig.value.pageConfig?.columnList) {
    const list = currentButtonConfig.value.pageConfig.columnList
    const temp = list[index]
    list[index] = list[index - 1]
    list[index - 1] = temp
  }
}

// 弹窗页面列下移
const moveDownButtonPageColumn = (index: number) => {
  const list = currentButtonConfig.value.pageConfig?.columnList
  if (list && index < list.length - 1) {
    const temp = list[index]
    list[index] = list[index + 1]
    list[index + 1] = temp
  }
}

// 弹窗页面按钮上移
const moveUpButtonPageButton = (index: number) => {
  if (index > 0 && currentButtonConfig.value.pageConfig?.buttonList) {
    const list = currentButtonConfig.value.pageConfig.buttonList
    const temp = list[index]
    list[index] = list[index - 1]
    list[index - 1] = temp
  }
}

// 弹窗页面按钮下移
const moveDownButtonPageButton = (index: number) => {
  const list = currentButtonConfig.value.pageConfig?.buttonList
  if (list && index < list.length - 1) {
    const temp = list[index]
    list[index] = list[index + 1]
    list[index + 1] = temp
  }
}

// 打开弹窗页面数据源配置对话框
const openButtonPageDataSourceDialog = async (columnIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.columnList) {
    ElMessage.warning('未找到列配置')
    return
  }

  const column = currentButtonConfig.value.pageConfig.columnList[columnIndex]
  if (!column) {
    ElMessage.warning('未找到对应的列')
    return
  }

  currentColumn.value = column
  currentColumnField.value = column.field || '未命名字段'

  // 加载数据字典列表
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getAllDictTypes() as any
    dictTypes.value = data
  } catch (error) {
    ElMessage.error('加载数据字典失败')
  }

  // 解析已有的数据源配置
  const dataSource = column.dataSource || ''
  if (dataSource.startsWith('DIC:')) {
    // 数据字典类型
    const dictId = parseInt(dataSource.substring(4))
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = String(dictId)
    dataSourceForm.sql = ''

    // 加载字典项
    if (dictId) {
      loadDictItems(String(dictId))
    }
  } else if (dataSource.startsWith('SQL:')) {
    // SQL类型
    dataSourceForm.type = 'sql'
    dataSourceForm.sql = dataSource.substring(4)
    dataSourceForm.dictTypeId = null
  } else {
    // 默认数据字典类型
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = ''
  }

  dataSourceDialogVisible.value = true
}

// 打开弹窗页面表格设置对话框
const openButtonPageTableSettings = () => {
  if (!currentButtonConfig.value.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }

  // 设置目标为弹窗页面
  tableSettingsTarget.value = 'master' // 复用主表设置的模式
  tableSettingsDetailIndex.value = -3 // 标记为弹窗页面的表格设置

  // 使用弹窗页面的配置
  currentTableSettings.value = {
    enableCheckbox: currentButtonConfig.value.pageConfig.enableCheckbox ?? 0,
    enablePagination: currentButtonConfig.value.pageConfig.enablePagination ?? 1,
    defaultPageSize: currentButtonConfig.value.pageConfig.defaultPageSize || 20,
    sortField: currentButtonConfig.value.pageConfig.sortField || '',
    sortOrder: currentButtonConfig.value.pageConfig.sortOrder || 'ASC'
  }

  showTableSettingsDialog.value = true
}

// 打开弹窗页面的按钮配置对话框
const openButtonPageButtonConfigDialog = (buttonIndex: number) => {
  if (buttonIndex < 0 || !currentButtonConfig.value.pageConfig?.buttonList) {
    ElMessage.warning('未找到对应的按钮')
    return
  }

  const button = currentButtonConfig.value.pageConfig.buttonList[buttonIndex]

  // 保存按钮配置和索引
  nestedButtonConfig.value = { ...button }

  // 使用通用清理函数，自动过滤 Vue 内部属性和废弃字段
  if (nestedButtonConfig.value.formFields) {
    try {
      const formFields = JSON.parse(nestedButtonConfig.value.formFields)
      if (Array.isArray(formFields)) {
        const cleanedFields = formFields.map(field => cleanObject(field))
        nestedButtonConfig.value.formFields = JSON.stringify(cleanedFields, null, 2)
      }
    } catch (e) {
      console.error('清理formFields失败:', e)
    }
  }

  nestedButtonIndex.value = buttonIndex
  nestedButtonDetailTableIndex.value = -2 // 标记为弹窗页面中的按钮

  // 判断配置类型并初始化对应的编辑变量
  if (button.apiUrl && button.apiUrl.trim()) {
    nestedButtonConfigType.value = 'api'
    editableNestedButtonApiUrl.value = button.apiUrl || ''
    editableNestedButtonApiMethod.value = button.apiMethod || 'POST'
    editableNestedButtonApiParams.value = button.apiParams || ''
    editableNestedButtonSql.value = ''
  } else if (button.buttonConfigType === 'procedure') {
    nestedButtonConfigType.value = 'procedure'
    // 初始化存储过程配置
    if (button.procedureParams && button.procedureParams !== '[]') {
      try {
        const params = JSON.parse(button.procedureParams)
        const isSimpleMode = params.every((p: any) =>
          p.name && p.type && p.dataType && p.value && p.value.startsWith('#')
        )
        if (isSimpleMode) {
          nestedProcedureConfigMode.value = 'simple'
          nestedSimpleProcedureParams.value = params.map((p: any) => p.value).join(', ')
        } else {
          nestedProcedureConfigMode.value = 'advanced'
        }
      } catch (e) {
        nestedProcedureConfigMode.value = 'simple'
        nestedSimpleProcedureParams.value = ''
      }
    } else {
      nestedProcedureConfigMode.value = 'simple'
      nestedSimpleProcedureParams.value = ''
    }
    editableNestedButtonSql.value = ''
    editableNestedButtonApiUrl.value = ''
    editableNestedButtonApiMethod.value = 'POST'
    editableNestedButtonApiParams.value = ''
  } else {
    nestedButtonConfigType.value = 'sql'
    // 初始化 SQL 编辑框的值，优先使用已有的 sqlText，如果没有则自动生成
    const existingSql = button.sqlText || ''
    editableNestedButtonSql.value = existingSql || generateNestedButtonSql(button)
    editableNestedButtonApiUrl.value = ''
    editableNestedButtonApiMethod.value = 'POST'
    editableNestedButtonApiParams.value = ''
  }

  // 打开嵌套对话框
  nestedButtonConfigDialogVisible.value = true
}

// 生成弹窗页面默认按钮
const generateButtonPageDefaultButtons = () => {
  // 确保弹窗页面配置存在
  if (!currentButtonConfig.value?.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }

  const pageConfig = currentButtonConfig.value.pageConfig

  // 确保按钮列表存在
  if (!pageConfig.buttonList) {
    pageConfig.buttonList = []
  }

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = pageConfig.tableName
  if (!tableName) {
    tableName = extractTableName(pageConfig.sqlText || '')
  }

  if (!tableName || tableName === 'table_name') {
    ElMessage.warning('请先配置数据库表名或在数据源标签页配置SQL语句')
    return
  }

  // 从列配置中查找主键字段
  const primaryKeyColumn = (pageConfig.columnList || []).find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id'

  // 从列配置中获取可编辑的字段（排除系统字段、隐藏字段、只读字段和主键字段）
  const editableColumns = (pageConfig.columnList || []).filter((col: any) => {
    const isPrimaryKey = col.isPrimaryKey === true
    return !isPrimaryKey && col.isHidden !== true && col.isReadonly !== true
  })

  // 生成字段列表字符串（新增时需要包含主键字段）
  const fieldNames = editableColumns.map((col: any) => col.field).filter(Boolean)

  // 新增按钮：主键字段 + 其他可编辑字段
  const addFieldNames = primaryKeyField ? [primaryKeyField, ...fieldNames] : fieldNames
  const addFieldsStr = addFieldNames.length > 0 ? addFieldNames.join(',\n    ') : '字段1, 字段2, 字段3'
  const addValuesStr = addFieldNames.length > 0 ? addFieldNames.map((f: any) => `#{${f}}`).join(',\n    ') : '#{字段1}, #{字段2}, #{字段3}'

  // 编辑/删除/查看按钮：只需要其他可编辑字段，WHERE条件使用主键
  const setStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `${f} = #{${f}}`).join(',\n    ') : '字段1 = #{字段1}, 字段2 = #{字段2}'
  // 编辑按钮使用单条记录，使用 =
  const whereClause = `WHERE ${primaryKeyField} = #{${primaryKeyField}};`
  // 删除按钮使用 IN 子句，支持批量操作，单条和多条性能一样
  const whereStr = `WHERE ${primaryKeyField} IN (#{${primaryKeyField}});`

  // 检查是否已经有默认按钮
  const buttonList = pageConfig.buttonList
  const hasAddButton = buttonList.some((btn: any) => btn.typeCode === 'ButtonType_AddButton')
  const hasEditButton = buttonList.some((btn: any) => btn.typeCode === 'ButtonType_EditButton')
  const hasDeleteButton = buttonList.some((btn: any) => btn.typeCode === 'ButtonType_DeleteButton')
  const hasExportButton = buttonList.some((btn: any) => btn.typeCode === 'ButtonType_ExportButton')
  const hasOperationButton = buttonList.some((btn: any) => btn.typeCode === 'ButtonType_OperationButton')

  const maxSortNumber = buttonList.length > 0 ? Math.max(...buttonList.map((btn: any) => btn.sortNumber || 0)) : 0

  if (!hasAddButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_add',
      buttonName: '新增',
      icon: 'Plus',
      typeCode: 'ButtonType_AddButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: maxSortNumber + 1,
      pageType: '',
      pageValue: '',
      sqlText: `INSERT INTO ${tableName} (\n    ${addFieldsStr}\n)\nVALUES (\n    ${addValuesStr}\n);`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    })
  }

  if (!hasEditButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_edit',
      buttonName: '编辑',
      icon: 'Edit',
      typeCode: 'ButtonType_EditButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: maxSortNumber + 2,
      pageType: '',
      pageValue: '',
      sqlText: `UPDATE ${tableName}\nSET\n    ${setStr}\n${whereClause}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'primary'
    })
  }

  if (!hasDeleteButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_delete',
      buttonName: '删除',
      icon: 'Delete',
      typeCode: 'ButtonType_DeleteButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: maxSortNumber + 3,
      pageType: '',
      pageValue: '',
      sqlText: `DELETE FROM ${tableName}\n${whereStr}`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'danger'
    })
  }

  if (!hasExportButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_export',
      buttonName: '导出',
      icon: 'Download',
      typeCode: 'ButtonType_ExportButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: maxSortNumber + 4,
      pageType: '',
      pageValue: '',
      sqlText: `SELECT * FROM ${tableName};`,
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      colorType: 'success'
    })
  }

  if (!hasExportButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_export',
      buttonName: '导出',
      icon: 'Download',
      typeCode: 'ButtonType_ExportButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: maxSortNumber + 5,
      pageType: '',
      pageValue: '',
      sqlText: `SELECT * FROM ${tableName};`,
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    })
  }

  if (!hasOperationButton) {
    buttonList.push({
      id: undefined,
      buttonCode: 'btn_page_custom',
      buttonName: '自定义操作',
      icon: 'Operation',
      typeCode: 'ButtonType_OperationButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: maxSortNumber + 6,
      pageType: '',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: ''
    })
  }

  ElMessage.success(`已生成默认按钮（共4个：新增、编辑、删除、导出、自定义操作）`)
}

// ==================== 弹窗页面从表管理方法 ====================

// 添加弹窗页面从表
const addButtonPageDetailTable = () => {
  if (!currentButtonConfig.value.pageConfig) {
    currentButtonConfig.value.pageConfig = {}
  }
  if (!currentButtonConfig.value.pageConfig.detailTables) {
    currentButtonConfig.value.pageConfig.detailTables = []
  }

  currentButtonConfig.value.pageConfig.detailTables.push({
    tableLabel: '',
    tableName: '',
    sqlText: '',
    dataMapping: [],
    columnList: [],
    buttonList: [],
    activeTab: 'info'
  })

  // 切换到新添加的从表Tab，让用户可以立即配置
  const newIndex = currentButtonConfig.value.pageConfig.detailTables.length - 1
  buttonPageMasterTab.value = `detail-${newIndex}`

  ElMessage.success('从表添加成功')
}

// 删除弹窗页面从表
const removeButtonPageDetailTable = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  currentButtonConfig.value.pageConfig.detailTables.splice(detailIndex, 1)

  // 如果删除后没有从表了，切换到主表Tab
  if (currentButtonConfig.value.pageConfig.detailTables.length === 0) {
    buttonPageMasterTab.value = 'master'
  } else if (buttonPageMasterTab.value === `detail-${detailIndex}`) {
    // 如果删除的是当前Tab，切换到前一个Tab
    buttonPageMasterTab.value = 'add-detail'
  }

  ElMessage.success('从表删除成功')
}

// 处理从表Tab关闭事件（由el-tabs的@tab-remove触发）
const handleButtonPageDetailTabRemove = (targetName: string) => {
  // targetName格式为 "detail-0", "detail-1" 等
  if (targetName && targetName.startsWith('detail-')) {
    const detailIndex = parseInt(targetName.replace('detail-', ''))
    removeButtonPageDetailTable(detailIndex)
  }
}

// 添加弹窗页面从表数据映射
const addButtonPageDetailDataMapping = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable) {
    if (!detailTable.dataMapping) {
      detailTable.dataMapping = []
    }
    detailTable.dataMapping.push({
      sourceField: '',
      targetField: '',
      description: ''
    })
  }
}

// 删除弹窗页面从表数据映射
const removeButtonPageDetailDataMapping = (detailIndex: number, mappingIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.dataMapping) {
    detailTable.dataMapping.splice(mappingIndex, 1)
  }
}

// 清空弹窗页面从表数据映射
const clearButtonPageDetailDataMapping = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable) {
    detailTable.dataMapping = []
  }
  ElMessage.success('映射配置已清空')
}

// 添加弹窗页面从表列
const addButtonPageDetailColumn = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable) {
    if (!detailTable.columnList) {
      detailTable.columnList = []
    }
    detailTable.columnList.push({
      field: '',
      columnName: '',
      width: '',
      controlTypeCode: 'ControlType_String',
      dataSource: '',
      isPrimaryKey: false,
      isHidden: false,
      isReadonly: false,
      isSearchable: false,
      isFuzzySearchable: false,
      isRequired: false,
      hiddenInForm: false,
      validationRules: undefined
    })
  }
}

// 删除弹窗页面从表列
const removeButtonPageDetailColumn = (detailIndex: number, columnIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.columnList) {
    detailTable.columnList.splice(columnIndex, 1)
  }
}

// 根据SQL生成弹窗页面从表列配置
const generateButtonPageDetailColumnsFromSql = async (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (!detailTable || !detailTable.sqlText) {
    ElMessage.warning('请先输入SQL语句')
    return
  }

  // 检查SQL语句是否以分号结尾（包括中文分号和英文分号）
  const trimmedSql = detailTable.sqlText.trim()
  if (trimmedSql.endsWith(';') || trimmedSql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号(; 或 ；)结尾，请删除末尾的分号后再生成配置')
    return
  }

  try {
    const res = await menuApi.generateColumnsFromSql(detailTable.sqlText)

    if (!res || !Array.isArray(res) || res.length === 0) {
      ElMessage.warning('SQL未返回字段信息，请检查SQL语句')
      return
    }

    // 获取现有列配置映射（用于保留已配置的列信息）
    const existingColumnMap = new Map()
    if (detailTable.columnList) {
      detailTable.columnList.forEach((col: any) => {
        if (col.field) {
          existingColumnMap.set(col.field, col)
        }
      })
    }

    const newFields = new Set(res.map((r: any) => r.field))
    const mergedColumns: any[] = []

    res.forEach((newCol: any) => {
      const fieldName = newCol.field || newCol.Field || ''
      const fieldNameLower = fieldName.toLowerCase()

      // 保留现有配置
      if (existingColumnMap.has(fieldName)) {
        const existingCol = existingColumnMap.get(fieldName)
        mergedColumns.push(existingCol)
        return
      }

      // 系统字段识别
      const isSystemField = ['id', 'create_time', 'create_by', 'update_time', 'update_by', 'deleted'].includes(fieldNameLower)
      const isPrimaryKey = fieldNameLower === 'id'

      // 根据数据类型推断控件类型
      const mysqlType = (newCol.type || '').toLowerCase()
      let defaultControlType = 'ControlType_String'

      if (mysqlType.includes('int') || mysqlType.includes('decimal') || mysqlType.includes('double') || mysqlType.includes('float')) {
        defaultControlType = 'ControlType_Number'
      } else if (mysqlType.includes('date')) {
        defaultControlType = mysqlType.includes('datetime') || mysqlType.includes('timestamp') ? 'ControlType_DateTime' : 'ControlType_Date'
      } else if (mysqlType.includes('bit') || mysqlType.includes('tinyint(1)')) {
        defaultControlType = 'ControlType_Boolean'
      }

      // 系统字段名映射
      const systemFieldNameMap: Record<string, string> = {
        id: 'ID',
        name: '名称',
        code: '编码',
        create_time: '创建时间',
        create_by: '创建人',
        update_time: '更新时间',
        update_by: '更新人',
        deleted: '删除标记',
        status: '状态',
        remark: '备注'
      }

      mergedColumns.push({
        field: fieldName,
        columnName: newCol.columnName || systemFieldNameMap[fieldNameLower] || '',
        width: newCol.width || '',
        controlTypeCode: newCol.controlTypeCode || defaultControlType,
        dataSource: newCol.dataSource || '',
        isPrimaryKey: isPrimaryKey,
        isHidden: isSystemField,
        isSearchable: newCol.isSearchable || false,
        isFuzzySearchable: newCol.isFuzzySearchable || false
      })
    })

    detailTable.columnList = mergedColumns

    const preservedCount = Array.from(existingColumnMap.keys()).filter(field => newFields.has(field)).length
    const addedCount = Math.max(0, res.length - preservedCount)

    ElMessage.success(`从表列配置更新成功! 共 ${res.length} 列 (保留 ${preservedCount} 列配置, 新增 ${addedCount} 列)`)
  } catch (error: any) {
    ElMessage.error(error.message || '生成列配置失败')
  }
}

// 弹窗页面从表列上移
const moveUpButtonPageDetailColumn = (detailIndex: number, columnIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return
  if (columnIndex === 0) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.columnList) {
    const temp = detailTable.columnList[columnIndex - 1]
    detailTable.columnList[columnIndex - 1] = detailTable.columnList[columnIndex]
    detailTable.columnList[columnIndex] = temp
  }
}

// 弹窗页面从表列下移
const moveDownButtonPageDetailColumn = (detailIndex: number, columnIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.columnList && columnIndex < detailTable.columnList.length - 1) {
    const temp = detailTable.columnList[columnIndex + 1]
    detailTable.columnList[columnIndex + 1] = detailTable.columnList[columnIndex]
    detailTable.columnList[columnIndex] = temp
  }
}

// 处理弹窗页面从表列主键变化
const handleButtonPageDetailPrimaryKeyChange = (detailIndex: number, column: any) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.columnList) {
    // 如果设置为主键，自动取消其他列的主键
    if (column.isPrimaryKey) {
      detailTable.columnList.forEach((col: any) => {
        if (col !== column) {
          col.isPrimaryKey = false
        }
      })
    }
  }
}

// 处理弹窗页面从表列查询属性变化
const handleButtonPageDetailSearchableChange = (detailIndex: number, column: any) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.columnList) {
    // 如果取消查询，同时取消高级和模糊查询
    if (!column.isSearchable) {
      column.isAdvancedSearch = false
      column.isFuzzySearchable = false
    }
  }
}

// 添加弹窗页面从表按钮
const addButtonPageDetailButton = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable) {
    if (!detailTable.buttonList) {
      detailTable.buttonList = []
    }
    detailTable.buttonList.push({
      buttonCode: `btn_page_detail_${detailIndex}_operation_${detailTable.buttonList.length + 1}`,
      buttonName: '',
      icon: 'Edit',
      typeCode: 'ButtonType_OperationButton',
      sortNumber: detailTable.buttonList.length + 1,
      menuPositionCode: 'MenuPosition_ButtonBar',
      pageType: '',
      pageValue: '',
      sqlText: '',
      apiUrl: '',
      apiMethod: '',
      apiParams: '',
      // 自定义操作按钮配置字段
      showForm: false,
      selectionMode: 'none',
      formDialogTitle: '',
      formSubmitText: '',
      colorType: ''
    })
  }
}

// 删除弹窗页面从表按钮
const removeButtonPageDetailButton = (detailIndex: number, buttonIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.buttonList) {
    detailTable.buttonList.splice(buttonIndex, 1)
  }
}

// 弹窗页面从表按钮上移
const moveUpButtonPageDetailButton = (detailIndex: number, buttonIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return
  if (buttonIndex === 0) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.buttonList) {
    const temp = detailTable.buttonList[buttonIndex - 1]
    detailTable.buttonList[buttonIndex - 1] = detailTable.buttonList[buttonIndex]
    detailTable.buttonList[buttonIndex] = temp
  }
}

// 弹窗页面从表按钮下移
const moveDownButtonPageDetailButton = (detailIndex: number, buttonIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (detailTable && detailTable.buttonList && buttonIndex < detailTable.buttonList.length - 1) {
    const temp = detailTable.buttonList[buttonIndex + 1]
    detailTable.buttonList[buttonIndex + 1] = detailTable.buttonList[buttonIndex]
    detailTable.buttonList[buttonIndex] = temp
  }
}

// 生成弹窗页面从表默认按钮
const generateButtonPageDetailDefaultButtons = (detailIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (!detailTable) return

  if (!detailTable.buttonList) {
    detailTable.buttonList = []
  }

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = detailTable.tableName
  if (!tableName) {
    tableName = extractTableName(detailTable.sqlText)
  }

  if (!tableName) {
    ElMessage.warning('请先输入数据库表名或配置SQL语句')
    return
  }

  const tableLabel = detailTable.tableLabel || '从表'

  // 获取映射字段的目标字段列表（用于数据关联的字段）
  const mappingTargetFields = (detailTable.dataMapping || []).map((m: any) => m.targetField || '')

  // 从列配置中查找主键字段
  const primaryKeyColumn = detailTable.columnList?.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id' // 默认为 id

  // 从列配置中获取可编辑的字段（排除主键字段、系统字段、隐藏字段和只读字段）
  // 但包含：映射字段（即使被标记为隐藏）
  const editableColumns = (detailTable.columnList || []).filter((col: any) => {
    const fieldNameLower = (col.field || '').toLowerCase()
    const isPrimaryKey = col.isPrimaryKey === true || fieldNameLower === primaryKeyField.toLowerCase()
    const isSystemField = ['id', 'create_time', 'create_by', 'update_time', 'update_by', 'deleted', 'status'].includes(fieldNameLower)
    const isMappingField = mappingTargetFields.includes(col.field)

    // 映射字段即使被标记为隐藏，也要包含在SQL中
    if (isMappingField) {
      return !isPrimaryKey && !isSystemField && col.isReadonly !== true
    }
    // 其他字段：排除隐藏字段和只读字段
    return !isPrimaryKey && !isSystemField && col.isHidden !== true && col.isReadonly !== true
  })

  // 生成字段列表字符串
  const fieldNames = editableColumns.map((col: any) => col.field).filter(Boolean)
  const fieldsStr = fieldNames.length > 0 ? fieldNames.join(',\n    ') : '字段1, 字段2, 字段3'
  const valuesStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `#{${f}}`).join(',\n    ') : '#{字段1}, #{字段2}, #{字段3}'
  const setStr = fieldNames.length > 0 ? fieldNames.map((f: any) => `${f} = #{${f}}`).join(',\n    ') : '字段1 = #{字段1}, 字段2 = #{字段2}'

  // 编辑按钮使用单条记录，使用 =
  const whereClause = `WHERE ${primaryKeyField} = #{${primaryKeyField}};`
  // 删除按钮使用 IN 子句，支持批量操作，单条和多条性能一样
  const whereStr = `WHERE ${primaryKeyField} IN (#{${primaryKeyField}});`

  const defaultButtons = [
    {
      buttonCode: `btn_page_detail_${detailIndex}_add`,
      buttonName: '新增',
      icon: 'Plus',
      typeCode: 'ButtonType_AddButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 1,
      sqlText: `INSERT INTO ${tableName} (\n    ${primaryKeyField}, ${fieldsStr}\n)\nVALUES (\n    #{${primaryKeyField}}, ${valuesStr}\n);`,
      colorType: 'primary'
    },
    {
      buttonCode: `btn_page_detail_${detailIndex}_edit`,
      buttonName: '编辑',
      icon: 'Edit',
      typeCode: 'ButtonType_EditButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 2,
      sqlText: `UPDATE ${tableName}\nSET\n    ${setStr}\n${whereClause}`,
      colorType: 'primary'
    },
    {
      buttonCode: `btn_page_detail_${detailIndex}_delete`,
      buttonName: '删除',
      icon: 'Delete',
      typeCode: 'ButtonType_DeleteButton',
      menuPositionCode: 'MenuPosition_Row',
      sortNumber: 3,
      sqlText: `DELETE FROM ${tableName}\n${whereStr}`,
      colorType: 'danger'
    },
    {
      buttonCode: `btn_page_detail_${detailIndex}_export`,
      buttonName: '导出',
      icon: 'Download',
      typeCode: 'ButtonType_ExportButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 4,
      sqlText: `SELECT * FROM ${tableName};`,
      colorType: 'success'
    },
    {
      buttonCode: `btn_page_detail_${detailIndex}_custom`,
      buttonName: '自定义操作',
      icon: 'Operation',
      typeCode: 'ButtonType_OperationButton',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 5,
      sqlText: ''
    },
    {
      buttonCode: `btn_page_${detailIndex}_${tableName}_dialog`,
      buttonName: `${tableLabel}配置`,
      icon: 'Setting',
      typeCode: 'ButtonType_CustomDialog',
      menuPositionCode: 'MenuPosition_ButtonBar',
      sortNumber: 6,
      pageType: 'component',
      pageValue: '',
      sqlText: ''
    }
  ]

  // 合并已有按钮和默认按钮,避免重复
  const existingTypes = new Set(detailTable.buttonList.map((b: any) => b.typeCode))
  defaultButtons.forEach(btn => {
    if (!existingTypes.has(btn.typeCode)) {
      detailTable.buttonList.push({ ...btn })
    }
  })

  // 按sortNumber排序
  detailTable.buttonList.sort((a: any, b: any) => (a.sortNumber || 0) - (b.sortNumber || 0))

  ElMessage.success('从表默认按钮生成成功')
}

// 检查弹窗页面从表按钮编码是否重复
const checkButtonPageDetailButtonCodeDuplicate = (detailIndex: number, buttonCode: string, currentIndex: number) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return false

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (!detailTable || !detailTable.buttonList) return false

  return detailTable.buttonList.some((btn: any, index: number) =>
    index !== currentIndex && btn.buttonCode === buttonCode
  )
}

// 打开弹窗页面从表按钮配置对话框（使用嵌套对话框）
const openButtonPageDetailButtonConfigDialog = (detailIndex: number, button: any) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (!detailTable) return

  // 找到按钮在列表中的索引
  const buttonIndex = detailTable.buttonList?.indexOf(button)
  if (buttonIndex === undefined || buttonIndex === -1) return

  // 保存从表按钮配置和索引
  nestedButtonConfig.value = { ...button }
  nestedButtonIndex.value = buttonIndex
  // 添加标记表示这是从表按钮
  nestedButtonDetailTableIndex.value = detailIndex

  // 判断配置类型并初始化对应的编辑变量
  if (button.apiUrl && button.apiUrl.trim()) {
    nestedButtonConfigType.value = 'api'
    editableNestedButtonApiUrl.value = button.apiUrl || ''
    editableNestedButtonApiMethod.value = button.apiMethod || 'POST'
    editableNestedButtonApiParams.value = button.apiParams || ''
    editableNestedButtonSql.value = ''
  } else if (button.buttonConfigType === 'page') {
    nestedButtonConfigType.value = 'page'
    editableNestedButtonSql.value = button.pageConfig?.sqlText || ''
    editableNestedButtonApiUrl.value = ''
    editableNestedButtonApiMethod.value = 'POST'
    editableNestedButtonApiParams.value = ''
  } else {
    nestedButtonConfigType.value = 'sql'
    const existingSql = button.sqlText || (button.url && !button.url.includes('字段1') ? button.url : '')
    editableNestedButtonSql.value = existingSql || generateButtonPageDetailButtonSql(detailIndex, button)
    editableNestedButtonApiUrl.value = ''
    editableNestedButtonApiMethod.value = 'POST'
    editableNestedButtonApiParams.value = ''
  }

  // 打开嵌套对话框
  nestedButtonConfigDialogVisible.value = true
}

// 生成弹窗页面从表按钮SQL语句
const generateButtonPageDetailButtonSql = (detailIndex: number, button: any) => {
  if (!currentButtonConfig.value.pageConfig?.detailTables) return ''

  const detailTable = currentButtonConfig.value.pageConfig.detailTables[detailIndex]
  if (!detailTable) return ''

  // 优先使用配置的表名，否则从SQL中提取
  let tableName = detailTable.tableName
  if (!tableName) {
    tableName = extractTableName(detailTable.sqlText)
  }

  // 从列配置中查找主键字段
  const primaryKeyColumn = detailTable.columnList?.find((col: any) => col.isPrimaryKey === true)
  const primaryKeyField = primaryKeyColumn?.field || 'id' // 默认为 id

  // 根据按钮类型获取需要包含的字段
  let formColumns: any[] = []

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增: 只包含非只读、非隐藏的字段
      formColumns = (detailTable.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
        if (isPrimaryKey) return true
        return hasField && col.isReadonly !== true && col.isHidden !== true
      })
      break

    case 'ButtonType_EditButton':
      // 编辑: 只包含非只读、非隐藏的字段
      formColumns = (detailTable.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        const isPrimaryKey = hasField && col.field.toLowerCase() === primaryKeyField.toLowerCase()
        if (isPrimaryKey) return true
        return hasField && col.isReadonly !== true && col.isHidden !== true
      })
      break

    default:
      // 其他操作包含所有非隐藏字段
      formColumns = (detailTable.columnList || []).filter((col: any) => {
        const hasField = col.field && col.field.trim() !== ''
        return hasField && col.isHidden !== true
      })
  }

  const columnNames = formColumns.map((col: any) => col.field)

  switch (button.typeCode) {
    case 'ButtonType_AddButton':
      // 新增SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 新增${detailTable.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！
--
-- 请先在从表"列配置"中找到主键字段，
-- 在"列表属性"中勾选"主键"复选框，然后重新生成按钮SQL。`
      }

      if (columnNames.length === 0) {
        return `-- 新增${detailTable.tableLabel}
INSERT INTO ${tableName} (${primaryKeyField}, 字段1, 字段2)
VALUES (#{${primaryKeyField}}, #{字段1}, #{字段2});`
      }
      return `INSERT INTO ${tableName} (${primaryKeyField}, ${columnNames.join(', ')})
VALUES (#{${primaryKeyField}}, ${columnNames.map((col: string) => `#{${col}}`).join(', ')});`

    case 'ButtonType_EditButton':
      // 编辑SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 更新${detailTable.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！`
      }

      if (columnNames.length === 0) {
        return `-- 更新${detailTable.tableLabel}
UPDATE ${tableName}
SET 字段1 = #{字段1}, 字段2 = #{字段2}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`
      }
      return `UPDATE ${tableName}
SET ${columnNames.map((col: string) => `${col} = #{${col}}`).join(', ')}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    case 'ButtonType_DeleteButton':
      // 删除SQL
      if (!primaryKeyColumn) {
        return `-- ❌ 删除${detailTable.tableLabel}
-- ⚠️ 错误：未在从表列配置中勾选主键字段！`
      }
      return `DELETE FROM ${tableName}
WHERE ${primaryKeyField} = #{${primaryKeyField}};`

    case 'ButtonType_ExportButton':
      // 导出SQL
      return `SELECT * FROM ${tableName};`

    default:
      // 默认返回注释说明
      return `-- ${button.buttonName || '操作'}${detailTable.tableLabel}
-- 请根据实际业务需求配置SQL语句或API接口`
  }
}

// 打开弹窗页面从表数据源配置对话框
const openButtonPageDetailDataSourceDialog = async (detailIndex: number, columnIndex: number) => {
  const detailTable = currentButtonConfig.value.pageConfig?.detailTables?.[detailIndex]
  if (!detailTable) return

  const column = detailTable.columnList?.[columnIndex]
  if (!column) return

  currentColumn.value = column
  currentColumnField.value = column.field || '未命名字段'

  // 加载数据字典列表
  try {
    const { dictApi } = await import('@/modules/system/api/dict')
    const data = await dictApi.getAllDictTypes() as any
    dictTypes.value = data
  } catch (error) {
    ElMessage.error('加载数据字典失败')
  }

  // 解析已有数据源配置
  const dataSource = column.dataSource || ''
  if (dataSource.startsWith('DIC:')) {
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = String(parseInt(dataSource.substring(4)))
    dataSourceForm.sql = ''
  } else if (dataSource.startsWith('SQL:')) {
    dataSourceForm.type = 'sql'
    dataSourceForm.sql = dataSource.substring(4)
    dataSourceForm.dictTypeId = null
  } else {
    // 默认数据字典类型
    dataSourceForm.type = 'dict'
    dataSourceForm.dictTypeId = null
    dataSourceForm.sql = ''
  }

  dataSourceDialogVisible.value = true
}

// 打开弹窗页面从表表格设置对话框
const openButtonPageDetailTableSettingsDialog = (detailIndex: number) => {
  tableSettingsTarget.value = 'buttonDetail'
  tableSettingsDetailIndex.value = detailIndex

  // 获取从表配置
  const detailTable = currentButtonConfig.value.pageConfig?.detailTables?.[detailIndex]
  if (detailTable) {
    currentTableSettings.value = {
      enableCheckbox: detailTable.enableCheckbox || 0,
      enablePagination: detailTable.enablePagination ?? 1,
      defaultPageSize: detailTable.defaultPageSize || 10,
      sortField: detailTable.sortField || '',
      sortOrder: detailTable.sortOrder || 'ASC'
    }
    showTableSettingsDialog.value = true
  }
}

// 检查弹窗页面从表按钮是否有配置
const hasButtonPageConfig = (button: any) => {
  return button.pageConfig || button.sqlText || button.apiUrl
}

// ==================== 导入导出相关方法 ====================

/**
 * 导出菜单配置
 */
const handleExportConfig = async () => {
  if (!menuForm.id) {
    ElMessage.warning('请先选择要导出的菜单')
    return
  }

  try {
    // 响应拦截器已经提取了data，所以直接获取返回值
    const exportData = await menuApi.exportMenuConfig(menuForm.id)

    // 格式化JSON
    const jsonStr = JSON.stringify(exportData, null, 2)

    // 创建Blob并下载
    const blob = new Blob([jsonStr], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url

    // 文件名：菜单名_配置_时间戳.json
    const timestamp = new Date().toISOString().replace(/[:.]/g, '').slice(0, -5)
    link.download = `${menuForm.pageName}_配置_${timestamp}.json`

    link.click()
    URL.revokeObjectURL(url)

    ElMessage.success('配置导出成功')
  } catch (error: any) {
    ElMessage.error('导出失败: ' + (error.message || error))
  }
}

/**
 * 导入配置（新建模式）
 */
const handleImportConfig = () => {
  fileInputRef.value?.click()
}

/**
 * 导入覆盖（编辑模式）
 */
const handleImportOverwrite = () => {
  if (!menuForm.id) {
    ElMessage.warning('请先选择要覆盖的菜单')
    return
  }
  fileInputRef.value?.click()
}

/**
 * 文件选择处理
 */
const handleFileChange = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]

  if (!file) return

  // 验证文件类型
  if (!file.name.endsWith('.json')) {
    ElMessage.error('请选择JSON文件')
    return
  }

  // 验证文件大小（1MB限制）
  if (file.size > 1024 * 1024) {
    ElMessage.error('文件大小不能超过1MB')
    return
  }

  try {
    // 读取并解析文件
    const text = await file.text()
    const config: MenuExportData = JSON.parse(text)

    // 验证版本
    if (!config.version || !config.menu) {
      ElMessage.error('无效的配置文件格式')
      return
    }

    // 根据当前状态判断导入模式
    if (menuForm.id) {
      // 编辑模式 - 显示差异预览
      await showImportPreview(config)
    } else {
      // 新建模式 - 直接导入
      await performImport(config, 'create')
    }
  } catch (error: any) {
    ElMessage.error('解析文件失败: ' + (error.message || error))
  }

  // 清空input，允许重复选择同一文件
  target.value = ''
}

/**
 * 显示导入差异预览
 */
const showImportPreview = async (config: MenuExportData) => {
  try {
    // 调用后端API进行差异计算（响应拦截器已提取data）
    const importResponse = await menuApi.importMenuConfig({
      mode: 'overwrite',
      menuId: menuForm.id!,
      config
    }) as any

    // 保存配置供确认使用
    pendingImportConfig.value = config

    // 检查是否有差异（diffs是对象，需要判断是否有key）
    const hasDiffs = importResponse.diffs && Object.keys(importResponse.diffs).length > 0

    if (hasDiffs) {
      // 有差异，显示差异预览
      diffList.value = Object.values(importResponse.diffs)
    } else {
      // 无差异，显示空列表
      diffList.value = []
    }

    // 无论如何都显示对话框，让用户确认是否导入
    diffDialogVisible.value = true
  } catch (error: any) {
    ElMessage.error('预览失败: ' + (error.message || error))
  }
}

/**
 * 确认覆盖
 */
const confirmOverwrite = async () => {
  if (!pendingImportConfig.value) return

  try {
    await menuApi.importMenuConfig({
      mode: 'overwrite',
      menuId: menuForm.id!,
      config: pendingImportConfig.value
    })

    ElMessage.success('配置导入成功')

    // 关闭对话框
    diffDialogVisible.value = false
    pendingImportConfig.value = null

    // 刷新菜单树
    await getMenuTree()

    // 从菜单树中找到当前菜单并重新加载详情
    const currentMenu = findMenuInTree(menuTreeData.value, menuForm.id!)
    if (currentMenu) {
      handleNodeClick(currentMenu)
    }
  } catch (error: any) {
    ElMessage.error('导入失败: ' + (error.message || error))
  }
}

/**
 * 在菜单树中查找指定ID的菜单
 */
const findMenuInTree = (menuList: Menu[], menuId: string): Menu | null => {
  for (const menu of menuList) {
    if (menu.id === menuId) {
      return menu
    }
    if (menu.children && menu.children.length > 0) {
      const found = findMenuInTree(menu.children, menuId)
      if (found) return found
    }
  }
  return null
}

/**
 * 执行导入（新建模式）
 */
const performImport = async (config: MenuExportData, mode: 'create' | 'overwrite') => {
  try {
    const parentId = menuForm.parentId || undefined

    const importResponse = await menuApi.importMenuConfig({
      mode,
      parentId,
      config
    }) as any

    ElMessage.success('配置导入成功')

    // 刷新菜单树并选中新菜单
    await getMenuTree()

    // 从菜单树中找到新导入的菜单
    const newMenu = findMenuInTree(menuTreeData.value, importResponse.menuId)
    if (newMenu) {
      handleNodeClick(newMenu)
    }
  } catch (error: any) {
    ElMessage.error('导入失败: ' + (error.message || error))
  }
}

// ==================== 存储过程相关方法 ====================

/**
 * 生成存储过程调用预览
 */
const generateProcedureCallPreview = () => {
  if (!currentButtonConfig.value?.procedureName) {
    return '请先输入存储过程名称'
  }

  let preview = `CALL ${currentButtonConfig.value.procedureName}(`

  if (procedureConfigMode.value === 'simple') {
    // 简单模式：显示参数占位符
    if (simpleProcedureParams.value) {
      const params = simpleProcedureParams.value.split(',').map(p => p.trim()).filter(p => p)
      preview += params.join(', ')
    }
  } else {
    // 高级模式：解析参数配置
    try {
      if (currentButtonConfig.value?.procedureParams) {
        const paramConfigs = JSON.parse(currentButtonConfig.value.procedureParams)
        const paramStr = paramConfigs.map((p: any) => {
          const direction = p.type === 'OUT' ? 'OUT' : p.type === 'INOUT' ? 'INOUT' : 'IN'
          return `${direction} ${p.name} ${p.dataType || 'VARCHAR'}`
        }).join(', ')
        preview += paramStr
      }
    } catch {
      preview += '?'
    }
  }

  preview += ');'
  return preview
}

onMounted(() => {
  getMenuTree()
})
</script>

<style scoped lang="scss">
.menu-management-container {
  padding: 20px;
  height: calc(100vh - 120px);

  .tree-card, .config-card {
    height: 100%;
    display: flex;
    flex-direction: column;

    :deep(.el-card__body) {
      flex: 1;
      overflow: auto;
    }

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
  }

  .config-skeleton {
    padding: 20px;
    animation: fadeIn 0.3s ease-in-out;
  }

  .config-content {
    > div:not(.config-skeleton) {
      animation: fadeIn 0.3s ease-in-out;
    }
  }

  .tree-card {
    :deep(.el-tree) {
      max-height: 100%;
      overflow: auto;
    }
  }

  .custom-tree-node {
    display: flex;
    align-items: center;
    width: 100%;
    padding-right: 8px;
    position: relative;
    height: 32px; // 固定高度确保对齐

    .el-icon {
      margin-right: 6px;
      flex-shrink: 0;
      line-height: 1;
    }

    .node-label {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      padding-right: 30px; // 为更多按钮留出空间
      line-height: 32px; // 与容器高度一致
      min-width: 0; // 确保flex正常工作
    }

    .node-more-btn {
      position: absolute;
      right: 8px;
      top: 50%;
      transform: translateY(-50%); // 垂直居中
      opacity: 0;
      transition: opacity 0.2s;
      cursor: pointer;
      padding: 4px;
      border-radius: 4px;
      display: flex;
      align-items: center;
      justify-content: center;
      line-height: 1;

      &:hover {
        background-color: var(--el-fill-color-light);
      }

      &.show {
        opacity: 1;
      }
    }

    .node-actions {
      display: none;
    }

    &:hover .node-more-btn {
      opacity: 1;
    }
  }

  // 右键菜单样式
  .tree-context-menu {
    position: fixed;
    background: #fff;
    border: 1px solid var(--el-border-color);
    border-radius: 4px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
    padding: 4px 0;
    z-index: 9999;
    min-width: 120px;

    .context-menu-item {
      padding: 8px 16px;
      cursor: pointer;
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 14px;
      color: var(--el-text-color-regular);

      &:hover {
        background-color: var(--el-fill-color-light);
        color: var(--el-color-primary);
      }

      .context-menu-icon {
        display: flex;
        align-items: center;
      }
    }
  }

  .config-content {
    .menu-form {
      margin-bottom: 20px;
    }

    .config-tabs {
      :deep(.el-tabs__header) {
        margin-bottom: 20px;
      }

      :deep(.el-tabs__nav-wrap::after) {
        height: 1px;
      }

      :deep(.el-tabs__item) {
        font-weight: 500;
      }

      :deep(.el-tabs__active-bar) {
        height: 3px;
      }
    }

    // 全局 config-tabs 样式（用于按钮配置对话框）
    .config-tabs {
      :deep(.el-tabs__header) {
        margin-bottom: 20px;
      }

      :deep(.el-tabs__nav-wrap::after) {
        height: 1px;
      }

      :deep(.el-tabs__item) {
        font-weight: 500;
      }

      :deep(.el-tabs__active-bar) {
        height: 3px;
      }
    }

    // 按钮配置对话框中的 config-tabs 样式
    :deep(.el-dialog) {
      .config-tabs {
        .el-tabs__header {
          margin-bottom: 20px;
        }

        .el-tabs__nav-wrap::after {
          height: 1px;
        }

        .el-tabs__item {
          font-weight: 500;
        }

        .el-tabs__active-bar {
          height: 3px;
        }

        // 内层Tab样式 - 只在弹窗配置对话框中生效
        .inner-config-tabs {
          .el-tabs__content {
            padding: 16px;
          }
        }
      }
    }

    .sql-actions {
      margin-top: 8px;
      display: flex;
      gap: 16px;
    }

    .column-actions {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .column-count {
        font-size: 13px;
        color: #909399;
      }
    }

    .column-table {
      :deep(.el-input__inner),
      :deep(.el-select .el-input__inner) {
        height: 28px;
      }

      :deep(.el-checkbox) {
        margin-right: 8px;
      }

      :deep(.el-checkbox:last-of-type) {
        margin-right: 0;
      }
    }

    .button-table {
      margin-top: 12px;

      :deep(.el-input__inner),
      :deep(.el-select .el-input__inner) {
        height: 28px;
      }
    }

    // 操作按钮组样式优化
    :deep(.operation-buttons) {
      .el-button {
        padding: 0 4px !important;
        margin: 0 !important;
      }

      .el-button + .el-button {
        margin-left: 2px !important;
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

// 按钮编码重复标红样式
:deep(.button-code-duplicate) {
  .el-input__wrapper {
    box-shadow: 0 0 0 1px #f56c6c inset !important;
  }

  .el-input__inner {
    color: #f56c6c;
  }
}

// 差异预览样式
.diff-changed {
  color: #909399;
}

.diff-new-value {
  color: #409eff;
  font-weight: 500;
}

// 对话框头部样式
.dialog-header {
  display: flex;
  align-items: center;
  width: 100%;
}

// ==================== 数据映射卡片样式 ====================
.data-mapping-container {
  margin-top: 12px;
}

.mapping-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 8px;

  .toolbar-left {
    flex: 1;
  }

  .toolbar-right {
    display: flex;
    gap: 8px;
  }
}

.mapping-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.mapping-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.3s ease;

  &:hover {
    border-color: #409eff;
    box-shadow: 0 2px 12px rgba(64, 158, 255, 0.15);
  }

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 10px 16px;
    background: linear-gradient(to right, #f5f7fa, #fafbfc);
    border-bottom: 1px solid #e4e7ed;

    .card-title {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      font-weight: 500;
      color: #303133;

      .title-icon {
        color: #409eff;
      }
    }

    .delete-btn {
      opacity: 0.6;
      transition: opacity 0.2s;

      &:hover {
        opacity: 1;
      }
    }
  }

  .card-body {
    padding: 16px;
  }

  .mapping-row {
    display: flex;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 12px;

    .mapping-field {
      flex: 1;

      label {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 12px;
        color: #606266;
        margin-bottom: 6px;

        .el-icon {
          font-size: 14px;
          color: #909399;
        }
      }

      :deep(.el-input) {
        .el-input__wrapper {
          padding-left: 8px;
        }

        .el-input__prefix {
          color: #909399;
        }
      }
    }

    .mapping-arrow {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 32px;
      height: 32px;
      margin-top: 22px;
      color: #409eff;
      font-size: 18px;
    }
  }

  .mapping-desc {
    :deep(.el-input) {
      .el-input__wrapper {
        background: #fafbfc;
      }

      .el-input__prefix {
        color: #909399;
      }
    }
  }
}

.mapping-empty {
  padding: 20px;
  text-align: center;
}

.sql-preview {
  margin-top: 12px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  border: 1px solid #e4e7ed;

  .preview-header {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #606266;
    margin-bottom: 8px;

    .el-icon {
      color: #67c23a;
    }
  }

  .preview-content {
    padding: 8px 12px;
    background: #fff;
    border-radius: 4px;
    border: 1px solid #e4e7ed;

    code {
      display: block;
      font-family: 'Courier New', monospace;
      font-size: 12px;
      color: #409eff;
      line-height: 1.6;
      word-break: break-all;
    }
  }
}

// 列表动画
.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}

.list-enter-from {
  opacity: 0;
  transform: translateY(-10px);
}

.list-leave-to {
  opacity: 0;
  transform: translateX(30px);
}

.list-move {
  transition: transform 0.3s ease;
}

// 按钮配置对话框中的内层Tab样式
:deep(.el-dialog) {
  // 只针对弹窗配置对话框，不影响菜单管理
  .config-tabs {
    .inner-config-tabs {
      .el-tabs__content {
        padding: 16px;
      }
    }
  }
}


.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}
</style>