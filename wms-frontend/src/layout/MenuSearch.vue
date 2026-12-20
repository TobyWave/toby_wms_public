<template>
  <teleport to="body">
    <div v-if="open" class="search-layer" @click.self="close">
      <div class="dialog" role="dialog" aria-modal="true" :aria-label="t('workbench.searchMenu')">
        <div class="sbox">
          <el-icon><Search /></el-icon>
          <input
            ref="input"
            v-model="query"
            :placeholder="t('workbench.searchHint')"
            :aria-label="t('workbench.searchMenu')"
            autocomplete="off"
            @keydown="onKey"
          >
          <button type="button" @click="close"><kbd>Esc</kbd></button>
        </div>
        <div ref="results" class="results">
          <button
            v-for="(item, index) in matches"
            :key="item.id"
            type="button"
            class="hit"
            :class="{ picked: index === active }"
            @click="choose(item)"
            @mouseenter="active = index"
          >
            <el-icon><component :is="iconOf(item.icon)" /></el-icon>
            <span>
              <b>{{ item.name }}</b>
              <small>{{ item.moduleName }} / {{ item.groupName }}</small>
            </span>
            <em>{{ t('workbench.open') }}</em>
          </button>
          <p v-if="!matches.length" class="empty">{{ t('workbench.searchEmpty') }}</p>
        </div>
        <div class="foot">
          <span>{{ t('workbench.searchCount', { n: matches.length }) }}</span>
          <span>{{ t('workbench.searchKeys') }}</span>
        </div>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Search } from '@element-plus/icons-vue'
import * as icons from '@element-plus/icons-vue'
import { searchMenus, type SearchMenu } from './navTree'

const props = defineProps<{ items: SearchMenu[]; moduleId?: string }>()
const emit = defineEmits<{ open: [item: SearchMenu] }>()
const { t } = useI18n()
const open = ref(false)
const query = ref('')
const active = ref(0)
const input = ref<HTMLInputElement>()
const results = ref<HTMLElement>()
const matches = computed(() => searchMenus(props.items, query.value, props.moduleId))

function iconOf(name: string) {
  return Object.prototype.hasOwnProperty.call(icons, name) ? icons[name as keyof typeof icons] : icons.Document
}

async function show() {
  open.value = true
  query.value = ''
  active.value = 0
  await nextTick()
  input.value?.focus()
}

function close() {
  open.value = false
}

function choose(item: SearchMenu) {
  close()
  emit('open', item)
}

function onKey(event: KeyboardEvent) {
  if (event.isComposing) return
  if (event.key === 'Escape') {
    event.preventDefault()
    close()
    return
  }
  if (!matches.value.length) return
  if (event.key === 'Enter') {
    event.preventDefault()
    choose(matches.value[active.value])
  }
  if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    const delta = event.key === 'ArrowUp' ? -1 : 1
    active.value = (active.value + delta + matches.value.length) % matches.value.length
    const el = results.value?.children[active.value] as HTMLElement | undefined
    el?.scrollIntoView({ block: 'nearest' })
  }
}

watch(query, () => { active.value = 0 })
defineExpose({ show, close, open })
</script>

<style scoped lang="scss">
.search-layer {
  position: fixed;
  inset: 0;
  background: #0a263e66;
  z-index: 4000;
  padding: 12vh 12px 30px;
}
.dialog {
  background: var(--card, #fff);
  color: var(--ink, #19354b);
  max-width: 525px;
  margin: auto;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 12px 34px #10283733;
}
.sbox {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--line, #dfe7ee);
  color: var(--sea, #007d76);
  input {
    flex: 1;
    min-width: 0;
    border: none;
    font-size: 15px;
    outline: none;
    color: inherit;
    background: transparent;
  }
  button { border: 0; background: none; cursor: pointer; }
}
.results { max-height: 316px; overflow: auto; padding: 6px 9px; }
.hit {
  display: flex;
  align-items: center;
  gap: 10px;
  text-align: left;
  width: 100%;
  padding: 9px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  cursor: pointer;
  color: inherit;
  small { color: var(--soft, #587084); display: block; margin-top: 3px; font-size: 12px; }
  em { margin-left: auto; font-style: normal; color: var(--sea, #007d76); font-size: 12px; }
  &.picked, &:hover { background: var(--wash, #e9f8f5); }
}
.empty { color: var(--soft, #587084); padding: 18px 8px; }
.foot {
  display: flex;
  justify-content: space-between;
  padding: 10px 12px;
  font-size: 11px;
  color: var(--soft, #687f91);
}
kbd {
  font: 10px 'Segoe UI', sans-serif;
  border-radius: 4px;
  border: 1px solid #8fa5b55e;
  padding: 2px 4px;
}
</style>
