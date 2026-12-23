<template>
  <el-drawer v-model="visible" append-to-body destroy-on-close size="min(480px, 96vw)"
    :modal="false" modal-penetrable :lock-scroll="false"
    :title="labels.center" @close="close" @closed="afterClose">
    <template v-if="selected">
      <div class="actions">
        <el-button link type="primary" @click="reset">{{ labels.back }}</el-button>
        <el-button v-if="doc && !failed" size="small" :disabled="loading || printing" @click="printPage">{{ labels.print }}</el-button>
      </div>
      <small v-if="doc?.locale !== lang && doc?.locale && (doc.intro || doc.steps || doc.cautions || doc.images?.length || doc.faq?.length)">{{ labels.fallback }}</small>
      <h2>{{ selected.name }} <small v-if="doc?.version">{{ labels.version }} {{ doc.version }}</small></h2>
      <div v-loading="loading" class="article">
        <HelpArticle v-if="doc" :doc="doc" :sections="sections" />
        <el-button v-if="failed" @click="read(selected, lang)">{{ labels.retry }}</el-button>
      </div>
    </template>
    <template v-else>
      <div class="actions">
        <el-button link type="primary" @click="tourPending = true; visible = false">{{ labels.tour }}</el-button>
        <el-button v-if="printing" size="small" @click="cancelPrint">{{ labels.stop }} {{ progress }}</el-button>
        <el-button v-else size="small" :disabled="!menus.length" @click="printAll">{{ labels.manual }}</el-button>
      </div>
      <el-tabs v-model="mode">
        <el-tab-pane :label="labels.directory" name="menus" />
        <el-tab-pane :label="labels.faq" name="faq" />
        <el-tab-pane :label="labels.exception" name="exception" />
      </el-tabs>
      <el-input v-model="query" clearable :placeholder="mode === 'menus' ? labels.search : labels.symptom" />
      <template v-if="mode === 'menus'">
        <el-checkbox v-if="unread.size || updatesOnly" v-model="updatesOnly">{{ labels.updates }} ({{ unread.size }})</el-checkbox>
        <section v-if="!query && !updatesOnly" class="start">
          <h3>{{ labels.quick }}</h3>
          <p v-for="(tip, i) in labels.tips" :key="i">{{ i + 1 }}. {{ tip }}</p>
        </section>
        <el-empty v-if="!results.length" :description="labels.empty" />
        <button v-for="item in results" :key="item.id" class="entry" @click="read(item, lang)">
          <span>{{ item.name }} <el-tag v-if="unread.has(item.id)" size="small">{{ labels.updated }}</el-tag></span>
          <small>{{ item.moduleName }} · {{ item.groupName }}</small>
        </button>
      </template>
      <div v-else v-loading="faqLoading" class="article">
        <el-button v-if="faqFailed" @click="fetchFaq">{{ labels.retry }}</el-button>
        <el-empty v-else-if="!faqLoading && !matches.length" :description="labels.empty" />
        <el-collapse v-else accordion :key="mode + query">
          <el-collapse-item v-for="({ item, faq }, index) in matches" :key="index" :title="faq.question" :name="index">
            <p class="answer">{{ faq.answer }}</p>
            <el-button link type="primary" @click="read(item, lang)">{{ item.name }} →</el-button>
          </el-collapse-item>
        </el-collapse>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { helpLanguage, helpText } from './helpText'
import { loadFaq, type HelpEntry } from './helpApi'
import { useManual } from './useManual'
import { searchMenus, type SearchMenu } from '@/layout/navTree'
import { useUserStore } from '@/store/modules/user'
import { useHelpReader } from './useHelpReader'
import HelpArticle from './HelpArticle.vue'

const props = defineProps<{ items: SearchMenu[]; unread: Set<string> }>()
const emit = defineEmits<{ tour: []; refresh: []; read: [menuId: string, locale: string, version: number] }>()
const { locale } = useI18n()
const lang = computed(() => helpLanguage(locale.value))
const labels = computed(() => helpText(lang.value))
const user = useUserStore()
const visible = ref(false)
const query = ref('')
const menus = computed(() => props.items.filter(item => item.linkType !== 'external' && item.pageType !== 'directory'))
const updatesOnly = ref(false)
const results = computed(() => {
  const list = query.value ? searchMenus(menus.value, query.value) : menus.value
  return updatesOnly.value ? list.filter(item => props.unread.has(item.id)) : list
})
const { selected, doc, sections, loading, failed, read, reset } = useHelpReader(user)

const mode = ref('menus')
const entries = ref<HelpEntry[]>([])
const faqLoading = ref(false)
const faqFailed = ref(false)
const tourPending = ref(false)
let version = 0
const matches = computed(() => {
  const byId = new Map(menus.value.map(item => [item.id, item]))
  return entries.value.flatMap(({ menuId, faq }) => {
    const item = byId.get(menuId)
    if (!item || faq.exception !== (mode.value === 'exception')) return []
    const text = [item.name, faq.question, faq.answer].join(' ').toLowerCase()
    return text.includes(query.value.trim().toLowerCase()) ? [{ item, faq }] : []
  })
})

async function fetchFaq() {
  const current = ++version
  faqLoading.value = true
  faqFailed.value = false
  try {
    const data = await loadFaq(lang.value)
    if (current === version) entries.value = data
  } catch {
    if (current === version) faqFailed.value = true
  } finally {
    if (current === version) faqLoading.value = false
  }
}

const { printing, progress, cancelPrint, printAll, printOne } = useManual(menus, lang, user)
async function printPage() {
  if (doc.value && selected.value) await printOne(selected.value.name, doc.value, sections.value)
}

function close() {
  version++
  cancelPrint()
  reset()
  entries.value = []
  mode.value = 'menus'
  query.value = ''
}

function afterClose() {
  if (tourPending.value) emit('tour')
  tourPending.value = false
}

function open(id?: string) {
  emit('refresh')
  updatesOnly.value = false
  reset()
  query.value = ''
  visible.value = true
  const item = menus.value.find(menu => menu.id === id)
  if (item) void read(item, lang.value)
}

watch([doc, loading], () => {
  if (visible.value && !loading.value && !failed.value && selected.value && doc.value?.version) {
    emit('read', selected.value.id, doc.value.locale || lang.value, doc.value.version)
  }
})
watch(() => props.unread.size, size => {
  if (!size) updatesOnly.value = false
})

watch(mode, value => {
  query.value = ''
  if (value !== 'menus') void fetchFaq()
})
watch([menus, lang, () => user.token, () => user.buttonIds], close)
defineExpose({ open })
</script>

<style scoped>
.actions { display: flex; justify-content: space-between; flex-wrap: wrap; gap: 8px; }
.answer { white-space: pre-wrap; overflow-wrap: anywhere; }
.start { margin: 18px 0; padding: 14px 18px; background: var(--el-fill-color-light); border-radius: 8px; }
.start h3 { margin: 0; }
.start p { line-height: 1.65; margin: 8px 0; }
.entry { display: flex; width: 100%; justify-content: space-between; gap: 12px; padding: 13px 8px;
  background: transparent; border: 0; border-bottom: 1px solid var(--el-border-color-light);
  color: var(--el-text-color-primary); cursor: pointer; text-align: left; }
.entry:hover { background: var(--el-color-primary-light-9); }
small { color: var(--el-text-color-secondary); }
.article { min-height: 120px; }
</style>
