<template>
  <section v-loading="busy" class="record-editor">
    <el-card shadow="never">
      <template #header>
        <div class="actions">
          <strong>{{ localized(i18nRoot().menuName, config.pageName) }}</strong>
          <el-pagination v-if="total" small :current-page="page" :page-size="1" :total="total"
            layout="prev, jumper, next, total" @current-change="navigate" />
          <el-button class="wms-btn wms-btn--outline" v-for="btn in exportsFor(config)" :key="btn.buttonCode" icon="Download"
            @click="openExport(btn)">{{ btn.buttonName }}</el-button>
          <el-button class="wms-btn wms-btn--solid" icon="Plus" v-if="button(config, 'add')" type="primary" @click="navigate(0)">{{ sysText('新增') }}</el-button>
          <el-button class="wms-btn wms-btn--outline" icon="RefreshLeft" @click="navigate(adding ? 0 : page)">{{ sysText('重置') }}</el-button>
          <el-button class="wms-btn wms-btn--solid" icon="Check" v-if="writable" type="primary" @click="save">{{ sysText('保存') }}</el-button>
        </div>
      </template>
      <el-empty v-if="!header" :description="sysText('暂无可查看的记录')" />
      <el-form v-else :model="header" :disabled="!writable" @submit.prevent>
        <div class="fields" :style="{ '--columns': config.layout?.columns || 2 }">
          <div v-for="col in visible(config)" :key="col.field"
            :style="headerStyle?.({ row: header, column: { property: col.field } })">
            <label>{{ columnLabel(col) }}</label>
            <InlineEditCell v-if="editable(col)" v-model="header[col.field]" :col="col" :options="options(col.field)" />
            <div v-else class="readonly">
              <ColorValue v-if="col.controlTypeCode === 'ControlType_Color'" :value="header[col.field]" empty-text="—" />
              <template v-else>{{ displayDateTime(header[col.field]) ?? '—' }}</template>
            </div>
          </div>
        </div>
      </el-form>
    </el-card>
    <el-tabs v-model="activeTable" v-if="header && tables.length" type="border-card">
      <el-tab-pane v-for="(table, i) in tables" :key="i" :name="String(i)" :label="detailLabel(table, i)">
        <div class="actions">
          <el-button class="wms-btn wms-btn--solid" icon="Plus" v-if="writable && button(table, 'add')" type="primary" @click="append(table, i)">{{ sysText('添加行') }}</el-button>
          <el-button class="wms-btn wms-btn--outline" v-for="btn in exportsFor(table)" :key="btn.buttonCode" icon="Download"
            @click="openExport(btn, i)">{{ btn.buttonName }}</el-button>
          <span>{{ sysText('共') }} {{ rows[i]?.length || 0 }} {{ sysText('行') }}</span>
        </div>
        <el-table @selection-change="(lines: Line[]) => selectedLines[i] = lines" @sort-change="sortLines(i, $event)" :cell-style="lineStyle(table)"
          :data="displayRows(i)?.slice((linePages[i] - 1) * 50, linePages[i] * 50)" border max-height="450">
          <el-table-column v-if="exportsFor(table).length && exportKey(table.columnList)" type="selection" width="42" />
          <el-table-column v-for="col in visible(table)" :key="col.field" :prop="col.field"
            :sortable="col.isSortable !== false ? 'custom' : false" :label="columnLabel(col, i)" min-width="165">
            <template #default="{ row }">
              <InlineEditCell v-if="writable && editable(col, table) && (!row.original || button(table, 'edit'))"
                v-model="row.values[col.field]" :col="col" :options="options('detail:' + i + ':' + col.field)" />
              <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row.values[col.field]" />
              <span v-else>{{ displayDateTime(row.values[col.field]) }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="writable" width="80" fixed="right">
            <template #default="{ row }">
              <el-button icon="Delete" v-if="!row.original || button(table, 'delete')" link type="danger" @click="remove(i, rows[i].indexOf(row))">{{ sysText('移除') }}</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination v-if="rows[i]?.length > 50" v-model:current-page="linePages[i]"
          layout="prev, pager, next, jumper" :total="rows[i].length" :page-size="50" />
      </el-tab-pane>
    </el-tabs>
    <PageExportDialog ref="exportDialog" :get-dictionary-data="options" />
  </section>
</template>

<script setup lang="ts">
import { showFailure } from '@/utils/requestError'
import { displayDateTime } from '@/utils/displayDateTime'
import i18n from '@/locales'
import { sysText } from '@/locales/systemText'
import type { SortChange } from '../composables/tableSort'
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { menuApi, type MenuConfig, type DetailTableConfig, type ColumnConfig, type DocumentChange, type PageResult, type DynamicQueryParams } from '../api/menu'
import PageExportDialog from './PageExportDialog.vue'
import { detailScope, exportKey } from '../composables/exportScope'
import type { ButtonConfig } from '../api/menu'
import { buildParentData } from '../composables/pageFilters'
import { validateColumn } from '../composables/columnValidation'
import { cellColorStyle } from '../cellColor'
import ColorValue from './ColorValue.vue'
import InlineEditCell from './InlineEditCell.vue'

type Row = Record<string, any>
type Table = MenuConfig | DetailTableConfig
type Action = DocumentChange['action']
interface Line { values: Row; original?: Row }
type LocaleText = Record<string, string>
type FieldText = { label?: LocaleText }
type TableText = { tableLabel?: LocaleText; columns?: Record<string, FieldText> }
type EditorI18n = { menuName?: LocaleText; columns?: Record<string, FieldText>; detailTables?: Record<string, TableText> }
const props = defineProps<{
  config: MenuConfig & { pageName: string; pageType: string; i18nJson?: string; i18nData?: EditorI18n }
  menuId: string
  options: (field: string) => { id: any; text: string }[]
}>()
function i18nRoot(): EditorI18n {
  if (props.config.i18nData) return props.config.i18nData
  try { return JSON.parse(props.config.i18nJson || '{}') } catch { return {} }
}
function localized(text: LocaleText | undefined, fallback: string) {
  const locale = i18n.global.locale.value
  return text?.[locale] || text?.['zh-CN'] || text?.['en-US'] || fallback
}
function columnLabel(col: ColumnConfig, detailIndex?: number) {
  const root = i18nRoot()
  const columns = detailIndex == null ? root.columns : root.detailTables?.[String(detailIndex)]?.columns
  return localized(columns?.[col.field]?.label, col.columnName || col.field)
}
function detailLabel(table: DetailTableConfig, index: number) {
  const text = i18nRoot().detailTables?.[String(index)]?.tableLabel
  return localized(text, table.tableLabel || `${sysText('明细')} ${index + 1}`)
}
const user = useUserStore()
const busy = ref(false)
const tables = computed(() => props.config.pageType === 'document' ? props.config.detailTables || [] : [])
const header = ref<Row>()
const headerStyle = computed(() => cellColorStyle(props.config.columnList))
function lineStyle(table: DetailTableConfig) {
  const style = cellColorStyle(table.columnList)
  return style && (({ row, column }: { row: Line, column: { property?: string } }) =>
    style({ row: row.values, column }))
}
const rows = ref<Line[][]>([])
const activeTable = ref('0')
const linePages = ref<number[]>([])
// Keep the display order separate so editing a cell cannot move the focused row.
const sortedLines = ref<Record<number, Line[]>>({})
const displayRows = (index: number) => sortedLines.value[index] ?? rows.value[index]
const collator = new Intl.Collator(undefined, { numeric: true })
function sortLines(index: number, { prop, order }: SortChange) {
  linePages.value[index] = 1
  if (!order) {
    delete sortedLines.value[index]
    return
  }
  sortedLines.value[index] = [...rows.value[index]].sort((a, b) => {
    const x = a.values[prop]
    const y = b.values[prop]
    const diff = typeof x === 'number' && typeof y === 'number' ? x - y
      : collator.compare(String(x ?? ''), String(y ?? ''))
    return order === 'descending' ? -diff : diff
  })
}
const removed = ref<DocumentChange[]>([])
const page = ref(1)
const total = ref(0)
const adding = ref(false)
const writable = computed(() => header.value && button(props.config, adding.value ? 'add' : 'edit'))
const visible = (table: Table) => table.columnList?.filter(c => !c.isHidden && c.controlTypeCode !== 'ControlType_Password') || []
const editable = (col: ColumnConfig, table?: DetailTableConfig) =>
  !col.isReadonly && !col.isPrimaryKey && !table?.dataMapping?.some(m => m.targetField === col.field)

function button(table: Table, action: Action) {
  const type = { add: 'Add', edit: 'Edit', delete: 'Delete' }[action]
  const btn = table.buttonList?.find(b => b.typeCode === 'ButtonType_' + type + 'Button' && b.buttonConfigType === 'sql')
  return btn?.id && user.hasButtonPermission(String(btn.id)) ? btn.buttonCode : undefined
}

function draft(table: Table, source: Row = {}) {
  return Object.fromEntries((table.columnList || []).map(c => {
    let value = source[c.field] ?? (c.controlTypeCode === 'ControlType_Boolean' ? 0 : null)
    if (c.controlTypeCode === 'ControlType_Boolean') value = Number(value)
    if (c.controlTypeCode === 'ControlType_MultiSelect' || c.controlTypeCode === 'ControlType_MultiTreeSelect') value = value ? String(value).split(',') : []
    if (c.controlTypeCode === 'ControlType_Password') value = ''
    return [c.field, value]
  }))
}

function append(table: DetailTableConfig, index: number) {
  const line = { values: draft(table) }
  rows.value[index].push(line)
  sortedLines.value[index]?.push(line)
  linePages.value[index] = Math.ceil(rows.value[index].length / 50)
}
function remove(index: number, position: number) {
  const [row] = rows.value[index].splice(position, 1)
  const sorted = sortedLines.value[index]
  if (sorted) sorted.splice(sorted.indexOf(row), 1)
  linePages.value[index] = Math.max(1, Math.ceil(rows.value[index].length / 50))
  if (row.original) removed.value.push(change(tables.value[index], 'delete', row.original, index))
}

const exportDialog = ref<InstanceType<typeof PageExportDialog>>()
const selectedLines = ref<Record<number, Line[]>>({})
const savedHeader = ref<Row>()
function exportsFor(table: Table) {
  return (table.buttonList || []).filter(b => b.typeCode === 'ButtonType_ExportButton' && b.id &&
    user.hasButtonPermission(String(b.id)))
}

function openExport(btn: ButtonConfig, index?: number) {
  if (busy.value) return
  if (adding.value || snapshot() !== baseline) {
    return ElMessage.warning(sysText('请先保存或取消当前行的编辑'))
  }
  if (index == null) {
    const key = exportKey(props.config.columnList)
    return exportDialog.value?.open(btn, {
      menuId: props.menuId, pageName: props.config.pageName, params: {}, current: page.value, size: 1,
      primaryKey: key, rows: savedHeader.value ? [savedHeader.value] : [], selected: [],
      detailCount: tables.value.length, sortField: props.config.sortField || key,
      sortOrder: props.config.sortOrder, byKey: !!key
    })
  }
  const table = tables.value[index]
  const current = linePages.value[index] || 1
  const lines = displayRows(index).slice((current - 1) * 50, current * 50)
  exportDialog.value?.open(btn, detailScope(table, index, savedHeader.value, {
    menuId: props.menuId, pageName: detailLabel(table, index), current, size: 50,
    rows: lines.map(line => line.original!), byKey: !!exportKey(table.columnList),
    selected: (selectedLines.value[index] || []).filter(line => lines.includes(line)).map(line => line.original!),
    sortField: exportKey(table.columnList), sortOrder: 'ASC'
  }))
}

let baseline = ''
const snapshot = () => JSON.stringify([header.value, rows.value, removed.value])
async function navigate(target: number) {
  if (busy.value) return
  if (snapshot() !== baseline && !await ElMessageBox.confirm(sysText('放弃尚未保存的修改？')).then(() => true, () => false)) return
  await load(target)
}

// request 已解包响应，统一在这里适配 axios 的静态类型。
function query(params: DynamicQueryParams) {
  return menuApi.queryDynamicData(params) as unknown as Promise<PageResult<Row>>
}

async function load(target: number, locateKey?: string) {
  busy.value = true
  try {
    const result = target ? await query({ menuId: props.menuId, pageNum: target, pageSize: 1, locateKey,
      sortField: props.config.sortField || props.config.columnList?.find(col => col.isPrimaryKey)?.field, sortOrder: props.config.sortOrder }) : undefined
    const source = result?.records[0]
    const lines = await Promise.all(tables.value.map(async (table, index) => {
      if (!source) return []
      if (!table.dataMapping?.length || table.dataMapping.some(m => source[m.sourceField] == null)) {
        throw new Error(sysText('请检查明细关联字段，单头必须返回非空关联值'))
      }
      const key = table.columnList?.find(col => col.isPrimaryKey)?.field
      const records: Row[] = []
      for (let pageNum = 1; ; pageNum++) {
        const detail = await query({ menuId: props.menuId, detailTableIndex: index, sortField: key,
          parentData: buildParentData(source, table.dataMapping), pageNum, pageSize: 200 })
        records.push(...detail.records)
        if (records.length >= Number(detail.total)) break
        if (!key || !detail.records.length) throw new Error(sysText('明细分页需要稳定主键，请检查配置后重试'))
      }
      if (key && new Set(records.map(row => row[key])).size !== records.length) throw new Error(sysText('明细主键重复，请刷新重试'))
      return records.map(record => ({ values: draft(table, record), original: draft(table, record) }))
    }))
    if (locateKey) {
      const key = props.config.columnList?.find(col => col.isPrimaryKey)?.field || 'id'
      if (String(source?.[key]) !== String(locateKey)) throw new Error(sysText('记录位置已变化，请重新加载'))
    }
    if (result) total.value = Number(result.total)
    page.value = Number(result?.current || target || 1)
    linePages.value = lines.map(() => 1)
    savedHeader.value = source
    selectedLines.value = {}
    adding.value = !source
    header.value = (source || button(props.config, 'add')) ? draft(props.config, source) : undefined
    sortedLines.value = {}
    rows.value = lines
    removed.value = []
    baseline = snapshot()
  } catch (error: any) {
    showFailure(error, sysText('加载失败'))
  } finally { busy.value = false }
}

function change(table: Table, action: Action, values: Row, detailTableIndex?: number): DocumentChange {
  const buttonCode = button(table, action)
  if (!buttonCode) throw new Error(sysText('请检查 SQL 按钮配置和操作权限'))
  if (action !== 'delete') {
    for (const col of visible(table)) {
      const value = values[col.field]
      if (editable(col, detailTableIndex == null ? undefined : tables.value[detailTableIndex])) {
        validateColumn({ ...col, columnName: columnLabel(col, detailTableIndex) }, value)
      }
    }
  }
  return { detailTableIndex, buttonCode, action, values: Object.fromEntries(
    Object.entries(values).map(([k, v]) => [k, Array.isArray(v) ? v.join(',') : v])) }
}

async function save() {
  if (busy.value || !header.value) return
  busy.value = true
  try {
    const main = change(props.config, adding.value ? 'add' : 'edit', header.value)
    const changes = [...removed.value]
    rows.value.forEach((lines, i) => lines.forEach(line => {
      if (JSON.stringify(line.original) !== JSON.stringify(line.values)) {
        try {
          changes.push(change(tables.value[i], line.original ? 'edit' : 'add', line.values, i))
        } catch (error: any) {
          activeTable.value = String(i)
          const pos = displayRows(i).indexOf(line)
          linePages.value[i] = Math.floor(pos / 50) + 1
          throw new Error(sysText('{0}第 {1} 行，{2}', detailLabel(tables.value[i], i), pos + 1, error.message))
        }
      }
    }))
    if (changes.length > 1000) throw new Error(sysText('一次最多保存 1000 行变更'))
    const key = await menuApi.saveDocument(props.menuId, main, changes)
    ElMessage.success(sysText('保存成功'))
    header.value = undefined
    baseline = snapshot()
    await load(page.value, key)
  } catch (error: any) {
    showFailure(error, sysText('保存失败'))
  } finally { busy.value = false }
}

onMounted(() => load(1))
</script>

<style scoped>
.record-editor { display: grid; gap: 12px; grid-template-columns: minmax(0, 1fr); }
.actions { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.actions strong { margin-right: auto; }
.fields { display: grid; gap: 4px 20px; grid-template-columns: repeat(var(--columns), minmax(0, 1fr)); }
.readonly { padding: 10px 0 18px; overflow-wrap: anywhere; }
.el-table { margin-top: 12px; }
@media (max-width: 760px) { .fields { grid-template-columns: 1fr; } }
</style>
