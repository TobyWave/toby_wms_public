<template>
  <el-dialog v-model="visible" append-to-body destroy-on-close width="min(960px, 94vw)" top="5vh"
    :title="sysText('导出配置') + ' · ' + target?.buttonName">
    <GuideLink topic="export" />
    <el-radio-group v-model="custom" :disabled="busy">
      <el-radio-button :value="false">{{ sysText('页面查询') }}</el-radio-button>
      <el-radio-button :value="true">{{ sysText('自定义 SQL') }}</el-radio-button>
    </el-radio-group>
    <p class="hint">{{ custom
      ? sysText('读取 SELECT 返回的字段。保留页面主键和筛选字段，辅助列可以不勾选。')
      : sysText('保存时复制当前页面查询，默认勾选可见列。页面查询修改后请重新同步。') }}</p>
    <div v-if="custom">
      <SqlEditor v-model="sql" placeholder="SELECT ..." />
      <div class="tools">
        <el-button class="wms-btn wms-btn--business" :loading="busy" @click="readFields">{{ sysText('从 SQL 读取字段') }}</el-button>
        <el-button class="wms-btn wms-btn--solid" :disabled="busy" @click="rows.push({ column: { field: '', columnName: '' }, enabled: true })">
          {{ sysText('添加字段') }}
        </el-button>
        <el-text v-if="sql.trim() !== verified" type="warning">{{ sysText('请核对 SQL 与勾选字段') }}</el-text>
      </div>
    </div>
    <div class="tools">
      <strong>{{ sysText('导出列') }} {{ selected.length }} / {{ rows.length }}</strong>
      <el-button link type="primary" @click="rows.forEach(r => r.enabled = !missing(r))">{{ sysText('全选') }}</el-button>
      <el-button link @click="rows.forEach(r => r.enabled = false)">{{ sysText('取消全选') }}</el-button>
      <el-button v-if="!custom" link type="primary" @click="syncPage">{{ sysText('同步页面列') }}</el-button>
    </div>
    <el-table v-loading="busy" :data="rows" border max-height="40vh" size="small"
      :empty-text="sysText('请先读取字段或添加字段')">
      <el-table-column width="48" align="center">
        <template #default="{ row }"><el-checkbox v-model="row.enabled" :aria-label="row.column.field" /></template>
      </el-table-column>
      <el-table-column :label="sysText('SQL 结果字段')" min-width="180">
        <template #default="{ row }">
          <el-input v-if="custom" v-model.trim="row.column.field" :placeholder="sysText('字段名')" />
          <span v-else>{{ row.column.field }}</span>
          <el-text v-if="missing(row)" type="danger">{{ sysText('查询中缺少该字段') }}</el-text>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('Excel 表头')" min-width="180">
        <template #default="{ row }">
          <el-input v-model="row.column.columnName" :disabled="!row.enabled" :placeholder="row.column.field" />
        </template>
      </el-table-column>
      <el-table-column :label="sysText('操作')" width="158">
        <template #default="{ $index }">
          <el-button link type="primary" :disabled="!$index" @click="move($index, -1)">{{ sysText('上移') }}</el-button>
          <el-button link type="primary" :disabled="$index === rows.length - 1" @click="move($index, 1)">{{ sysText('下移') }}</el-button>
          <el-button v-if="custom" link type="danger" @click="rows.splice($index, 1)">{{ sysText('删除') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <el-button class="wms-btn wms-btn--outline" @click="visible = false">{{ sysText('取消') }}</el-button>
      <el-button class="wms-btn wms-btn--solid" :disabled="busy || !selected.length" @click="save">{{ sysText('保存配置') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import GuideLink from '@/modules/system/views/menu/editor/GuideLink.vue'
import { computed, defineAsyncComponent, ref, shallowRef } from 'vue'
import { ElMessage } from 'element-plus'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { menuApi } from '@/modules/system/api/menu'
import { duplicateField, mergeExportFields, type ExportField, type ExportRow } from './exportColumns'

const SqlEditor = defineAsyncComponent(() => import('../../components/SqlEditor.vue'))
type Source = { sqlText?: string; columnList?: ExportField[] }
type Button = { buttonName?: string; sqlText?: string; pageConfig?: Source }
const target = shallowRef<Button>()
const visible = ref(false)
const busy = ref(false)
const custom = ref(false)
const sql = ref('')
const verified = ref('')
const fields = ref<string[]>([])
const pageRows = ref<ExportRow[]>([])
const reportRows = ref<ExportRow[]>([])
const rows = computed(() => custom.value ? reportRows.value : pageRows.value)
const selected = computed(() => rows.value.filter(r => r.enabled))
let page: Source = {}
let request = 0

function syncPage() {
  pageRows.value = (page.columnList || []).map(c => ({ column: { ...c }, enabled: !c.isHidden }))
}

function open(button: Button, source: Source) {
  request++
  busy.value = false
  page = source
  target.value = button
  const saved = (button.pageConfig?.columnList || []).map(c => ({ column: { ...c }, enabled: true }))
  sql.value = button.sqlText?.trim() || page.sqlText?.trim() || ''
  custom.value = sql.value !== page.sqlText?.trim() || !page.columnList?.length
  syncPage()
  if (!custom.value && saved.length) {
    pageRows.value = mergeExportFields(page.columnList || [], saved, [])
  }
  reportRows.value = saved
  fields.value = []
  verified.value = ''
  visible.value = true
}
defineExpose({ open })

function missing(row: ExportRow) {
  if (!custom.value) return row.missing
  return fields.value.length > 0 && verified.value === sql.value.trim() && !fields.value.includes(row.column.field)
}

async function readFields() {
  const query = sql.value.trim()
  if (!query) return ElMessage.warning(sysText('请先输入SQL查询语句'))
  const id = ++request
  busy.value = true
  try {
    const result = await menuApi.generateColumnsFromSql(query)
    if (request !== id || query !== sql.value.trim()) return
    const duplicate = duplicateField(result.map(c => c.field))
    if (duplicate) return ElMessage.warning(sysText('字段重复，请设置不同的别名：{0}', duplicate))
    fields.value = result.map(c => c.field)
    verified.value = query
    reportRows.value = mergeExportFields(result, reportRows.value.filter(r => r.column.field), page.columnList || [])
  } catch (e) {
    if (request === id) showFailure(e, sysText('读取字段失败'))
  } finally {
    if (request === id) busy.value = false
  }
}

function move(index: number, by: number) {
  const [row] = rows.value.splice(index, 1)
  rows.value.splice(index + by, 0, row)
}

async function save() {
  const query = (custom.value ? sql.value : page.sqlText)?.trim()
  if (!query) return ElMessage.warning(sysText('请先输入SQL查询语句'))
  if (selected.value.some(r => !r.column.field?.trim())) {
    return ElMessage.warning(sysText('请核对 SQL 与勾选字段'))
  }
  if (custom.value && verified.value !== query && !query.includes('#{')) {
    const button = target.value
    await readFields()
    if (!visible.value || target.value !== button || verified.value !== query || sql.value.trim() !== query) return
  }
  if (!selected.value.length || selected.value.some(r => !r.column.field?.trim() || missing(r))) {
    return ElMessage.warning(sysText('请核对 SQL 与勾选字段'))
  }
  const duplicate = duplicateField(selected.value.map(r => r.column.field))
  if (duplicate) return ElMessage.warning(sysText('字段重复，请设置不同的别名：{0}', duplicate))
  const columnList = selected.value.map(({ column }) => ({
    ...column, columnName: column.columnName?.trim() || column.field
  }))
  Object.assign(target.value!, {
    buttonConfigType: 'sql', sqlText: query, pageConfig: { columnList },
    pageType: '', pageValue: '', formFields: '', apiUrl: '', apiMethod: '', apiParams: ''
  })
  visible.value = false
}
</script>

<style scoped>
.tools { display: flex; gap: 12px; align-items: center; margin: 12px 0; }
.tools :deep(.el-button) { margin: 0; }
.hint { color: var(--el-text-color-secondary); margin: 12px 0; }
</style>
