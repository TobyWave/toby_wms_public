import { showFailure } from '@/utils/requestError'
import { computed, ref, type Ref } from 'vue'
import { ElMessage } from 'element-plus'
import { menuApi } from '../api/menu'
import { buildParentData } from './pageFilters'
import type { FlowNode } from './flowGraph'

export function useTreeFlow(
  menuConfig: Ref<any>, rightTreeConfig: Ref<any>, selectedTreeNode: Ref<any>,
  getMenuId: () => string | undefined | null, hasPermission: (id: string) => boolean,
  loadRightTableData: () => Promise<void>
) {
  const showFlow = ref(false)
  const savingFlow = ref(false)
  const isFlowPage = computed(() => menuConfig.value?.pageType === 'tree_flow')
  const flowButton = computed(() => rightTreeConfig.value?.buttonList?.find((b:any) =>
    b.buttonCode && b.buttonCode === menuConfig.value?.flowConfig?.saveButtonCode &&
    b.id && hasPermission(String(b.id))))

  function toggleFlow(value: string | number | boolean | undefined) {
    showFlow.value = value === true
    loadRightTableData()
  }

  async function saveFlow(nodes: FlowNode[]) {
    const flow = menuConfig.value.flowConfig
    const button = flowButton.value
    const menuId = getMenuId()
    if (!menuId || !button || !flow.xField || !flow.yField || savingFlow.value) return
    const parentData = buildParentData(selectedTreeNode.value, rightTreeConfig.value?.dataMapping)
    savingFlow.value = true
    try {
      const changed = nodes.filter(node => node.row[flow.xField] !== node.x || node.row[flow.yField] !== node.y)
      if (!changed.length) return
      await menuApi.updateDetailBatch(changed.map(node => ({
        menuId, buttonCode: button.buttonCode, detailTableIndex: 0, parentData,
        params: { [flow.idField]: node.row[flow.idField], [flow.xField]: node.x, [flow.yField]: node.y }
      })))
      for (const node of changed) {
        node.row[flow.xField] = node.x
        node.row[flow.yField] = node.y
      }
      ElMessage.success('节点位置已保存')
    } catch (error) {
      showFailure(error, '节点位置保存失败，请刷新核对后重试')
    } finally { savingFlow.value = false }
  }

  return { showFlow, savingFlow, isFlowPage, flowButton, toggleFlow, saveFlow }
}
