<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="480px"
    append-to-body
    @update:model-value="emit('update:modelValue', $event)"
  >
    <ul class="shortcut-list">
      <li v-for="item in GLOBAL_SHORTCUTS" :key="item.id" class="shortcut-row">
        <span class="shortcut-desc">{{ describe(item) }}</span>
        <span class="shortcut-keys">
          <kbd v-for="key in item.keys" :key="key">{{ key }}</kbd>
        </span>
      </li>
      <li class="shortcut-row">
        <span class="shortcut-desc">{{ escLabel }}</span>
        <span class="shortcut-keys"><kbd>Esc</kbd></span>
      </li>
    </ul>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { GLOBAL_SHORTCUTS, type ShortcutHelpItem } from './shortcuts'

defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const { locale } = useI18n()

const title = computed(() =>
  locale.value === 'en-US' ? 'Keyboard Shortcuts' : locale.value === 'th-TH' ? 'ทางลัดแป้นพิมพ์' : '快捷键速查'
)
const escLabel = computed(() =>
  locale.value === 'en-US' ? 'Exit workspace focus mode / close dialog'
    : locale.value === 'th-TH' ? 'ออกจากโหมดโฟกัส / ปิดหน้าต่าง'
      : '退出专注模式 / 关闭浮层'
)

function describe(item: ShortcutHelpItem) {
  if (locale.value === 'en-US') return item.en
  if (locale.value === 'th-TH') return item.th
  return item.zh
}
</script>

<style scoped lang="scss">
.shortcut-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.shortcut-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 10px;
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
}

.shortcut-desc {
  font-size: 13px;
  color: var(--el-text-color-primary);
}

.shortcut-keys {
  display: inline-flex;
  align-items: center;
  gap: 4px;

  kbd {
    min-width: 24px;
    padding: 2px 7px;
    border-radius: 5px;
    border: 1px solid var(--el-border-color);
    background: var(--el-bg-color);
    font-size: 12px;
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    text-align: center;
    box-shadow: 0 1px 0 var(--el-border-color);
  }
}
</style>
