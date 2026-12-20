<template>
  <div ref="host" class="sql-editor" />
</template>

<script lang="ts">
import { MySQL, SQLDialect, sql } from '@codemirror/lang-sql'
import { bracketMatching, HighlightStyle, syntaxHighlighting } from '@codemirror/language'
import { tags } from '@lezer/highlight'

// 菜单 SQL 使用 #{name} 参数，不能把 # 后的内容当成行注释。
const dialect = SQLDialect.define({
  ...MySQL.spec,
  hashComments: false,
  specialVar: MySQL.spec.specialVar + '#'
})
const highlighting = syntaxHighlighting(HighlightStyle.define([
  { tag: tags.keyword, color: 'var(--sql-keyword)', fontWeight: '600' },
  { tag: [tags.string, tags.special(tags.string)], color: 'var(--sql-string)' },
  { tag: [tags.number, tags.bool, tags.null], color: 'var(--sql-number)' },
  { tag: [tags.typeName, tags.standard(tags.name), tags.operator, tags.special(tags.name), tags.brace], color: 'var(--sql-type)' },
  { tag: tags.comment, color: 'var(--el-text-color-secondary)', fontStyle: 'italic' }
]))
</script>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { defaultKeymap, history, historyKeymap } from '@codemirror/commands'
import { Compartment, EditorState } from '@codemirror/state'
import { EditorView, keymap, placeholder } from '@codemirror/view'

const props = defineProps<{ modelValue?: string; placeholder: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const host = ref<HTMLElement>()
const hint = new Compartment()
let view: EditorView | undefined

function editorHint() {
  return [placeholder(props.placeholder), EditorView.contentAttributes.of({ 'aria-label': props.placeholder })]
}

function createState() {
  return EditorState.create({
    doc: props.modelValue ?? '',
    extensions: [
      sql({ dialect }), highlighting, bracketMatching(), history(),
      keymap.of([...defaultKeymap, ...historyKeymap]),
      EditorView.lineWrapping,
      hint.of(editorHint()),
      EditorView.updateListener.of(update => {
        if (update.docChanged) emit('update:modelValue', update.state.doc.toString())
      })
    ]
  })
}

onMounted(() => {
  view = new EditorView({ parent: host.value, state: createState() })
})
onBeforeUnmount(() => view?.destroy())

watch(() => props.modelValue, value => {
  // 切换菜单或导入配置时重置撤销记录，避免撤销到上一份 SQL。
  if (view && view.state.doc.toString() !== (value ?? '')) view.setState(createState())
})
watch(() => props.placeholder, () => {
  view?.dispatch({ effects: hint.reconfigure(editorHint()) })
})
</script>

<style scoped>
.sql-editor {
  --sql-keyword: #2459bc;
  --sql-string: #147044;
  --sql-number: #a4480a;
  --sql-type: #8345a5;
  width: 100%;
  min-width: 0;
  height: 222px;
  min-height: 76px;
  overflow: hidden;
  resize: vertical;
  box-sizing: border-box;
  border: 1px solid var(--el-border-color);
  border-radius: var(--el-border-radius-base);
  background: var(--el-fill-color-blank);
  color: var(--el-text-color-primary);
}

:global(html.dark .sql-editor) {
  --sql-keyword: #8ebaff;
  --sql-string: #89dba5;
  --sql-number: #ffb47d;
  --sql-type: #d6abff;
}

.sql-editor:focus-within {
  border-color: var(--el-color-primary);
}

.sql-editor :deep(.cm-editor) {
  height: 100%;
  outline: none;
}

.sql-editor :deep(.cm-scroller) {
  font: 13px/21px Consolas, Menlo, monospace;
}

.sql-editor :deep(.cm-content) {
  padding: 5px 7px;
  caret-color: currentColor;
}

.sql-editor :deep(.cm-placeholder) {
  color: var(--el-text-color-placeholder);
}
</style>
