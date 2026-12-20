<template>
  <el-dialog :model-value="modelValue" :title="t('workbench.configure')" width="640px" destroy-on-close
    @close="emit('update:modelValue', false)">
    <p class="hint">{{ t('workbench.configureHint', { n: shortcutLimit }) }}</p>
    <div class="picked">
      <strong>{{ t('workbench.selected') }}</strong>
      <p v-if="!draft.length" class="empty">{{ t('workbench.frequentEmpty') }}</p>
      <div v-for="(item, index) in draftItems" :key="item.id" class="row">
        <el-icon><component :is="icon(item.icon)" /></el-icon>
        <span>{{ item.pageName }}</span>
        <button type="button" :disabled="index === 0" @click="move(index, -1)">{{ t('workbench.moveUp') }}</button>
        <button type="button" :disabled="index === draftItems.length - 1" @click="move(index, 1)">{{ t('workbench.moveDown') }}</button>
        <button type="button" @click="remove(index)">{{ t('common.delete') }}</button>
      </div>
    </div>
    <div class="available">
      <strong>{{ t('workbench.available') }}</strong>
      <el-input v-model.trim="keyword" clearable :placeholder="t('workbench.searchMenu')" />
      <p v-if="!candidates.length" class="empty">{{ t('workbench.searchEmpty') }}</p>
      <button v-for="item in candidates" :key="item.id" type="button" class="add" :disabled="draft.length >= shortcutLimit"
        @click="add(item)">
        <el-icon><component :is="icon(item.icon)" /></el-icon>
        <span>{{ item.pageName }}</span>
        <small>{{ t('common.add') }}</small>
      </button>
    </div>
    <template #footer>
      <el-button @click="restore">{{ t('workbench.restoreDefault') }}</el-button>
      <el-button @click="emit('update:modelValue', false)">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" @click="save">{{ t('common.save') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import * as icons from '@element-plus/icons-vue'
import { shortcutKey, shortcutLimit, type Entry } from '../workspace'

const props = defineProps<{ modelValue: boolean; menus: Entry[]; selected: Entry[] }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; save: [codes: string[]]; reset: [] }>()
const { t } = useI18n()
const keyword = ref('')
const draft = ref<string[]>([])
const icon = (name: string) => Object.prototype.hasOwnProperty.call(icons, name) ? icons[name as keyof typeof icons] : icons.Document
const byKey = computed(() => {
  const map = new Map<string, Entry>()
  for (const item of props.menus) {
    map.set(item.id, item)
    if (item.menuCode) map.set(item.menuCode, item)
  }
  return map
})
const draftItems = computed(() => draft.value.flatMap(code => byKey.value.get(code) || []))
const candidates = computed(() => {
  const used = new Set(draftItems.value.map(item => item.id))
  const text = keyword.value.toLowerCase()
  return props.menus.filter(item => !used.has(item.id) && (!text || item.pageName.toLowerCase().includes(text) || (item.menuCode || '').toLowerCase().includes(text)))
})

watch(() => props.modelValue, open => {
  if (!open) return
  keyword.value = ''
  draft.value = props.selected.map(shortcutKey)
})

function add(item: Entry) {
  if (draft.value.length >= shortcutLimit) return
  const key = shortcutKey(item)
  if (!draft.value.includes(key) && !draftItems.value.some(entry => entry.id === item.id)) draft.value = [...draft.value, key]
}
function remove(index: number) {
  draft.value = draft.value.filter((_, current) => current !== index)
}
function move(index: number, offset: number) {
  const next = index + offset
  if (next < 0 || next >= draft.value.length) return
  const codes = [...draft.value]
  ;[codes[index], codes[next]] = [codes[next], codes[index]]
  draft.value = codes
}
function restore() {
  emit('reset')
  emit('update:modelValue', false)
}
function save() {
  emit('save', draft.value)
  emit('update:modelValue', false)
}
</script>

<style scoped lang="scss">
.hint { margin: 0 0 12px; color: var(--soft, #5d7388); }
.picked, .available { display: flex; flex-direction: column; gap: 8px; }
.available { margin-top: 16px; max-height: 280px; overflow: auto; }
.row, .add {
  display: flex; align-items: center; gap: 8px; padding: 8px 10px;
  border: 1px solid var(--line, #d4dfe9); border-radius: 8px; background: var(--wash, #f4f8fb);
}
.row span, .add span { flex: 1; min-width: 0; overflow-wrap: anywhere; }
.row button, .add { color: inherit; background: transparent; border: 0; cursor: pointer; font: inherit; }
.row button { color: var(--sea, #007c91); }
.row button:disabled { color: var(--soft, #8aa0b3); cursor: default; }
.add { width: 100%; text-align: left; }
.add small { color: var(--sea, #007c91); }
.add:disabled { opacity: .55; cursor: default; }
.empty { margin: 0; color: var(--soft, #5d7388); }
</style>
