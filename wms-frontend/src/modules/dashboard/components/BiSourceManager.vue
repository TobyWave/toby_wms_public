<template>
  <el-dialog v-model="visible" :title="sysText('BI 数据源管理')" width="min(960px, 94vw)" append-to-body
    :close-on-click-modal="false" :before-close="close">
    <template v-if="!form">
      <el-button icon="Plus" type="primary" @click="edit()">{{ sysText('新增 SQL 数据源') }}</el-button>
      <el-button icon="DocumentCopy" @click="example">{{ sysText('使用分组统计示例') }}</el-button>
      <el-table :data="sources" max-height="55vh" :empty-text="sysText('暂无 SQL 数据源，可从分组统计示例开始')">
        <el-table-column prop="name" :label="sysText('名称')" />
        <el-table-column prop="sourceCode" :label="sysText('编码')" />
        <el-table-column :label="sysText('权限菜单')">
          <template #default="{ row }">{{ menus.find(m => m.id === row.accessMenuId)?.name || sysText('菜单不可用') }}</template>
        </el-table-column>
        <el-table-column prop="refreshInterval" :label="sysText('刷新（秒）')" width="105" />
        <el-table-column :label="sysText('状态')" width="80">
          <template #default="{ row }">{{ row.enabled ? sysText('启用') : sysText('停用') }}</template>
        </el-table-column>
        <el-table-column :label="sysText('操作')" width="150">
          <template #default="{ row }">
            <el-button icon="Edit" link type="primary" @click="edit(row)">{{ sysText('编辑 / 测试') }}</el-button>
            <el-popconfirm :title="sysText('确认删除数据源？')" @confirm="remove(row.id)">
              <template #reference><el-button icon="Delete" link type="danger">{{ sysText('删除') }}</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </template>
    <template v-else>
      <el-form label-position="top" :disabled="busy">
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item :label="sysText('名称')"><el-input v-model.trim="form.name" maxlength="100" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item :label="sysText('编码')"><el-input v-model.trim="form.sourceCode" maxlength="64" /></el-form-item></el-col>
          <el-col :span="5"><el-form-item :label="sysText('刷新间隔（秒）')"><el-input-number v-model="form.refreshInterval" :min="5" :max="86400" :precision="0" /></el-form-item></el-col>
          <el-col :span="3"><el-form-item :label="sysText('启用')"><el-switch v-model="form.enabled" /></el-form-item></el-col>
        </el-row>
        <el-form-item :label="sysText('权限菜单 · 有权访问此菜单的用户可读取查询结果，请只选择需要展示的统计字段')">
          <el-select v-model="form.accessMenuId" filterable :placeholder="sysText('选择业务菜单')">
            <el-option v-for="menu in menus" :key="menu.id" :label="menu.name" :value="menu.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="sysText('SQL · 当前业务库，单条 SELECT，字段建议使用 AS 别名，限时 10 秒')">
          <el-input v-model="form.sqlText" type="textarea" :rows="6" maxlength="16000" @input="result = undefined" />
        </el-form-item>
      </el-form>
      <el-alert v-if="error" :title="error" type="error" :closable="false" />
      <template v-if="result">
        <p>{{ sysText('已解析') }} {{ result.fields.length }} {{ sysText('个字段，') }}{{ result.truncated ? sysText('仅预览前 20 行') : '返回 ' + result.rows.length + ' 行' }}</p>
        <el-table :data="result.rows" max-height="220" border>
          <el-table-column v-for="col in result.fields" :key="col.name" :label="col.name + ' · ' + col.type" min-width="165">
            <template #default="{ row }">{{ row[col.name] }}</template>
          </el-table-column>
        </el-table>
      </template>
    </template>
    <template #footer>
      <el-button :icon="form ? 'Back' : 'Close'" :disabled="busy" @click="form ? form = undefined : visible = false">{{ form ? sysText('返回列表') : sysText('关闭') }}</el-button>
      <el-button icon="VideoPlay" v-if="form" :disabled="busy" @click="submit(true)">{{ sysText('测试查询并解析字段') }}</el-button>
      <el-button icon="Check" v-if="form" type="primary" :loading="busy" @click="submit(false)">{{ sysText('保存数据源') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { inlineFailure, showFailure } from '@/utils/requestError'
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { menuRoutes } from '@/router/menuRoutes'
import { biSourceApi, type BiSource, type BiData } from '../api/biSource'

const emit = defineEmits<{ changed: [] }>()
const user = useUserStore()
const menus = computed(() => {
  const routes = menuRoutes(user.menusList)
  return Array.from(routes.paths.entries()).flatMap(([id, path]) => {
    const menu = routes.resolve(path)
    return menu && path.startsWith('/page/') ? [{ id, name: menu.pageName + ' · ' + menu.menuCode }] : []
  })
})
const visible = ref(false)
const sources = ref<BiSource[]>([])
const form = ref<BiSource>()
const result = ref<BiData>()
const busy = ref(false)
const error = ref('')
async function show() {
  sources.value = await biSourceApi.list()
  form.value = undefined
  visible.value = true
}
function close(done: () => void) {
  if (!busy.value) done()
}
function edit(source?: BiSource) {
  error.value = ''
  result.value = undefined
  form.value = source ? { ...source } : { name: '', sourceCode: '', accessMenuId: '', sqlText: '', refreshInterval: 30, enabled: true }
}
function example() {
  edit()
  Object.assign(form.value!, {
    name: '分组统计', sourceCode: 'sample_groups',
    sqlText: "SELECT status AS label, COUNT(*) AS qty FROM fts_sys_menu WHERE deleted = 0 GROUP BY status"
  })
}
async function submit(test: boolean) {
  const data = form.value
  if (!data?.name || !/^[A-Za-z][A-Za-z0-9_-]{0,63}$/.test(data.sourceCode) || !data.accessMenuId
    || !data.sqlText.trim() || !data.refreshInterval) {
    return ElMessage.warning(sysText('请完整填写配置，编码以字母开头，可包含数字、下划线和短横线'))
  }
  busy.value = true
  error.value = ''
  result.value = undefined
  try {
    if (test) result.value = await biSourceApi.test(data)
    else {
      await biSourceApi.save(data)
      ElMessage.success(sysText('数据源已保存'))
      emit('changed')
      await show()
    }
  } catch (e: any) {
    error.value = inlineFailure(e)
  } finally { busy.value = false }
}
async function remove(id: string) {
  try {
    await biSourceApi.remove(id)
    emit('changed')
    await show()
  } catch (e: any) { showFailure(e, sysText('删除数据源失败')) }
}
defineExpose({ show })
</script>
