<template>
  <div class="wms-pie-chart" :style="chartStyle">
    <div class="chart-header">
      <h3 class="chart-title">{{ config.title }}</h3>
    </div>
    <div ref="chartRef" class="chart-container"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, onUnmounted, computed } from 'vue'
import * as echarts from './chartEngine'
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

const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

const chartStyle = computed(() => {
  const styles = props.config.styles || {}
  return {
    padding: styles.padding || '16px',
    backgroundColor: styles.backgroundColor,
    border: styles.borderWidth ? `${styles.borderWidth}px solid ${styles.borderColor}` : undefined
  }
})

const initChart = () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value)
  updateChart()
}

const updateChart = () => {
  if (!chartInstance) return

  const colors = props.theme?.chartColors || ['#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de', '#3ba272']

  const option = {
    tooltip: {
      trigger: 'item'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: {
        color: props.theme?.textColor || '#303133'
      }
    },
    series: [
      {
        name: props.config.title,
        type: 'pie',
        radius: props.config.option.radius || '50%',
        data: props.config.option.data || [],
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        },
        label: {
          color: props.theme?.textColor || '#303133'
        }
      }
    ],
    color: colors
  }

  chartInstance.setOption(option)
}

watch(
  () => [props.config, props.data, props.theme],
  () => {
    updateChart()
  },
  { deep: true }
)

let observer: ResizeObserver | undefined
onMounted(() => {
  initChart()
  observer = new ResizeObserver(() => chartInstance?.resize())
  if (chartRef.value) observer.observe(chartRef.value)
})

onUnmounted(() => {
  chartInstance?.dispose()
  observer?.disconnect()
})
</script>

<style scoped lang="scss">
.wms-pie-chart {
  display: flex;
  flex-direction: column;
  height: 100%;

  .chart-header {
    .chart-title {
      margin: 0 0 16px;
      font-size: 16px;
      font-weight: 500;
      color: #303133;
    }
  }

  .chart-container {
    flex: 1;
    min-height: 0;
  }
}
</style>
