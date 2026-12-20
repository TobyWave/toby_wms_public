<template>
  <div class="wms-card-chart" :style="chartStyle">
    <div class="card-header">
      <h3 class="card-title">{{ config.title }}</h3>
      <el-icon v-if="config.option.icon" class="card-icon" :style="{ color: themeConfig?.primaryColor }">
        <component :is="config.option.icon" />
      </el-icon>
    </div>
    <div class="card-content">
      <div class="card-value" :style="{ color: themeConfig?.primaryColor }">
        {{ formattedValue }}
      </div>
      <div v-if="config.option.description" class="card-description">
        {{ config.option.description }}
      </div>
    </div>
    <div v-if="config.option.footer" class="card-footer">
      {{ config.option.footer }}
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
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
    padding: styles.padding || '20px',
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
</script>

<style scoped lang="scss">
.wms-card-chart {
  display: flex;
  flex-direction: column;
  height: 100%;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;

    .card-title {
      margin: 0;
      font-size: 14px;
      font-weight: 500;
      color: #909399;
    }

    .card-icon {
      font-size: 24px;
    }
  }

  .card-content {
    flex: 1;

    .card-value {
      font-size: 32px;
      font-weight: bold;
      margin-bottom: 8px;
    }

    .card-description {
      font-size: 12px;
      color: #909399;
    }
  }

  .card-footer {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid #ebeef5;
    font-size: 12px;
    color: #909399;
  }
}
</style>
