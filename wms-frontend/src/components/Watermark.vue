<template>
  <div v-if="watermarkStore.enabled" class="system-watermark">
    <!-- 多个重复的水印文字分布在页面上 -->
    <div
      v-for="i in 25"
      :key="i"
      class="watermark-text-item"
      :style="getWatermarkItemStyle(i)"
    >
      <img v-if="watermarkStore.useImage && watermarkSrc" :src="watermarkSrc" class="watermark-image" />
      <div v-else-if="watermarkStore.text" class="watermark-text">
        {{ watermarkStore.text }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useSystemConfigStore } from '@/store/modules/systemConfig'
import { useAuthedSrc } from '@/utils/authedMedia'

const systemConfigStore = useSystemConfigStore()

// 水印配置
const watermarkStore = computed(() => ({
  enabled: systemConfigStore.getConfig('system.watermark.enabled') === '1',
  text: systemConfigStore.getConfig('system.watermark.text'),
  imageUrl: systemConfigStore.getConfig('system.watermark.image'),
  useImage: !!systemConfigStore.getConfig('system.watermark.image')
}))

const watermarkSrc = useAuthedSrc(computed(() => watermarkStore.value.imageUrl))

// 计算每个水印文字的位置和旋转角度
const getWatermarkItemStyle = (index: number) => {
  const positions = [
    // 第一排 (5个)
    { top: '8%', left: '10%', transform: 'rotate(-15deg)' },
    { top: '8%', left: '30%', transform: 'rotate(-25deg)' },
    { top: '8%', left: '50%', transform: 'rotate(-35deg)' },
    { top: '8%', left: '70%', transform: 'rotate(-25deg)' },
    { top: '8%', left: '85%', transform: 'rotate(-15deg)' },

    // 第二排 (5个)
    { top: '25%', left: '5%', transform: 'rotate(10deg)' },
    { top: '25%', left: '25%', transform: 'rotate(5deg)' },
    { top: '25%', left: '45%', transform: 'rotate(-5deg)' },
    { top: '25%', left: '65%', transform: 'rotate(15deg)' },
    { top: '25%', left: '85%', transform: 'rotate(10deg)' },

    // 第三排 (5个)
    { top: '42%', left: '10%', transform: 'rotate(-20deg)' },
    { top: '42%', left: '30%', transform: 'rotate(-10deg)' },
    { top: '42%', left: '50%', transform: 'rotate(0deg)' },
    { top: '42%', left: '70%', transform: 'rotate(10deg)' },
    { top: '42%', left: '90%', transform: 'rotate(20deg)' },

    // 第四排 (5个)
    { top: '58%', left: '5%', transform: 'rotate(15deg)' },
    { top: '58%', left: '25%', transform: 'rotate(25deg)' },
    { top: '58%', left: '45%', transform: 'rotate(-5deg)' },
    { top: '58%', left: '65%', transform: 'rotate(-15deg)' },
    { top: '58%', left: '85%', transform: 'rotate(5deg)' },

    // 第五排 (5个)
    { top: '75%', left: '10%', transform: 'rotate(-15deg)' },
    { top: '75%', left: '30%', transform: 'rotate(-25deg)' },
    { top: '75%', left: '50%', transform: 'rotate(-35deg)' },
    { top: '75%', left: '70%', transform: 'rotate(-25deg)' },
    { top: '75%', left: '85%', transform: 'rotate(-15deg)' }
  ]

  return positions[index % positions.length]
}
</script>

<style scoped lang="scss">
.system-watermark {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  pointer-events: none;
  user-select: none;

  .watermark-text-item {
    position: absolute;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .watermark-image {
    max-width: 150px;
    max-height: 150px;
    opacity: 0.06;
    pointer-events: none;
    object-fit: contain;
  }

  .watermark-text {
    font-size: 24px;
    color: rgba(0, 0, 0, 0.05);
    font-weight: bold;
    white-space: nowrap;
    pointer-events: none;
    text-shadow: none;
  }
}
</style>
