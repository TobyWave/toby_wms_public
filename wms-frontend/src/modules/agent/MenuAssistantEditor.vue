<template>
  <el-button link type="primary" @click="open">自然语言筛选</el-button>
  <el-dialog
    v-model="visible"
    append-to-body
    title="自然语言筛选"
    width="min(640px, 94vw)"
    @closed="reset"
  >
    <el-form label-width="132px" @submit.prevent>
      <el-form-item label="启用自然语言筛选">
        <el-switch v-model="draft.enabled" />
      </el-form-item>
      <el-form-item label="业务描述和术语">
        <el-input
          v-model="draft.description"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="填写业务口径、字段含义和常用术语，最长 500 字"
        />
      </el-form-item>
      <el-form-item label="授权字段">
        <el-select
          v-model="draft.fields"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          :multiple-limit="30"
          placeholder="仅可选择当前可授权列，最多 30 个"
          style="width: 100%"
        >
          <el-option
            v-for="col in eligible"
            :key="col.field"
            :label="fieldLabel(col)"
            :value="col.field"
          />
        </el-select>
        <p v-if="!eligible.length" class="hint">请先配置可见、可查询的文本、数字或日期列。</p>
        <p v-else class="hint">已选 {{ draft.fields.length }} / 30。启用时至少选择 1 个字段。</p>
      </el-form-item>
      <el-form-item label="推荐问题">
        <div class="examples">
          <div v-for="(_, index) in draft.examples" :key="index" class="example-row">
            <el-input
              v-model="draft.examples[index]"
              maxlength="100"
              show-word-limit
              :placeholder="'推荐问题 ' + (index + 1) + '，最长 100 字'"
            />
            <el-button link type="danger" @click="removeExample(index)">删除</el-button>
          </div>
          <el-button
            v-if="draft.examples.length < 5"
            link
            type="primary"
            @click="addExample"
          >添加推荐问题</el-button>
          <p class="hint">最多 5 个，每个不超过 100 字。空项保存时会去掉。</p>
        </div>
      </el-form-item>
    </el-form>
    <el-alert type="info" :closable="false" show-icon>
      <p class="scope">将发给模型的范围：{{ sendScope }}。</p>
      <p class="scope">确认后写入当前菜单编辑器。保存后需发布，业务页才会使用该配置。</p>
    </el-alert>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :disabled="!canConfirm" @click="confirm">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { ColumnConfig } from '../system/types/menuConfig'
import { eligibleColumns, type MenuAssistantConfig } from './queryAssistant'

const props = defineProps<{
  modelValue?: MenuAssistantConfig
  columns: ColumnConfig[]
}>()
const emit = defineEmits<{
  'update:modelValue': [value: MenuAssistantConfig]
}>()

const visible = ref(false)
const openedFrom = ref('')
const draft = reactive<MenuAssistantConfig>(emptyConfig())

const eligible = computed(() => eligibleColumns(props.columns).filter(col => !!col.field))
const eligibleFields = computed(() => new Set(eligible.value.map(col => col.field)))
const selectedLabels = computed(() => draft.fields
  .map(field => eligible.value.find(col => col.field === field))
  .filter((col): col is ColumnConfig => !!col)
  .map(fieldLabel))
const sendScope = computed(() => {
  const items = [
    '用户问题、当天日期、业务描述和术语、已授权静态下拉框的可选值和标签',
    selectedLabels.value.length ? '授权字段（' + selectedLabels.value.join('、') + '）' : '授权字段（未选择）'
  ]
  return items.join('、') + '。不附带查询结果行、SQL 或未选择的推荐问题'
})
const canConfirm = computed(() => {
  if (draft.description.length > 500) return false
  if (draft.fields.length > 30) return false
  if (draft.examples.length > 5 || draft.examples.some(item => item.length > 100)) return false
  if (draft.enabled && !normalizedFields().length) return false
  return true
})

watch(eligibleFields, fields => {
  if (!visible.value) return
  draft.fields = draft.fields.filter(field => fields.has(field))
})

function emptyConfig(): MenuAssistantConfig {
  return { enabled: false, description: '', fields: [], examples: [] }
}

function cloneConfig(value?: MenuAssistantConfig): MenuAssistantConfig {
  return {
    enabled: !!value?.enabled,
    description: value?.description ?? '',
    fields: Array.isArray(value?.fields) ? [...value.fields] : [],
    examples: Array.isArray(value?.examples) ? [...value.examples] : []
  }
}

function fieldLabel(col: ColumnConfig) {
  return col.columnName ? col.columnName + '（' + col.field + '）' : col.field
}

function fingerprint() {
  return JSON.stringify(cloneConfig(props.modelValue))
}

function assignDraft(value: MenuAssistantConfig) {
  draft.enabled = value.enabled
  draft.description = value.description
  draft.fields = value.fields.filter(field => eligibleFields.value.has(field)).slice(0, 30)
  draft.examples = value.examples.slice(0, 5).map(item => item.slice(0, 100))
}

function loadDraft() {
  assignDraft(cloneConfig(props.modelValue))
  openedFrom.value = fingerprint()
}

function reset() {
  assignDraft(emptyConfig())
  openedFrom.value = ''
}

function open() {
  loadDraft()
  visible.value = true
}

function addExample() {
  if (draft.examples.length >= 5) return
  draft.examples.push('')
}

function removeExample(index: number) {
  draft.examples.splice(index, 1)
}

function filledExamples() {
  return draft.examples.map(item => item.trim()).filter(Boolean).slice(0, 5)
}

function normalizedFields() {
  const seen = new Set<string>()
  const fields: string[] = []
  for (const field of draft.fields) {
    if (!eligibleFields.value.has(field) || seen.has(field)) continue
    seen.add(field)
    fields.push(field)
    if (fields.length >= 30) break
  }
  return fields
}

function confirm() {
  if (fingerprint() !== openedFrom.value) {
    loadDraft()
    ElMessage.warning('配置已变化，请重新确认后再保存')
    return
  }
  const next: MenuAssistantConfig = {
    enabled: !!draft.enabled,
    description: draft.description.trim().slice(0, 500),
    fields: normalizedFields(),
    examples: filledExamples().map(item => item.slice(0, 100))
  }
  if (next.enabled && !next.fields.length) {
    ElMessage.warning('启用自然语言筛选前请选择授权字段')
    return
  }
  emit('update:modelValue', next)
  visible.value = false
}
</script>

<style scoped>
.hint, .scope { margin: 6px 0 0; color: var(--el-text-color-secondary); line-height: 1.6; }
.scope { margin: 0; color: inherit; }
.scope + .scope { margin-top: 4px; }
.examples { display: flex; flex-direction: column; gap: 8px; width: 100%; }
.example-row { display: flex; align-items: center; gap: 8px; }
.example-row .el-input { flex: 1; }
.el-alert { margin-top: 4px; }
.el-alert p { margin: 0; }
</style>
