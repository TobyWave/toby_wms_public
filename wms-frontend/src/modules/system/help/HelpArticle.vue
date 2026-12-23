<template>
  <article class="help-article">
    <el-empty v-if="empty" :description="copy.empty" />
    <template v-else>
      <section v-if="intro" class="help-block">
        <h3>{{ copy.intro }}</h3>
        <p class="help-text">{{ intro }}</p>
      </section>
      <section v-if="steps" class="help-block">
        <h3>{{ copy.steps }}</h3>
        <p class="help-text">{{ steps }}</p>
      </section>
      <section v-if="cautions" class="help-block">
        <h3>{{ copy.cautions }}</h3>
        <p class="help-text">{{ cautions }}</p>
      </section>
      <section v-if="images.length" class="help-block">
        <h3>{{ copy.images }}</h3>
        <figure v-for="(image, index) in images" :key="index" class="help-figure">
          <el-image
            class="help-shot"
            :src="image.dataUrl"
            :preview-src-list="previewList"
            :initial-index="index"
            fit="contain"
            preview-teleported
          />
          <figcaption v-if="image.caption" class="help-text">{{ image.caption }}</figcaption>
        </figure>
      </section>
      <section v-if="faq.faq.length" class="help-block">
        <h3>{{ copy.faq }}</h3>
        <el-collapse>
          <el-collapse-item
            v-for="(item, index) in faq.faq"
            :key="'faq-' + index"
            :title="item.question || copy.question"
          >
            <p class="help-text">{{ item.answer }}</p>
          </el-collapse-item>
        </el-collapse>
      </section>
      <section v-if="faq.exceptions.length" class="help-block">
        <h3>{{ copy.exception }}</h3>
        <el-collapse>
          <el-collapse-item
            v-for="(item, index) in faq.exceptions"
            :key="'ex-' + index"
            :title="item.question || copy.question"
          >
            <p class="help-text">{{ item.answer }}</p>
          </el-collapse-item>
        </el-collapse>
      </section>
      <section v-if="doc.auto && visibleSections.length" class="help-block">
        <h3>{{ copy.auto }}</h3>
        <p class="help-note">{{ copy.autoNote }}</p>
        <div class="help-sections">
          <section v-for="(section, index) in visibleSections" :key="index" class="help-section">
            <h4>{{ section.title }}</h4>
            <ul>
              <li v-for="(item, itemIndex) in section.items" :key="itemIndex">{{ item }}</li>
            </ul>
          </section>
        </div>
      </section>
    </template>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { HelpDoc, HelpSection } from './helpTypes'
import { useArticleCopy } from './articleText'
import { helpFaqList, readableHelpFaq } from './articleFaq'
import { helpImageList, readableHelpImages } from './articleImages'

const props = defineProps<{
  doc: HelpDoc
  sections: HelpSection[]
}>()

const copy = useArticleCopy()
const intro = computed(() => props.doc.intro.trim())
const steps = computed(() => props.doc.steps.trim())
const cautions = computed(() => props.doc.cautions.trim())
const images = computed(() => readableHelpImages(helpImageList(props.doc)))
const previewList = computed(() => images.value.map(item => item.dataUrl))
const faq = computed(() => readableHelpFaq(helpFaqList(props.doc)))
const visibleSections = computed(() =>
  props.sections
    .map(section => ({
      title: section.title.trim(),
      items: section.items.map(item => item.trim()).filter(Boolean)
    }))
    .filter(section => section.title || section.items.length)
)
const empty = computed(() =>
  !intro.value &&
  !steps.value &&
  !cautions.value &&
  !images.value.length &&
  !faq.value.faq.length &&
  !faq.value.exceptions.length &&
  !(props.doc.auto && visibleSections.value.length)
)
</script>

<style scoped>
.help-article {
  color: var(--el-text-color-primary);
  line-height: 1.7;
  overflow-wrap: anywhere;
}

.help-block + .help-block {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-lighter);
}

h3 {
  margin: 0 0 8px;
  font-size: 15px;
  color: var(--el-text-color-primary);
}

h4 {
  margin: 0 0 6px;
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.help-text,
.help-note,
.help-muted,
ul {
  margin: 0;
}

.help-text {
  white-space: pre-wrap;
  color: var(--el-text-color-regular);
}

.help-note,
.help-muted {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.help-sections {
  display: grid;
  gap: 12px;
  margin-top: 10px;
}

.help-section {
  padding: 10px 12px;
  background: var(--el-fill-color-light);
  border-radius: var(--el-border-radius-base);
}

.help-figure {
  margin: 0 0 12px;
}

.help-shot {
  width: 100%;
  max-height: 240px;
  background: var(--el-fill-color-light);
  border-radius: var(--el-border-radius-base);
}

figcaption {
  margin-top: 6px;
}

ul {
  padding-left: 1.2em;
  color: var(--el-text-color-regular);
}

li + li {
  margin-top: 4px;
}
</style>
