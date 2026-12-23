<template>
  <el-button v-if="agent?.features.value.designer" link type="primary" @click="open">✦ 配置助手</el-button>
  <el-dialog v-model="visible" class="agent-draft-dialog" append-to-body title="配置助手 · 只读查询草稿" width="min(960px, 94vw)" @closed="reset">
    <el-radio-group v-model="mode" size="small">
      <el-radio-button value="sql">SQL 草稿</el-radio-button>
      <el-radio-button value="plan">结构化草稿</el-radio-button>
    </el-radio-group>
    <el-input v-model="prompt" type="textarea" :rows="3" maxlength="2000" show-word-limit
      placeholder="提供表名、字段和需求。例如按 demo_items.category 分组，统计 score 超过 80 的记录数" />
    <div v-if="mode === 'plan'" class="dict">
      <el-select v-model="table" clearable :value-on-clear="() => ''" filterable placeholder="可选授权表，可留空" :loading="loadingTables">
        <el-option v-for="name in tables" :key="name" :label="name" :value="name" />
      </el-select>
      <p v-if="table">授权字段：{{ fields.length ? fields.join('、') : (loadingFields ? '加载中…' : '暂无字段') }}</p>
      <p v-else>未选表时不发送字段字典。字典仅包含管理员授权的表和字段。</p>
    </div>
    <el-checkbox v-model="include" :disabled="!sql">附带当前 SQL，发送前请确认已脱敏</el-checkbox>
    <p class="hint">发送前将确认这些数据：{{ sendItems.join('、') }}。原 SQL 默认不发送。</p>
    <div class="compare">
      <section>当前 SQL<pre>{{ sql || '暂无查询' }}</pre></section>
      <section>建议 SQL<pre>{{ draftSql || '等待生成' }}</pre></section>
    </div>
    <div v-if="mode === 'plan' && plan" class="preview">
      <p>模型建议列：{{ plan.columns.map(col => col.columnName || col.field).join('、') || '无' }}</p>
      <el-button :loading="previewing" :disabled="busy" @click="preview">校验预览</el-button>
      <p class="hint">生成后需手动校验。系统会执行只读查询以读取真实列，再与当前配置合并，不会自动保存。</p>
    </div>
    <div v-if="previewed" class="preview">
      <h4>配置变化</h4>
      <ul><li v-for="item in changes" :key="item">{{ item }}</li></ul>
      <el-checkbox v-if="removed.length" v-model="dropMissing">确认移除新 SQL 中不存在的列</el-checkbox>
      <h4>颜色规则</h4>
      <ul v-if="colorLines.length"><li v-for="item in colorLines" :key="item">{{ item }}</li></ul>
      <p v-else class="hint">当前预览没有颜色规则。</p>
      <h4>列预览</h4>
      <el-table :data="merged" size="small" max-height="240">
        <el-table-column prop="field" label="字段" min-width="120" />
        <el-table-column prop="columnName" label="列名" min-width="120" />
        <el-table-column label="颜色规则" min-width="180">
          <template #default="{ row }">
            <span v-for="(rule, i) in row.colorRules" :key="i" :style="{ color: rule.color }">
              {{ rule.scope === 'row' ? '整行' : '单列' }} {{ rule.color }}
            </span>
            <span v-if="!row.colorRules?.length">—</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <p>仅将上方列出的数据发给配置模型。应用后请检查字段、查询范围和业务口径。保存和发布仍由原有功能完成。</p>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button :loading="busy" :disabled="!prompt.trim() || (mode === 'plan' && (loadingTables || loadingFields || (!!table && !fields.length)))" @click="create">生成草稿</el-button>
      <el-button type="primary" :disabled="!canApply || busy || previewing" @click="apply">应用到编辑器</el-button>
    </template>
  </el-dialog>
</template>
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'
import type { ColumnConfig } from '@/modules/system/types/menuConfig'
import { generate, generatePlan, getFields, listTables, useAgent, type MenuPlan } from './agent'
import { applySqlDraft, canApplyPlan } from './draftApply'
import { describeDraftChanges } from './draftDiff'
import { createDraftGate } from './draftGate'
import { cloneColumns, mergeDraftColumns } from './draftMerge'
import { normalizePlan } from './draftPlan'
import { buildPlanContext, describeSend, type DraftMode } from './draftSend'

const agent = useAgent()
const props = withDefaults(defineProps<{ sql: string; columns?: ColumnConfig[] }>(), { columns: () => [] })
const emit = defineEmits<{ apply: [payload: { sql: string; columns: ColumnConfig[] }] }>()
const visible = ref(false)
const busy = ref(false)
const previewing = ref(false)
const loadingTables = ref(false)
const loadingFields = ref(false)
const prompt = ref('')
const include = ref(false)
const mode = ref<DraftMode>('sql')
const table = ref('')
const tables = ref<string[]>([])
const fields = ref<string[]>([])
const draft = ref('')
const plan = ref<MenuPlan | null>(null)
const generated = ref<ColumnConfig[]>([])
const previewed = ref(false)
const dropMissing = ref(false)
const gate = createDraftGate()
const tableGate = createDraftGate()
const fieldGate = createDraftGate()

const sendItems = computed(() => describeSend({
  mode: mode.value, prompt: prompt.value, includeSql: include.value, sql: props.sql,
  table: table.value || '', fields: fields.value
}))
const draftSql = computed(() => mode.value === 'plan' ? plan.value?.sql || '' : draft.value)
const mergeResult = computed(() => previewed.value
  ? mergeDraftColumns(props.columns, generated.value, plan.value?.columns || [], { dropMissing: dropMissing.value })
  : { columns: [] as ColumnConfig[], removed: [] as ColumnConfig[], unknownPlanFields: [] as string[] })
const merged = computed(() => mergeResult.value.columns)
const removed = computed(() => mergeResult.value.removed)

const changes = computed(() => previewed.value ? describeDraftChanges({
  sql: props.sql, nextSql: plan.value?.sql || '', columns: props.columns, nextColumns: merged.value,
  removed: removed.value, dropMissing: dropMissing.value
}) : [])
const colorSymbols = { gt: '>', ge: '≥', eq: '=', lt: '<', le: '≤', ne: '≠' } as const
const colorLines = computed(() => merged.value.flatMap(col => (col.colorRules || []).map(rule => {
  const labels = new Map(merged.value.map(item => [item.field, item.columnName || item.field]))
  const left = labels.get(rule.field) || rule.field
  const right = rule.valueType === 'field' ? (labels.get(rule.value) || rule.value) : rule.value
  return (col.columnName || col.field) + ' · ' + (rule.scope === 'row' ? '整行' : '当前列') + ' ' + left + ' ' + colorSymbols[rule.operator] + ' ' + right + ' → ' + rule.color
})))
const canApply = computed(() => mode.value === 'sql'
  ? !!draft.value
  : canApplyPlan({ previewed: previewed.value, dropMissing: dropMissing.value, removedCount: removed.value.length, confirmedDrop: dropMissing.value }))

function invalidateDraft() {
  gate.invalidate()
  draft.value = ''
  plan.value = null
  generated.value = []
  previewed.value = false
  dropMissing.value = false
  busy.value = false
  previewing.value = false
}
watch([prompt, include, mode, table, () => props.sql, () => props.columns], invalidateDraft)
watch(table, loadFields)

async function open() {
  visible.value = true
  if (mode.value === 'plan') await loadTables()
}
watch(mode, value => { if (visible.value && value === 'plan') loadTables() })

async function loadTables() {
  const id = tableGate.next()
  loadingTables.value = true
  try {
    const result = await tableGate.take(id, listTables())
    if (result) tables.value = result
  } catch (e) {
    if (!tableGate.stale(id)) ElMessage.error(e instanceof Error ? e.message : '无法加载授权表')
  } finally {
    if (!tableGate.stale(id)) loadingTables.value = false
  }
}

async function loadFields() {
  fields.value = []
  const name = (table.value || '').trim()
  if (!name) {
    fieldGate.invalidate()
    loadingFields.value = false
    return
  }
  const id = fieldGate.next()
  loadingFields.value = true
  try {
    const result = await fieldGate.take(id, getFields(name))
    if (result) fields.value = result
  } catch (e) {
    if (!fieldGate.stale(id)) ElMessage.error(e instanceof Error ? e.message : '无法加载授权字段')
  } finally {
    if (!fieldGate.stale(id)) loadingFields.value = false
  }
}

function reset() {
  invalidateDraft()
  loadingTables.value = false
  loadingFields.value = false
  tableGate.invalidate()
  fieldGate.invalidate()
  prompt.value = ''
  include.value = false
  mode.value = 'sql'
  table.value = ''
  tables.value = []
  fields.value = []
}

async function create() {
  if (!prompt.value.trim() || busy.value || previewing.value) return
  const version = agent?.features.value.version || 0
  const confirmation = gate.next()
  try {
    await ElMessageBox.confirm(
      (version ? '将向个人模型发送：' : '将向部署默认模型发送：') + '\n' + sendItems.value.join('\n') + '\n请确认以上内容已脱敏。原 SQL 默认不发送。',
      '确认发送',
      { type: 'warning', confirmButtonText: '发送给模型', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  if (!visible.value || gate.stale(confirmation)) return
  invalidateDraft()
  const id = gate.next()
  busy.value = true
  try {
    if (mode.value === 'sql') {
      const result = await gate.take(id, generate('draft', prompt.value, include.value ? props.sql : '', version))
      if (result !== undefined) draft.value = result
    } else {
      const result = await gate.take(id, generatePlan(prompt.value, buildPlanContext({
        includeSql: include.value, sql: props.sql, table: table.value || '', fields: fields.value
      }), (table.value || '').trim(), version))
      if (result) plan.value = normalizePlan(result)
    }
  } catch (e) {
    if (!gate.stale(id)) ElMessage.error(e instanceof Error ? e.message : '生成失败')
  } finally {
    if (!gate.stale(id)) busy.value = false
  }
}

async function preview() {
  if (!plan.value?.sql || previewing.value) return
  const sql = plan.value.sql.trim()
  if (sql.endsWith(';') || sql.endsWith('；')) {
    ElMessage.warning('SQL语句不能以分号结尾，请调整草稿后再校验')
    return
  }
  const id = gate.next()
  previewing.value = true
  previewed.value = false
  try {
    const result = await gate.take(id, menuApi.generateColumnsFromSql(sql))
    if (!result) return
    const keys = new Set(result.map(column => column.field?.toLowerCase()))
    if (!result.length || keys.size !== result.length || result.some(column => !column.field)) {
      throw new Error('请为查询结果设置非空且唯一的字段别名')
    }
    if (plan.value.columns.some(c => !result.some(col => col.field === c.field))) {
      throw new Error('草稿字段与 SQL 返回列不一致，请核对别名后重新生成')
    }
    generated.value = result
    previewed.value = true
    dropMissing.value = false
  } catch (e) {
    if (!gate.stale(id)) ElMessage.error(e instanceof Error ? e.message : '校验预览失败')
  } finally {
    if (!gate.stale(id)) previewing.value = false
  }
}

function apply() {
  if (mode.value === 'sql') {
    if (!draft.value) return
    emit('apply', applySqlDraft(draft.value, props.columns))
  } else {
    if (!canApply.value || !plan.value) return
    emit('apply', { sql: plan.value.sql, columns: cloneColumns(merged.value) })
  }
  visible.value = false
}
</script>
<style scoped>
:global(.agent-draft-dialog .el-dialog__body) { max-height: 65vh; overflow: auto; }
.dict, .preview { margin-top: 12px; }
.dict { display: grid; gap: 8px; }
.hint, .preview p { margin: 8px 0; color: var(--el-text-color-secondary); }
.compare { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; margin-top: 12px; }
pre { white-space: pre-wrap; overflow-wrap: anywhere; padding: 12px; min-height: 130px; max-height: 36vh; overflow: auto; background: var(--el-fill-color-light); }
h4 { margin: 12px 0 6px; font-size: 14px; }
ul { margin: 0; padding-left: 18px; }
</style>
