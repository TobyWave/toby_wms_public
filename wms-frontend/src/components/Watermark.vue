<template>
  <div v-if="watermarkStore.enabled && hasContent" class="system-watermark">
    <!-- 交错平铺的水印，包含配置文字/图片与当前登录用户 -->
    <div
      v-for="(pos, index) in WATERMARK_POSITIONS"
      :key="index"
      class="watermark-text-item"
      :style="pos"
    >
      <img v-if="watermarkStore.useImage && watermarkSrc" :src="watermarkSrc" class="watermark-image" />
      <div v-else-if="watermarkStore.text" class="watermark-text">
        {{ watermarkStore.text }}
      </div>
      <div v-if="watermarkStore.user" class="watermark-user">
        {{ watermarkStore.user }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useSystemConfigStore } from '@/store/modules/systemConfig'
import { useUserStore } from '@/store/modules/user'
import { useAuthedSrc } from '@/utils/authedMedia'
import { getWatermarkUser, WATERMARK_POSITIONS } from './watermarkContent'

const systemConfigStore = useSystemConfigStore()
const userStore = useUserStore()

// 水印配置
const watermarkStore = computed(() => {
  const imageUrl = systemConfigStore.getConfig('system.watermark.image')
  return {
    enabled: systemConfigStore.getConfig('system.watermark.enabled') === '1',
    text: systemConfigStore.getConfig('system.watermark.text').trim(),
    imageUrl,
    useImage: !!imageUrl,
    user: getWatermarkUser({ username: userStore.username, nickname: userStore.nickname })
  }
})

const watermarkSrc = useAuthedSrc(computed(() => watermarkStore.value.imageUrl))
const hasContent = computed(() => (
  (watermarkStore.value.useImage && !!watermarkSrc.value)
  || !!watermarkStore.value.text
  || !!watermarkStore.value.user
))
</script>

<style scoped lang="scss">
.system-watermark {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  overflow: hidden;
  pointer-events: none;
  user-select: none;

  .watermark-text-item {
    position: absolute;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    text-align: center;
    transform: translate(-50%, -50%) rotate(-20deg);
  }

  .watermark-image {
    max-width: 120px;
    max-height: 80px;
    opacity: 0.08;
    pointer-events: none;
    object-fit: contain;
  }

  .watermark-text {
    font-size: 18px;
    line-height: 1.25;
    color: rgba(0, 0, 0, 0.07);
    font-weight: 600;
    letter-spacing: 0.5px;
    white-space: nowrap;
    pointer-events: none;
    text-shadow: none;
  }

  .watermark-user {
    font-size: 14px;
    line-height: 1.25;
    color: rgba(0, 0, 0, 0.07);
    font-weight: 500;
    white-space: nowrap;
    pointer-events: none;
    text-shadow: none;
  }
}
</style>
