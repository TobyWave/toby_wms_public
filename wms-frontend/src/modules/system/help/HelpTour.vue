<template>
  <el-tour
    v-model="open"
    v-model:current="current"
    :gap="steps[current]?.id === 'side' ? { offset: 0, radius: 2 } : undefined"
    :target-area-clickable="false"
    :close-on-press-escape="true"
    @close="onTourClose"
    @finish="complete"
  >
    <template #indicators>
      <button type="button" class="help-tour-skip" @click="skip">{{ copy.skip }}</button>
    </template>
    <el-tour-step
      v-for="(step, index) in steps"
      :key="step.id"
      :target="() => targetOf(step.selector)"
      :scroll-into-view-options="step.id === 'side' ? { block: 'nearest', inline: 'nearest' } : undefined"
      :title="copy.steps[step.id].title"
      :description="copy.steps[step.id].description"
      :placement="step.placement"
      :prev-button-props="{ children: copy.prev }"
      :next-button-props="{ children: index === steps.length - 1 ? copy.finish : copy.next }"
    />
  </el-tour>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/store/modules/user'
import {
  HELP_TOUR_STEPS,
  findVisibleTarget,
  hasBlockingLayer,
  hasSeenTour,
  isEditableFocus,
  markTourSeen,
  resolveVisibleSteps,
  tourCopy,
  type HelpTourStep,
} from './tour'

const { locale } = useI18n()
const userStore = useUserStore()
const copy = computed(() => tourCopy(String(locale.value)))
const open = ref(false)
const current = ref(0)
const steps = ref<HelpTourStep[]>([])

let disposed = false
let manual = false
let closingQuietly = false
let active = false
let launching = false
let retryTimer = 0
let domTimer = 0
let waitStarted = 0
let previousFocus: HTMLElement | null = null
let observer: MutationObserver | null = null

function storage() {
  try {
    return window.localStorage
  } catch {
    return { getItem: () => null, setItem: () => undefined }
  }
}

function targetOf(selector: string) {
  return findVisibleTarget(selector, document) as HTMLElement | null
}

function restoreFocus() {
  const el = previousFocus
  previousFocus = null
  if (el && document.contains(el)) el.focus()
}

function rememberFocus() {
  previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
}

function clearRetry() {
  window.clearTimeout(retryTimer)
  window.clearTimeout(domTimer)
  retryTimer = 0
  domTimer = 0
}

function scheduleRetry() {
  if (disposed || retryTimer) return
  retryTimer = window.setTimeout(() => {
    retryTimer = 0
    void launch(manual)
  }, 240)
}

function complete() {
  if (closingQuietly || disposed || !active) return
  active = false
  open.value = false
  observer?.disconnect()
  markTourSeen(userStore.username, storage())
  manual = false
  waitStarted = 0
  clearRetry()
  void nextTick(restoreFocus)
}

function skip() {
  complete()
}

function onTourClose() {
  complete()
}

function closeQuietly() {
  if (!active && !open.value) return
  closingQuietly = true
  active = false
  open.value = false
  restoreFocus()
  void nextTick(() => { closingQuietly = false })
}

function blocked() {
  return hasBlockingLayer(document) || isEditableFocus(document.activeElement)
}

async function launch(force: boolean) {
  if (disposed || open.value || launching) return
  const username = userStore.username.trim()
  if (!force && (!username || hasSeenTour(username, storage()))) return
  launching = true
  try {
    await nextTick()
    if (disposed || open.value) return
    if (!document.querySelector('.layout-container')) {
      scheduleRetry()
      return
    }
    if (blocked()) {
      scheduleRetry()
      return
    }
    const visible = resolveVisibleSteps(HELP_TOUR_STEPS, document)
    if (!visible.length) {
      if (!waitStarted) waitStarted = Date.now()
      if (force || Date.now() - waitStarted < 6000) scheduleRetry()
      return
    }
    waitStarted = 0
    observer?.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['style', 'class', 'hidden', 'aria-hidden'] })
    steps.value = visible
    current.value = 0
    rememberFocus()
    active = true
    open.value = true
  } finally {
    launching = false
  }
}

function start() {
  if (disposed) return
  manual = true
  waitStarted = 0
  clearRetry()
  if (open.value) {
    closeQuietly()
    void nextTick(() => { void launch(true) })
    return
  }
  void launch(true)
}

function syncCurrentTarget() {
  if (!open.value) return
  const step = steps.value[current.value]
  if (step && targetOf(step.selector)) return
  const next = steps.value.findIndex((item, index) => index > current.value && !!targetOf(item.selector))
  if (next >= 0) {
    current.value = next
    return
  }
  complete()
}

function onDomChange() {
  if (disposed) return
  window.clearTimeout(domTimer)
  domTimer = window.setTimeout(() => {
    domTimer = 0
    if (disposed) return
    if (open.value && blocked()) {
      closeQuietly()
      scheduleRetry()
      return
    }
    if (open.value) {
      syncCurrentTarget()
      return
    }
    if (manual || (userStore.username && !hasSeenTour(userStore.username, storage()))) {
      void launch(manual)
    }
  }, 80)
}

watch(() => userStore.username, () => {
  observer?.disconnect()
  closeQuietly()
  manual = false
  waitStarted = 0
  clearRetry()
  void launch(false)
})

watch(current, () => { syncCurrentTarget() })

onMounted(() => {
  disposed = false
  observer = new MutationObserver(onDomChange)
  void launch(false)
})

onUnmounted(() => {
  disposed = true
  clearRetry()
  observer?.disconnect()
  observer = null
  closeQuietly()
})

defineExpose({ start })
</script>

<style scoped>
.help-tour-skip {
  border: 0;
  background: transparent;
  color: var(--el-text-color-secondary);
  cursor: pointer;
  padding: 0 4px;
  font-size: 13px;
}
.help-tour-skip:hover { color: var(--el-color-primary); }
</style>
