<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="650px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-loading="loading" class="role-menu-dialog">
      <el-form label-width="80px">
        <el-form-item :label="sysText('角色')">
          <el-tag type="info" size="large">
            {{ roleInfo?.name }} ({{ roleInfo?.code }})
          </el-tag>
        </el-form-item>

        <el-divider />

        <el-form-item :label="sysText('权限配置')">
          <div class="tree-container">
            <el-tree
              ref="menuTreeRef"
              :data="menuTree"
              :props="treeProps"
              show-checkbox
              node-key="id"
              :default-checked-keys="checkedMenuIds"
              :check-strictly="true"
              :default-expand-all="false"
              :indent="16"
            >
              <template #default="{ node, data }">
                <span class="custom-tree-node">
                  <el-icon v-if="data.icon" class="node-icon">
                    <component :is="data.icon" />
                  </el-icon>

                  <span class="node-label">{{ node.label }}</span>

                  <el-tag
                    v-if="data.type === 1"
                    size="small"
                    type="info"
                    effect="plain"
                    class="node-tag"
                  >
                    {{ sysText('目录') }}
                  </el-tag>
                  <el-tag
                    v-else-if="data.type === 2"
                    size="small"
                    type="success"
                    effect="plain"
                    class="node-tag"
                  >
                    {{ sysText('菜单') }}
                  </el-tag>
                  <el-tag
                    v-else-if="data.type === 3"
                    size="small"
                    :type="getButtonTagType(data)"
                    effect="plain"
                    class="node-tag"
                  >
                    {{ getButtonTagLabel(data) }}
                  </el-tag>
                </span>
              </template>
            </el-tree>

            <el-empty
              v-if="menuTree.length === 0 && !loading"
              :description="sysText('暂无菜单数据')"
              :image-size="100"
            />
          </div>
        </el-form-item>

        <el-form-item>
          <el-alert
            type="info"
            :closable="false"
            show-icon
          >
            <template #title>
              <span style="font-size: 13px">
                {{ sysText('提示：可以独立勾选菜单和按钮权限，实现细粒度的权限控制') }}
              </span>
            </template>
          </el-alert>
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button icon="Close" @click="handleClose" size="large">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSave" :loading="saving" size="large">
          {{ sysText('保存') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import i18n from '@/locales'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { ref, computed, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import type { ElTree } from 'element-plus'
import { visibleMenus } from '@/modules/agent/enabled'
import { roleApi, type MenuTreeNode } from '@/modules/system/api/role'

interface Props {
  modelValue: boolean
  roleId: string
  roleInfo?: {
    name: string
    code: string
  }
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void
  (e: 'success'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const title = computed(() => sysText('配置菜单权限'))
const loading = ref(false)
const saving = ref(false)
const menuTree = ref<MenuTreeNode[]>([])
const checkedMenuIds = ref<string[]>([])
let retainedMenuIds: string[] = []
const menuTreeRef = ref<InstanceType<typeof ElTree>>()

const treeProps = {
  children: 'children',
  label: 'name'
}

// 获取按钮标签类型（用于区分主表和从表按钮）
const getButtonTagType = (data: MenuTreeNode): string => {
  if (data.type !== 3) return 'default'

  const typeCode = data.typeCode || ''

  // 判断是否为从表按钮
  // 从表按钮格式：btn_detail_数字_xxx（如 btn_detail_0_add, btn_detail_1_edit）
  // 主表按钮格式：ButtonType_xxx（如 ButtonType_AddButton）
  const detailButtonRegex = /^btn_detail_\d+_.+/
  if (detailButtonRegex.test(typeCode)) {
    return 'warning' // 从表按钮使用橙色标签
  }

  return '' // 主表按钮使用默认样式
}

// 获取按钮标签文本
const getButtonTagLabel = (data: MenuTreeNode): string => {
  if (data.type !== 3) return sysText('按钮')

  const typeCode = data.typeCode || ''

  // 判断是否为从表按钮
  // 从表按钮格式：btn_detail_数字_xxx（如 btn_detail_0_add, btn_detail_1_edit）
  const detailButtonMatch = typeCode.match(/^btn_detail_(\d+)_.+/)
  if (detailButtonMatch) {
    const tableIndex = detailButtonMatch[1]
    return sysText('从表') + ' ' + tableIndex + ' ' + sysText('按钮')
  }

  return sysText('主表按钮')
}

// 加载菜单树和角色权限
const loadData = async () => {
  loading.value = true
  try {
    // 获取角色的菜单权限树（已包含选中状态）
    const tree = await roleApi.getRoleMenuTree(props.roleId, i18n.global.locale.value)
    retainedMenuIds = []
    menuTree.value = visibleMenus<MenuTreeNode>((tree as any)?.data || tree || [], node => {
      if (node.selected) retainedMenuIds.push(String(node.id))
    })

    // 提取已选中的菜单ID
    checkedMenuIds.value = extractSelectedIds(menuTree.value)

    // 等待DOM更新后设置选中状态
    await nextTick()
    if (menuTreeRef.value) {
      menuTreeRef.value.setCheckedKeys(checkedMenuIds.value)
    }
  } catch (error: any) {
    showFailure(error, sysText('加载数据失败'))
  } finally {
    loading.value = false
  }
}

// 递归提取选中的菜单ID
const extractSelectedIds = (nodes: MenuTreeNode[]): string[] => {
  const ids: string[] = []
  const traverse = (nodeList: MenuTreeNode[]) => {
    for (const node of nodeList) {
      if (node.selected) {
        ids.push(String(node.id))
      }
      if (node.children && node.children.length > 0) {
        traverse(node.children)
      }
    }
  }
  traverse(nodes)
  return ids
}

// 保存
const handleSave = async () => {
  saving.value = true
  try {
    // 获取所有选中的节点（菜单和按钮）
    const checkedKeys = menuTreeRef.value?.getCheckedKeys() || []

    // 分离菜单ID和按钮ID（type=3 是按钮）
    const menuIds: string[] = [...retainedMenuIds]
    const buttonIds: string[] = []

    // 递归遍历菜单树，根据 type 分离ID
    const traverseTree = (nodes: MenuTreeNode[]) => {
      for (const node of nodes) {
        if (checkedKeys.includes(node.id)) {
          if (node.type === 3) {
            // 按钮
            buttonIds.push(String(node.id))
          } else {
            // 菜单或目录 (type=1 或 type=2)
            menuIds.push(String(node.id))
          }
        }
        if (node.children && node.children.length > 0) {
          traverseTree(node.children)
        }
      }
    }

    traverseTree(menuTree.value)

    await roleApi.assignMenus(props.roleId, menuIds, buttonIds)
    ElMessage.success(sysText('保存成功'))
    emit('success')
    handleClose()
  } catch (error: any) {
    showFailure(error, sysText('保存失败'))
  } finally {
    saving.value = false
  }
}

const handleClose = () => {
  visible.value = false
  // 清空数据
  menuTree.value = []
  checkedMenuIds.value = []
  retainedMenuIds = []
}

// 监听对话框打开和 roleId 变化
watch([() => props.modelValue, () => props.roleId], ([newVisible, newRoleId]) => {
  if (newVisible && newRoleId) {
    loadData()
  }
}, { immediate: true })
</script>

<style scoped lang="scss">
.role-menu-dialog {
  min-height: 300px;

  .tree-container {
    width: 100%;
    max-height: 450px;
    overflow-y: auto;
    overflow-x: hidden;
    border: 1px solid #dcdfe6;
    border-radius: 6px;
    padding: 12px;
    background-color: #fafafa;

    .custom-tree-node {
      display: flex;
      align-items: center;
      flex: 1;
      padding-right: 8px;

      .node-icon {
        margin-right: 6px;
        font-size: 16px;
        color: #606266;
      }

      .node-label {
        flex: 1;
        font-size: 14px;
        color: #303133;
      }

      .node-tag {
        margin-left: 8px;
        font-size: 12px;
      }
    }

    :deep(.el-tree-node__content) {
      height: 36px;
      border-radius: 4px;
      transition: background-color 0.2s;

      &:hover {
        background-color: #f0f2f5;
      }
    }

    :deep(.el-tree-node__expand-icon) {
      color: #909399;
    }

    :deep(.el-checkbox) {
      margin-right: 8px;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
