<template>
  <div class="wms-number-chart" :style="chartStyle">
    <div class="number-title">{{ config.title }}</div>
    <div class="number-value" :style="{ color: themeConfig?.primaryColor }">
      {{ formattedValue }}<small v-if="config.option.unit"> {{ config.option.unit }}</small>
    </div>
    <div v-if="config.option.showTrend" class="number-trend" :class="trendClass">
      <el-icon><component :is="trendIcon" /></el-icon>
      <span>{{ trendValue }}%</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ArrowUp, ArrowDown } from '@element-plus/icons-vue'
import type { ChartConfig, ThemeConfig } from '../../types/dashboard-config'

interface Props {
  config: ChartConfig
  data?: any
  theme?: ThemeConfig
}

const props = withDefaults(defineProps<Props>(), {
  data: undefined,
  theme: undefined
})

const themeConfig = computed(() => props.theme)

const chartStyle = computed(() => {
  const styles = props.config.styles || {}
  return {
    padding: styles.padding || '16px',
    backgroundColor: styles.backgroundColor,
    border: styles.borderWidth ? `${styles.borderWidth}px solid ${styles.borderColor}` : undefined
  }
})

const formattedValue = computed(() => {
  const value = props.config.option.value || 0
  const format = props.config.option.format || 'number'

  if (format === 'number') {
    return value.toLocaleString()
  } else if (format === 'percent') {
    return `${value}%`
  } else if (format === 'currency') {
    return `¥${value.toLocaleString()}`
  }
  return value
})

const trendValue = computed(() => props.config.option.trend || 0)
const trendClass = computed(() => (trendValue.value >= 0 ? 'trend-up' : 'trend-down'))
const trendIcon = computed(() => (trendValue.value >= 0 ? ArrowUp : ArrowDown))
</script>

<style scoped lang="scss">
.wms-number-chart {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;

  .number-title {
    font-size: 14px;
    color: #909399;
    margin-bottom: 8px;
  }

  .number-value {
    font-size: 32px;
    font-weight: bold;
    margin-bottom: 4px;
  }

  .number-trend {
    display: flex;
    align-items: center;
    font-size: 12px;

    &.trend-up {
      color: #67c23a;
    }

    &.trend-down {
      color: #f56c6c;
    }

    .el-icon {
      margin-right: 4px;
    }
  }
}
</style>
