<template>
  <el-button class="wms-btn wms-btn--outline" @click="open">{{ copy.entry }}</el-button>
  <el-dialog
    v-model="visible"
    :title="copy.title"
    width="min(920px, 96vw)"
    append-to-body
    destroy-on-close
    :show-close="!busy"
    :close-on-click-modal="!busy"
    :close-on-press-escape="!busy"
  >
    <p class="help-hint">{{ copy.hint }}</p>
    <el-tabs v-model="tab">
      <el-tab-pane :label="copy.exportTab" name="export">
        <div v-loading="catalogLoading" class="panel">
          <el-button v-if="catalogFailed" @click="loadCatalog">{{ copy.retry }}</el-button>
          <template v-else>
            <div class="toolbar">
              <el-checkbox
                :model-value="allExportSelected"
                :indeterminate="exportIndeterminate"
                :disabled="!exportRows.length || busy"
                @change="toggleExportAll"
              >{{ copy.selectAll }}</el-checkbox>
              <el-input v-model="exportQuery" clearable :placeholder="copy.filter" class="filter" />
              <span class="muted">{{ copy.selected }} {{ selectedExport.length }} / {{ exportRows.length }}</span>
            </div>
            <el-empty v-if="!catalogLoading && !filteredExport.length" :description="copy.emptyExport" />
            <el-table v-else :data="filteredExport" row-key="key" max-height="360">
              <el-table-column width="42">
                <template #default="{ row }">
                  <el-checkbox
                    :model-value="exportSelectedKeys.has(row.key)"
                    :disabled="busy"
                    @change="toggleExportRow(row.key, $event)"
                  />
                </template>
              </el-table-column>
              <el-table-column :label="copy.name" min-width="160">
                <template #default="{ row }">{{ row.name || row.menuCode }}</template>
              </el-table-column>
              <el-table-column prop="menuCode" :label="copy.code" min-width="140" />
              <el-table-column :label="copy.locale" width="100">
                <template #default="{ row }">{{ localeLabel(row.locale) }}</template>
              </el-table-column>
            </el-table>
            <p v-if="exportFailed.length" class="warn">{{ copy.exportFailed }}</p>
            <ul v-if="exportFailed.length" class="fail-list">
              <li v-for="item in exportFailed" :key="item.menuCode + item.locale">
                {{ item.menuCode }} · {{ localeLabel(item.locale) }}
              </li>
            </ul>
            <p v-if="exporting" class="muted">{{ copy.exporting }} {{ exportDone }} / {{ exportTotal }}</p>
          </template>
        </div>
      </el-tab-pane>
      <el-tab-pane :label="copy.importTab" name="import">
        <div v-loading="catalogLoading" class="panel">
          <p class="help-hint">{{ copy.importHint }}</p>
          <div class="toolbar">
            <el-button :disabled="busy" @click="pickFile">{{ copy.chooseFile }}</el-button>
            <span v-if="fileName" class="muted">{{ fileName }}</span>
            <input ref="fileInput" class="file" type="file" accept="application/json,.json" @change="onFile" />
          </div>
          <el-alert v-if="importIssues.length" type="error" :title="copy.issues" :closable="false" show-icon>
            <ul class="fail-list">
              <li v-for="(issue, index) in importIssues" :key="index">{{ issueText(issue) }}</li>
            </ul>
          </el-alert>
          <el-button v-if="catalogFailed" @click="loadCatalog">{{ copy.retry }}</el-button>
          <el-table v-if="matchRows.length" :data="matchRows" row-key="key" max-height="320">
            <el-table-column width="42">
              <template #default="{ row }">
                <el-checkbox v-model="row.selected" :disabled="row.status === 'missing' || busy" />
              </template>
            </el-table-column>
            <el-table-column :label="copy.name" min-width="140">
              <template #default="{ row }">{{ row.name || row.menuCode }}</template>
            </el-table-column>
            <el-table-column prop="menuCode" :label="copy.code" min-width="120" />
            <el-table-column :label="copy.locale" width="90">
              <template #default="{ row }">{{ localeLabel(row.locale) }}</template>
            </el-table-column>
            <el-table-column :label="copy.status" width="90">
              <template #default="{ row }">{{ statusLabel(row.status) }}</template>
            </el-table-column>
            <el-table-column :label="copy.target" min-width="140">
              <template #default="{ row }">{{ row.status === 'missing' ? copy.noTarget : (row.targetName || row.menuCode) }}</template>
            </el-table-column>
            <el-table-column :label="copy.preview" width="80">
              <template #default="{ row }">
                <el-button link type="primary" @click="previewRow = row">{{ copy.preview }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="previewRow" class="preview">
            <div class="preview-head">
              <strong>{{ copy.previewTitle }} · {{ previewRow.menuCode }} · {{ localeLabel(previewRow.locale) }}</strong>
              <el-button link @click="previewRow = undefined">{{ copy.close }}</el-button>
            </div>
            <HelpArticle :doc="previewDoc" :sections="[]" />
          </div>
          <div v-if="importLogs.length" class="progress">
            <p class="muted">{{ copy.progress }} {{ importDone }} / {{ importTotal }}</p>
            <el-progress :percentage="importPercent" />
            <ul class="fail-list">
              <li v-for="item in importLogs" :key="item.key">
                {{ item.menuCode }} · {{ localeLabel(item.locale) }} · {{ item.label }}
                <span v-if="item.reason">（{{ item.reason }}）</span>
              </li>
            </ul>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
    <template #footer>
      <el-button :disabled="busy" @click="visible = false">{{ copy.cancel }}</el-button>
      <el-button
        v-if="tab === 'export'"
        type="primary"
        :disabled="busy || catalogFailed"
        :loading="exporting"
        @click="exportSelected"
      >{{ copy.exportAction }}</el-button>
      <el-button
        v-else
        type="primary"
        :disabled="busy || catalogFailed || !matchRows.length"
        :loading="importing"
        @click="confirmImport"
      >{{ copy.importAction }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import HelpArticle from './HelpArticle.vue'
import type { HelpDoc } from './helpTypes'
import { importHelpDoc, loadHelpCatalog, loadHelpForTransfer } from './transferApi'
import { transferText, type TransferCopy } from './transferText'
import {
  collectExportItems,
  exportableCatalog,
  matchHelpPack,
  normalizeCatalog,
  parseHelpPack,
  parseHelpPackText,
  runHelpImport,
  selectedImportRows,
  HELP_PACK_MAX_BYTES,
  serializeHelpPack,
  shouldEmitHelpChanged,
  type HelpCatalogRow,
  type HelpMatchRow,
  type HelpMatchStatus,
  type HelpPackIssue,
  type HelpTransferFailure
} from './transfer'

type ImportLog = { key: string; menuCode: string; locale: string; label: string; reason?: string }

const emit = defineEmits<{ changed: [] }>()
const { locale } = useI18n()
const copy = computed(() => transferText(String(locale.value)))

const visible = ref(false)
const tab = ref('export')
const catalogLoading = ref(false)
const catalogFailed = ref(false)
const catalog = ref<HelpCatalogRow[]>([])
const exportQuery = ref('')
const exportSelectedKeys = ref(new Set<string>())
const exporting = ref(false)
const exportDone = ref(0)
const exportTotal = ref(0)
const exportFailed = ref<HelpTransferFailure[]>([])
const fileInput = ref<HTMLInputElement>()
const fileName = ref('')
const importIssues = ref<HelpPackIssue[]>([])
const matchRows = ref<HelpMatchRow[]>([])
const previewRow = ref<HelpMatchRow>()
const importing = ref(false)
const importDone = ref(0)
const importTotal = ref(0)
const importLogs = ref<ImportLog[]>([])

const busy = computed(() => catalogLoading.value || exporting.value || importing.value)
const exportRows = computed(() =>
  exportableCatalog(catalog.value).map(row => ({ ...row, key: row.menuId + ':' + row.locale }))
)
const filteredExport = computed(() => {
  const query = exportQuery.value.trim().toLowerCase()
  if (!query) return exportRows.value
  return exportRows.value.filter(row =>
    [row.name, row.menuCode, row.locale].join(' ').toLowerCase().includes(query)
  )
})
const selectedExport = computed(() =>
  exportRows.value.filter(row => exportSelectedKeys.value.has(row.key))
)
const allExportSelected = computed(() =>
  exportRows.value.length > 0 && selectedExport.value.length === exportRows.value.length
)
const exportIndeterminate = computed(() =>
  selectedExport.value.length > 0 && selectedExport.value.length < exportRows.value.length
)
const previewDoc = computed<HelpDoc>(() => previewRow.value?.doc ?? {
  intro: '', steps: '', cautions: '', auto: false, faq: [], images: []
})
const importPercent = computed(() =>
  importTotal.value ? Math.round((importDone.value / importTotal.value) * 100) : 0
)

function localeLabel(value: string) {
  if (value === 'en-US') return 'English'
  if (value === 'th-TH') return 'ไทย'
  return '中文'
}

function statusLabel(status: HelpMatchStatus) {
  if (status === 'conflict') return copy.value.conflict
  if (status === 'missing') return copy.value.missing
  return copy.value.created
}

function issueText(issue: HelpPackIssue) {
  const labels: Record<HelpPackIssue['code'], keyof TransferCopy> = {
    json: 'issueJson',
    structure: 'issueStructure',
    empty: 'issueEmpty',
    count: 'issueCount',
    duplicate: 'issueDuplicate',
    locale: 'issueLocale',
    field: 'issueField',
    faq: 'issueFaq',
    image: 'issueImage',
    length: 'issueLength',
    size: 'issueSize'
  }
  const title = String(copy.value[labels[issue.code]])
  const where = [issue.menuCode, issue.locale, issue.field].filter(Boolean).join(' · ')
  return where ? `${title}：${where}` : title
}

async function open() {
  visible.value = true
  tab.value = 'export'
  resetImport()
  exportFailed.value = []
  exportSelectedKeys.value = new Set()
  exportQuery.value = ''
  await loadCatalog()
}

async function loadCatalog() {
  if (catalogLoading.value) return
  catalogLoading.value = true
  catalogFailed.value = false
  try {
    catalog.value = normalizeCatalog(await loadHelpCatalog())
    if (matchRows.value.length) rematch()
  } catch {
    catalogFailed.value = true
    catalog.value = []
  } finally {
    catalogLoading.value = false
  }
}

function toggleExportRow(key: string, value: unknown) {
  const next = new Set(exportSelectedKeys.value)
  if (value === true) next.add(key)
  else next.delete(key)
  exportSelectedKeys.value = next
}

function toggleExportAll(value: unknown) {
  exportSelectedKeys.value = value === true
    ? new Set(exportRows.value.map(row => row.key))
    : new Set()
}

async function exportSelected() {
  if (busy.value) return
  if (!selectedExport.value.length) {
    ElMessage.warning(copy.value.exportNone)
    return
  }
  exporting.value = true
  exportFailed.value = []
  exportDone.value = 0
  exportTotal.value = selectedExport.value.length
  try {
    const result = await collectExportItems(
      selectedExport.value,
      loadHelpForTransfer,
      done => { exportDone.value = done }
    )
    exportFailed.value = result.failed
    const pack = parseHelpPack({ items: result.items })
    if (!pack.ok || !result.items.length) {
      ElMessage.error(copy.value.exportEmpty)
      return
    }
    const json = serializeHelpPack(pack.pack)
    if (new Blob([json]).size > HELP_PACK_MAX_BYTES) {
      ElMessage.error(copy.value.issueSize)
      return
    }
    downloadJson(json, helpPackFileName())
    if (result.failed.length) ElMessage.warning(copy.value.exportFailed)
    else ElMessage.success(copy.value.exportDone)
  } finally {
    exporting.value = false
  }
}

function pickFile() {
  fileInput.value?.click()
}

async function onFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || busy.value) return
  resetImport()
  if (file.size > HELP_PACK_MAX_BYTES) {
    ElMessage.error(copy.value.issueSize)
    return
  }
  fileName.value = file.name
  try {
    const parsed = parseHelpPackText(await file.text(), file.size)
    if (!parsed.ok) {
      importIssues.value = parsed.issues
      return
    }
    if (!catalog.value.length && !catalogFailed.value) await loadCatalog()
    matchRows.value = matchHelpPack(parsed.pack, catalog.value)
  } catch {
    ElMessage.error(copy.value.parseFailed)
  }
}

function rematch() {
  const pack = {
    items: matchRows.value.map(row => ({
      menuCode: row.menuCode,
      name: row.name,
      locale: row.locale,
      doc: row.doc
    }))
  }
  const selected = new Set(matchRows.value.filter(row => row.selected).map(row => row.key))
  matchRows.value = matchHelpPack(pack, catalog.value).map(row => ({
    ...row,
    selected: row.status === 'new' && selected.has(row.key)
  }))
}

async function confirmImport() {
  if (busy.value) return
  const rows = selectedImportRows(matchRows.value)
  if (!rows.length) {
    ElMessage.warning(copy.value.importNone)
    return
  }
  try {
    await ElMessageBox.confirm(copy.value.confirmBody, copy.value.confirmTitle, {
      type: 'warning',
      confirmButtonText: copy.value.confirm,
      cancelButtonText: copy.value.cancel
    })
  } catch {
    return
  }
  await importSelected(rows)
}

async function importSelected(rows: HelpMatchRow[]) {
  importing.value = true
  importDone.value = 0
  importTotal.value = rows.length
  importLogs.value = rows.map(row => ({
    key: row.key,
    menuCode: row.menuCode,
    locale: row.locale,
    label: copy.value.pending
  }))
  try {
    const result = await runHelpImport(rows, importHelpDoc, (done, _total, row, ok, reason) => {
      importDone.value = done
      const log = importLogs.value.find(item => item.key === row.key)
      if (!log) return
      log.label = ok ? copy.value.success : copy.value.failed
      log.reason = reason
    })
    if (shouldEmitHelpChanged(result.succeeded)) emit('changed')
    if (!result.failed.length) ElMessage.success(copy.value.allOk)
    else if (result.succeeded) ElMessage.warning(copy.value.partial)
    else ElMessage.error(copy.value.allFailed)
    const failedKeys = new Set(result.failed.map(item => item.menuCode + '\0' + item.locale))
    matchRows.value = matchRows.value.map(row => ({
      ...row,
      selected: row.selected && failedKeys.has(row.key)
    }))
    if (result.succeeded) await loadCatalog()
  } finally {
    importing.value = false
  }
}

function resetImport() {
  fileName.value = ''
  importIssues.value = []
  matchRows.value = []
  previewRow.value = undefined
  importLogs.value = []
  importDone.value = 0
  importTotal.value = 0
}

function downloadJson(text: string, name: string) {
  const blob = new Blob([text], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = name
  link.click()
  URL.revokeObjectURL(url)
}

function helpPackFileName() {
  const stamp = new Date().toISOString().replace(/[:.]/g, '').slice(0, -5)
  return `help-guides-${stamp}.json`
}
</script>

<style scoped>
.help-hint,
.muted,
.warn {
  margin: 0 0 10px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.warn { color: var(--el-color-warning); }

.panel { min-height: 180px; }

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.filter { width: min(240px, 100%); }

.file { display: none; }

.fail-list {
  margin: 8px 0 0;
  padding-left: 1.2em;
}

.preview {
  margin-top: 12px;
  padding: 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  max-height: 280px;
  overflow: auto;
}

.preview-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.progress { margin-top: 12px; }
</style>
