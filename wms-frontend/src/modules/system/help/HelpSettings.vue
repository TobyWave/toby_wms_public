<template>
  <el-button class="wms-btn wms-btn--outline" @click="open">{{ labels.edit }}</el-button>
  <el-dialog v-model="visible" :title="labels.edit" width="min(620px, 94vw)" append-to-body destroy-on-close>
    <div v-loading="loading" class="editor">
      <el-radio-group :model-value="language" :disabled="loading || dirty || editor?.reading" @change="switchLanguage">
        <el-radio-button value="zh-CN">中文</el-radio-button>
        <el-radio-button value="en-US">English</el-radio-button>
        <el-radio-button value="th-TH">ไทย</el-radio-button>
      </el-radio-group>
      <div class="history-line" v-if="doc">
        <span>{{ labels.version }} {{ doc.version ?? 0 }}</span>
        <HelpHistory :menu-id="menuId" :locale="language" :current="doc" :version="doc.version ?? 0"
          :disabled="loading || dirty || !!editor?.reading" @restored="restored" />
      </div>
      <p>{{ labels.note }}</p>
      <template v-if="doc">
        <HelpArticle v-if="preview" :doc="doc" :sections="[]" />
        <HelpEditor v-else ref="editor" :key="language" v-model="doc" @update:model-value="dirty = true" />
      </template>
      <el-button v-else-if="!loading" @click="load">{{ labels.retry }}</el-button>
    </div>
    <template #footer>
      <el-button @click="visible = false">{{ labels.cancel }}</el-button>
      <el-button :disabled="!doc || editor?.reading" @click="preview = !preview">{{ preview ? labels.resume : labels.preview }}</el-button>
      <el-button type="primary" :disabled="!doc || editor?.reading" :loading="loading" @click="save">{{ labels.save }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { helpLanguage, helpText } from './helpText'
import { ElMessage } from 'element-plus'
import HelpArticle from './HelpArticle.vue'
import HelpEditor from './HelpEditor.vue'
import { loadHelp, saveHelp, notifyHelpChanged } from './helpApi'
import HelpHistory from './HelpHistory.vue'
import type { HelpDoc } from './helpTypes'

const props = defineProps<{ menuId: string }>()
const visible = ref(false)
const editor = ref<InstanceType<typeof HelpEditor>>()
const preview = ref(false)
const doc = ref<HelpDoc>()
const loading = ref(false)

const { locale } = useI18n()
const labels = computed(() => helpText(locale.value))
const language = ref('zh-CN')
const dirty = ref(false)

function open() {
  language.value = helpLanguage(locale.value)
  dirty.value = false
  void load()
}

function switchLanguage(value: unknown) {
  language.value = helpLanguage(String(value))
  void load()
}

async function load() {
  if (loading.value) return
  visible.value = true
  loading.value = true
  preview.value = false
  doc.value = undefined
  try {
    const result = await loadHelp(props.menuId, language.value)
    if (!result.locale || result.version == null) {
      ElMessage.error(labels.value.upgrade)
      return
    }
    doc.value = result.locale === language.value ? result :
      { intro: '', steps: '', cautions: '', auto: result.auto, images: [], faq: [], version: 0 }
  } catch {
    // 请求拦截器展示错误，禁止用空文档覆盖原内容。
  } finally {
    loading.value = false
  }
}

function restored() {
  notifyHelpChanged()
  void load()
}

async function save() {
  if (!doc.value || loading.value) return
  loading.value = true
  try {
    await saveHelp(props.menuId, { ...doc.value, locale: language.value })
    notifyHelpChanged()
    ElMessage.success(labels.value.saved)
    visible.value = false
  } catch {
    // 保留编辑内容，允许重试。
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.history-line { display: flex; justify-content: space-between; align-items: center; margin-top: 12px; }
.editor { min-height: 120px; max-height: 60vh; overflow: auto; }
</style>
