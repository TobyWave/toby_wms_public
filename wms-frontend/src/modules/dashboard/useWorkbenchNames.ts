import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/store/modules/user'
import { useSystemConfigStore } from '@/store/modules/systemConfig'

export function useWorkbenchNames() {
  const { t } = useI18n()
  const user = useUserStore()
  const system = useSystemConfigStore()
  const displayName = computed(() => user.username === 'admin' && user.nickname === '超级管理员'
    ? t('workbench.admin') : user.nickname || user.username)
  const systemName = computed(() => {
    const name = system.systemName
    if (!name) return t('workbench.system')
    return name
  })
  return { displayName, systemName }
}
