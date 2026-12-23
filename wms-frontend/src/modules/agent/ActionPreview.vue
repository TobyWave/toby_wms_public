<template>
  <div class="action-preview">
    <p v-if="!actions.selection">请先勾选一条记录后再预览操作。</p>
    <p v-else>已选主键：{{ actions.selection }}</p>
    <el-select v-model="code" placeholder="选择授权动作" :disabled="busy" style="width: 100%">
      <el-option v-for="item in actions.options" :key="item.code" :label="item.name" :value="item.code" />
    </el-select>
    <p v-if="!actions.options.length">当前没有可执行的授权动作。</p>
    <div class="reply" aria-live="polite">
      <template v-if="preview">
        <b>操作预览</b>
        <ul>
          <li v-for="(line, index) in preview.lines" :key="index">{{ line }}</li>
        </ul>
        <p v-if="!preview.lines.length">当前预览没有说明行。</p>
        <p>预览 2 分钟内有效，剩余 {{ remain }} 秒。过期后需重新预览。</p>
        <el-checkbox v-model="checked" :disabled="confirming">已核对</el-checkbox>
      </template>
      <template v-else-if="error">{{ error }}</template>
      <template v-else>选择动作后点击预览。确认前不会执行。</template>
      <p v-if="preview && error">{{ error }}</p>
    </div>
    <el-button :disabled="!canPreview" :loading="previewing" @click="loadPreview">预览</el-button>
    <el-button type="primary" :disabled="!canConfirm" :loading="confirming" @click="confirm">确认执行</el-button>
    <el-button :disabled="(!preview && !previewing && !error) || confirming" @click="cancel">取消</el-button>
  </div>
</template>
<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { ActionTarget } from './actionTarget'

const props = defineProps<{ actions: ActionTarget }>()
const code = ref('')
const previewing = ref(false)
const confirming = ref(false)
const checked = ref(false)
const preview = ref<{ lines: string[]; expiresAt: number; confirm: () => Promise<void> } | null>(null)
const error = ref('')
const remain = ref(0)
const busy = computed(() => previewing.value || confirming.value)
const canPreview = computed(() => !!props.actions.selection && !!code.value && props.actions.options.some(item => item.code === code.value) && !busy.value)
const canConfirm = computed(() => !!preview.value && checked.value && remain.value > 0 && !busy.value)
let seq = 0
let tick: ReturnType<typeof setInterval> | undefined

function stopTick() {
  if (tick) clearInterval(tick)
  tick = undefined
  remain.value = 0
}

function invalidate(message = '') {
  seq += 1
  preview.value = null
  checked.value = false
  previewing.value = false
  error.value = message
  stopTick()
}

function startTick(expiresAt: number) {
  stopTick()
  const update = () => {
    remain.value = Math.max(0, Math.ceil((expiresAt - Date.now()) / 1000))
    if (remain.value > 0) return
    invalidate('预览已过期，请重新预览')
  }
  update()
  if (remain.value > 0) tick = setInterval(update, 250)
}

watch(() => [props.actions, props.actions.selection, props.actions.options.map(item => item.code + '\0' + item.name).join('\n'), code.value], () => {
  invalidate()
})

onUnmounted(() => invalidate())

async function loadPreview() {
  const actions = props.actions
  const selection = actions.selection
  const action = code.value
  if (!selection || !action || busy.value || !actions.options.some(item => item.code === action)) return
  const token = ++seq
  previewing.value = true
  preview.value = null
  checked.value = false
  error.value = ''
  stopTick()
  try {
    const result = await actions.preview(action)
    if (token !== seq || props.actions !== actions || props.actions.selection !== selection || code.value !== action) return
    preview.value = result
    startTick(result.expiresAt)
    if (!preview.value) return
  } catch (e) {
    if (token !== seq || props.actions !== actions || props.actions.selection !== selection || code.value !== action) return
    error.value = e instanceof Error ? e.message : '暂时无法生成操作预览'
  } finally {
    if (token === seq) previewing.value = false
  }
}

async function confirm() {
  const current = preview.value
  const actions = props.actions
  const selection = actions.selection
  const action = code.value
  if (!current || !checked.value || confirming.value || previewing.value) return
  if (Date.now() >= current.expiresAt) {
    invalidate('预览已过期，请重新预览')
    return
  }
  const token = seq
  confirming.value = true
  error.value = ''
  try {
    await current.confirm()
    ElMessage.success('操作已执行')
    if (token !== seq || props.actions !== actions || props.actions.selection !== selection || code.value !== action) return
    invalidate()
  } catch (e) {
    if (token !== seq || props.actions !== actions || props.actions.selection !== selection || code.value !== action) return
    invalidate(e instanceof Error ? e.message : '执行结果未确认，请刷新列表核实')
  } finally {
    confirming.value = false
  }
}

function cancel() {
  if (confirming.value) return
  invalidate()
}
</script>
<style scoped>
.action-preview { display: flex; flex-direction: column; gap: 14px; }
.reply { flex: 1; min-height: 120px; overflow: auto; white-space: pre-wrap; line-height: 1.7; }
ul { margin: 8px 0 0; padding-left: 18px; }
p { background: var(--el-fill-color-light); padding: 12px; border-radius: 8px; white-space: pre-wrap; }
</style>
