<template>
  <el-form class="help-editor" label-position="top">
    <p class="help-hint">{{ copy.hint }}</p>
    <el-form-item :label="copy.intro">
      <el-input
        :model-value="modelValue.intro"
        type="textarea"
        :rows="3"
        maxlength="1000"
        show-word-limit
        :placeholder="copy.introPlaceholder"
        @update:model-value="setField('intro', $event)"
      />
    </el-form-item>
    <el-form-item :label="copy.steps">
      <el-input
        :model-value="modelValue.steps"
        type="textarea"
        :rows="8"
        maxlength="8000"
        show-word-limit
        :placeholder="copy.stepsPlaceholder"
        @update:model-value="setField('steps', $event)"
      />
    </el-form-item>
    <el-form-item :label="copy.cautions">
      <el-input
        :model-value="modelValue.cautions"
        type="textarea"
        :rows="4"
        maxlength="3000"
        show-word-limit
        :placeholder="copy.cautionsPlaceholder"
        @update:model-value="setField('cautions', $event)"
      />
    </el-form-item>
    <el-form-item :label="copy.auto">
      <el-switch
        :model-value="modelValue.auto"
        @update:model-value="setAuto"
      />
      <span class="help-switch-tip">{{ copy.autoTip }}</span>
    </el-form-item>
    <el-form-item :label="copy.faq">
      <p class="help-hint">{{ copy.faqHint }}</p>
      <div v-for="(item, index) in faq" :key="index" class="help-card">
        <div class="help-card-head">
          <el-radio-group
            :model-value="item.exception"
            size="small"
            @update:model-value="setFaqException(index, $event)"
          >
            <el-radio-button :value="false">{{ copy.classifyFaq }}</el-radio-button>
            <el-radio-button :value="true">{{ copy.classifyException }}</el-radio-button>
          </el-radio-group>
          <el-button link type="danger" @click="removeFaq(index)">{{ copy.remove }}</el-button>
        </div>
        <el-input
          :model-value="item.question"
          maxlength="200"
          show-word-limit
          :placeholder="copy.questionPlaceholder"
          @update:model-value="setFaqField(index, 'question', $event)"
        />
        <el-input
          :model-value="item.answer"
          type="textarea"
          :rows="3"
          maxlength="2000"
          show-word-limit
          :placeholder="copy.answerPlaceholder"
          @update:model-value="setFaqField(index, 'answer', $event)"
        />
      </div>
      <div class="help-actions">
        <el-button :disabled="faq.length >= faqMax" @click="appendFaq(false)">{{ copy.addFaq }}</el-button>
        <el-button :disabled="faq.length >= faqMax" @click="appendFaq(true)">{{ copy.addException }}</el-button>
      </div>
    </el-form-item>
    <el-form-item :label="copy.images">
      <p class="help-hint">{{ copy.imageHint }}</p>
      <div v-for="(image, index) in images" :key="index" class="help-card">
        <div class="help-card-head">
          <span class="help-muted">{{ copy.preview }}</span>
          <el-button link type="danger" @click="removeImage(index)">{{ copy.remove }}</el-button>
        </div>
        <el-image
          v-if="safeImage(image.dataUrl)"
          class="help-shot"
          :src="image.dataUrl"
          :preview-src-list="previewList"
          :initial-index="previewIndex(image.dataUrl)"
          fit="contain"
          preview-teleported
        />
        <el-input
          :model-value="image.caption"
          maxlength="200"
          show-word-limit
          :placeholder="copy.captionPlaceholder"
          @update:model-value="setCaption(index, $event)"
        />
      </div>
      <input
        ref="fileInput"
        class="help-file"
        type="file"
        accept="image/png,image/jpeg"
        @change="onPickImage"
      >
      <el-button :disabled="images.length >= imageMax || reading" :loading="reading" @click="chooseImage">
        {{ reading ? copy.imageReading : copy.addImage }}
      </el-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import { computed, ref, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { HelpDoc } from './helpTypes'
import { useArticleCopy } from './articleText'
import {
  HELP_FAQ_MAX,
  addHelpFaq,
  helpFaqList,
  patchHelpFaq,
  removeHelpFaq
} from './articleFaq'
import {
  HELP_IMAGE_MAX,
  addHelpImage,
  helpImageList,
  isSafeHelpImageUrl,
  patchHelpImage,
  readHelpImageFile,
  readableHelpImages,
  removeHelpImage
} from './articleImages'

const props = defineProps<{
  modelValue: HelpDoc
}>()

const emit = defineEmits<{
  'update:modelValue': [value: HelpDoc]
}>()

const copy = useArticleCopy()
const faqMax = HELP_FAQ_MAX
const imageMax = HELP_IMAGE_MAX
const fileInput = ref<HTMLInputElement>()
const reading = ref(false)
let readVersion = 0
onUnmounted(() => { readVersion++ })
defineExpose({ reading })

const faq = computed(() => helpFaqList(props.modelValue))
const images = computed(() => helpImageList(props.modelValue))
const previewList = computed(() => readableHelpImages(images.value).map(item => item.dataUrl))

function emitDoc(next: HelpDoc) {
  emit('update:modelValue', next)
}

function setField(field: 'intro' | 'steps' | 'cautions', value: string | number) {
  emitDoc({ ...props.modelValue, [field]: String(value) })
}

function setAuto(value: string | number | boolean) {
  emitDoc({ ...props.modelValue, auto: Boolean(value) })
}

function setFaq(next: HelpDoc['faq']) {
  emitDoc({ ...props.modelValue, faq: next })
}

function setImages(next: HelpDoc['images']) {
  emitDoc({ ...props.modelValue, images: next })
}

function appendFaq(exception: boolean) {
  const next = addHelpFaq(faq.value, exception)
  if (!next) {
    ElMessage.warning(copy.value.faqLimit)
    return
  }
  setFaq(next)
}

function removeFaq(index: number) {
  setFaq(removeHelpFaq(faq.value, index))
}

function setFaqField(index: number, field: 'question' | 'answer', value: string | number) {
  setFaq(patchHelpFaq(faq.value, index, { [field]: String(value) }))
}

function setFaqException(index: number, value: string | number | boolean | undefined) {
  setFaq(patchHelpFaq(faq.value, index, { exception: Boolean(value) }))
}

function removeImage(index: number) {
  setImages(removeHelpImage(images.value, index))
}

function setCaption(index: number, value: string | number) {
  setImages(patchHelpImage(images.value, index, { caption: String(value) }))
}

function safeImage(url: string) {
  return isSafeHelpImageUrl(url)
}

function previewIndex(url: string) {
  const index = previewList.value.indexOf(url)
  return index < 0 ? 0 : index
}

function chooseImage() {
  fileInput.value?.click()
}

function imageErrorText(error: 'type' | 'size' | 'dim' | 'invalid') {
  if (error === 'type') return copy.value.imageType
  if (error === 'size') return copy.value.imageSize
  if (error === 'dim') return copy.value.imageDim
  return copy.value.imageInvalid
}

async function onPickImage(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || reading.value) return
  if (images.value.length >= HELP_IMAGE_MAX) {
    ElMessage.warning(copy.value.imageLimit)
    return
  }
  const version = ++readVersion
  reading.value = true
  try {
    const result = await readHelpImageFile(file)
    if (version !== readVersion) return
    if (!result.ok) {
      ElMessage.error(imageErrorText(result.error))
      return
    }
    const next = addHelpImage(images.value, { caption: '', dataUrl: result.dataUrl })
    if (!next) {
      ElMessage.warning(copy.value.imageLimit)
      return
    }
    setImages(next)
  } catch {
    if (version === readVersion) ElMessage.error(copy.value.imageInvalid)
  } finally {
    if (version === readVersion) reading.value = false
  }
}
</script>

<style scoped>
.help-editor {
  color: var(--el-text-color-primary);
}

.help-hint {
  margin: 0 0 12px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.help-switch-tip,
.help-muted {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.help-switch-tip {
  margin-left: 8px;
}

.help-card {
  display: grid;
  gap: 8px;
  margin-bottom: 12px;
  padding: 10px 12px;
  background: var(--el-fill-color-light);
  border-radius: var(--el-border-radius-base);
}

.help-card-head,
.help-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.help-actions {
  justify-content: flex-start;
  flex-wrap: wrap;
}

.help-shot {
  width: 100%;
  max-height: 180px;
  background: var(--el-fill-color);
  border-radius: var(--el-border-radius-base);
}

.help-file {
  display: none;
}
</style>
