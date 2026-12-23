<template>
  <el-button class="wms-btn wms-btn--outline" :disabled="disabled" @click="open">{{ copy.open }}</el-button>
  <el-dialog
    :model-value="visible"
    :title="copy.title"
    width="min(920px, 96vw)"
    append-to-body
    destroy-on-close
    @close="close"
  >
    <div class="history">
      <aside v-loading="loading" class="history-list">
        <el-button v-if="failed" @click="open">{{ copy.retry }}</el-button>
        <el-empty v-else-if="!loading && !entries.length" :description="copy.empty" />
        <button
          v-for="item in entries"
          :key="item.version"
          type="button"
          class="history-item"
          :class="{ active: selected?.version === item.version }"
          :disabled="disabled"
          @click="select(item.version)"
        >
          <strong>{{ copy.version }} {{ item.version }}</strong>
          <span>{{ actionLabel(item.action) }}</span>
          <small>{{ copy.author }} {{ item.author || '—' }}</small>
          <small>{{ item.createdAt }}</small>
          <em v-if="item.version === version">{{ copy.currentVersion }}</em>
        </button>
      </aside>
      <section v-loading="snapLoading" class="history-detail">
        <p v-if="!selected" class="history-muted">{{ copy.pick }}</p>
        <el-button v-else-if="snapFailed" @click="select(selected.version)">{{ copy.retry }}</el-button>
        <template v-else-if="snapshot && diff">
          <header class="history-meta">
            <span>{{ copy.version }} {{ selected.version }}</span>
            <span>{{ copy.author }} {{ selected.author || '—' }}</span>
            <span>{{ actionLabel(selected.action) }}</span>
            <span>{{ selected.createdAt }}</span>
          </header>
          <article class="history-article">
            <section v-if="snapshot.intro.trim()">
              <h3>{{ copy.intro }}</h3>
              <p>{{ snapshot.intro }}</p>
            </section>
            <section v-if="snapshot.steps.trim()">
              <h3>{{ copy.steps }}</h3>
              <p>{{ snapshot.steps }}</p>
            </section>
            <section v-if="snapshot.cautions.trim()">
              <h3>{{ copy.cautions }}</h3>
              <p>{{ snapshot.cautions }}</p>
            </section>
            <section>
              <h3>{{ copy.auto }}</h3>
              <p>{{ snapshot.auto ? copy.autoOn : copy.autoOff }}</p>
            </section>
            <section v-if="images.length">
              <h3>{{ copy.images }}</h3>
              <figure v-for="(image, index) in images" :key="index">
                <el-image :src="image.dataUrl" :preview-src-list="previewList" :initial-index="index" fit="contain" preview-teleported />
                <figcaption v-if="image.caption">{{ image.caption }}</figcaption>
              </figure>
            </section>
            <section v-if="faq.faq.length">
              <h3>{{ copy.faq }}</h3>
              <el-collapse>
                <el-collapse-item v-for="(item, index) in faq.faq" :key="'faq-' + index" :title="item.question">
                  <p>{{ item.answer }}</p>
                </el-collapse-item>
              </el-collapse>
            </section>
            <section v-if="faq.exceptions.length">
              <h3>{{ copy.exception }}</h3>
              <el-collapse>
                <el-collapse-item v-for="(item, index) in faq.exceptions" :key="'ex-' + index" :title="item.question">
                  <p>{{ item.answer }}</p>
                </el-collapse-item>
              </el-collapse>
            </section>
          </article>
          <section class="history-diff">
            <h3>{{ copy.compare }}</h3>
            <p v-if="!diff.changed" class="history-muted">{{ copy.same }}</p>
            <ul v-else>
              <li v-if="diff.intro.changed">
                <strong>{{ copy.intro }} · {{ copy.changed }}</strong>
                <p>{{ copy.current }}：{{ diff.intro.current || '—' }}</p>
                <p>{{ copy.history }}：{{ diff.intro.history || '—' }}</p>
              </li>
              <li v-if="diff.steps.changed">
                <strong>{{ copy.steps }} · {{ copy.changed }}</strong>
                <p>{{ copy.current }}：{{ diff.steps.current || '—' }}</p>
                <p>{{ copy.history }}：{{ diff.steps.history || '—' }}</p>
              </li>
              <li v-if="diff.cautions.changed">
                <strong>{{ copy.cautions }} · {{ copy.changed }}</strong>
                <p>{{ copy.current }}：{{ diff.cautions.current || '—' }}</p>
                <p>{{ copy.history }}：{{ diff.cautions.history || '—' }}</p>
              </li>
              <li v-if="diff.auto.changed">
                <strong>{{ copy.auto }} · {{ copy.changed }}</strong>
                <p>{{ copy.current }}：{{ diff.auto.current ? copy.autoOn : copy.autoOff }}</p>
                <p>{{ copy.history }}：{{ diff.auto.history ? copy.autoOn : copy.autoOff }}</p>
              </li>
              <li v-for="item in changedImages" :key="'img-' + item.index">
                <strong>{{ copy.images }} {{ item.index + 1 }} · {{ statusLabel(item.status) }}</strong>
                <p v-if="item.captionChanged">{{ copy.captionChanged }}：{{ item.currentCaption || '—' }} → {{ item.historyCaption || '—' }}</p>
                <p v-if="item.imageChanged">{{ copy.imageChanged }}</p>
              </li>
              <li v-for="item in changedFaq" :key="'faq-diff-' + item.index">
                <strong>{{ copy.faq }} {{ item.index + 1 }} · {{ statusLabel(item.status) }}</strong>
                <p v-if="item.current">{{ copy.current }}：{{ item.current.question }} / {{ item.current.answer }}</p>
                <p v-if="item.history">{{ copy.history }}：{{ item.history.question }} / {{ item.history.answer }}</p>
              </li>
            </ul>
          </section>
        </template>
      </section>
    </div>
    <template #footer>
      <el-button @click="close">{{ copy.cancel }}</el-button>
      <el-button type="primary" :disabled="disabled || !canRestore" :loading="restoring" @click="restore">
        {{ copy.restore }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import type { HelpDoc } from './helpTypes'
import { readableHelpFaq, helpFaqList } from './articleFaq'
import { helpImageList, readableHelpImages } from './articleImages'
import { createHelpHistory } from './history'
import { diffHelpDoc, type HelpDiffStatus } from './historyDiff'
import { historyActionLabel, historyText } from './historyText'

const props = defineProps<{
  menuId: string
  locale: string
  version: number
  current: HelpDoc
  disabled: boolean
}>()

const emit = defineEmits<{
  restored: []
}>()

const history = createHelpHistory({
  menuId: props.menuId,
  locale: props.locale,
  version: props.version,
  current: props.current,
  disabled: props.disabled,
  onRestored: () => emit('restored')
})

const {
  visible, entries, selected, snapshot, loading, snapLoading, restoring,
  failed, snapFailed, canRestore, open, close, select, restore, bind
} = history

const copy = computed(() => historyText(props.locale))
const diff = computed(() => snapshot.value ? diffHelpDoc(props.current, snapshot.value) : undefined)
const images = computed(() => snapshot.value ? readableHelpImages(helpImageList(snapshot.value)) : [])
const previewList = computed(() => images.value.map(item => item.dataUrl))
const faq = computed(() => snapshot.value ? readableHelpFaq(helpFaqList(snapshot.value)) : { faq: [], exceptions: [] })
const changedImages = computed(() =>
  (diff.value?.images ?? []).flatMap((item, index) => item.status === 'same' ? [] : [{ ...item, index }])
)
const changedFaq = computed(() =>
  (diff.value?.faq ?? []).flatMap((item, index) => item.status === 'same' ? [] : [{ ...item, index }])
)

watch(
  () => [props.menuId, props.locale, props.version, props.disabled, props.current] as const,
  async ([menuId, locale], previous) => {
    bind({
      menuId: props.menuId,
      locale: props.locale,
      version: props.version,
      current: props.current,
      disabled: props.disabled,
      onRestored: () => emit('restored')
    })
    if (!previous) return
    const pageChanged = menuId !== previous[0] || locale !== previous[1]
    if (pageChanged && visible.value && !props.disabled) await open()
  }
)

function actionLabel(action: string) {
  return historyActionLabel(action, props.locale)
}

function statusLabel(status: HelpDiffStatus) {
  if (status === 'added') return copy.value.added
  if (status === 'removed') return copy.value.removed
  return copy.value.changed
}
</script>

<style scoped>
.history {
  display: grid;
  grid-template-columns: minmax(180px, 240px) 1fr;
  gap: 16px;
  min-height: 280px;
  max-height: 64vh;
}

.history-list,
.history-detail {
  overflow: auto;
}

.history-item {
  display: grid;
  gap: 2px;
  width: 100%;
  margin-bottom: 8px;
  padding: 8px 10px;
  text-align: left;
  color: var(--el-text-color-primary);
  background: var(--el-fill-color-light);
  border: 1px solid transparent;
  border-radius: var(--el-border-radius-base);
  cursor: pointer;
}

.history-item.active {
  border-color: var(--el-color-primary);
}

.history-item small,
.history-muted,
.history-meta {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.history-item em {
  color: var(--el-color-primary);
  font-style: normal;
  font-size: 12px;
}

.history-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-bottom: 12px;
}

.history-article section + section,
.history-diff {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.history-article h3,
.history-diff h3 {
  margin: 0 0 6px;
  font-size: 14px;
}

.history-article p,
.history-diff p {
  margin: 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.history-article figure {
  margin: 0 0 10px;
}

.history-article :deep(.el-image) {
  width: 100%;
  max-height: 180px;
  background: var(--el-fill-color-light);
}

.history-diff ul {
  margin: 0;
  padding-left: 1.2em;
}

.history-diff li + li {
  margin-top: 8px;
}

@media (max-width: 720px) {
  .history {
    grid-template-columns: 1fr;
    max-height: 70vh;
  }
}
</style>
