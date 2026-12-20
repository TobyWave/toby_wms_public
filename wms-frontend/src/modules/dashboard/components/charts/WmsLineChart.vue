<template>
  <div class="wms-line-chart" :style="chartStyle">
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

  const option = {
    tooltip: {
      trigger: 'axis'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: props.config.option.xData || [],
      boundaryGap: false,
      axisLabel: {
        color: props.theme?.textColor || '#303133'
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        color: props.theme?.textColor || '#303133'
      }
    },
    series: [
      {
        name: props.config.title,
        type: 'line',
        data: props.config.option.yData || [],
        smooth: true,
        areaStyle: props.config.option.showArea || false,
        itemStyle: {
          color: props.theme?.primaryColor || '#409eff'
        },
        lineStyle: {
          width: 2
        }
      }
    ]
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
.wms-line-chart {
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
