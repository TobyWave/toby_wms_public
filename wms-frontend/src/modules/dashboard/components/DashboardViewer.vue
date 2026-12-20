<template>
  <div class="dashboard-viewer" :style="viewerStyle">
    <!-- 图表容器 -->
    <div
      v-for="chart in renderCharts"
      :key="chart.id"
      class="chart-item"
      :style="getChartStyle(chart)"
    >
      <div v-if="chart.dataSourceId && chart.option.message" class="source-message">
        <strong>{{ chart.title }}</strong>{{ chart.option.message }}
      </div>
      <component v-else
        :is="getChartComponent(chart.type)"
        :config="chart"
        :data="chart.option"
        :theme="palette"
      />
      <small v-if="chart.option.truncated" class="limit">仅展示前 500 行</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent } from 'vue'
import type { ChartConfig, LayoutItem, ThemeConfig } from '../types/dashboard-config'
import type { ChartType } from '../types/dashboard-config'
import { mapSource, useBiSeries } from '../biSeries'

// Props
interface Props {
  layoutConfig: LayoutItem[]
  chartConfigs: ChartConfig[]
  themeConfig?: ThemeConfig
}

const props = withDefaults(defineProps<Props>(), {
  themeConfig: undefined
})

const states = useBiSeries(() => props.chartConfigs)
const palette = computed(() => {
  const theme = props.themeConfig
  if (!theme) return undefined
  const dark = theme.mode !== 'light'
  return {
    backgroundColor: theme.mode === 'tech' ? '#07182d' : dark ? '#171c25' : '#f0f4f8',
    textColor: dark ? '#e2edf9' : '#20334b',
    primaryColor: theme.mode === 'tech' ? '#32dfce' : dark ? '#82baff' : '#1768bd',
    ...theme
  }
})

// 查看器样式
const viewerStyle = computed(() => {
  const theme = palette.value
  if (!theme) return {}

  return {
    backgroundColor: theme.backgroundColor,
    color: theme.textColor,
    fontSize: theme.fontSize?.medium ? `${theme.fontSize.medium}px` : undefined
  }
})

// 渲染的图表列表（包含布局信息）
const renderCharts = computed(() => {
  return props.chartConfigs.map(chart => {
    const layout = props.layoutConfig.find(l => l.id === chart.layoutId)
    if (chart.dataSourceId) {
      const option: Record<string, any> = mapSource(chart, states.get(chart.dataSourceId))
      const title = chart.type !== 'number' && option.unit ? chart.title + '（' + option.unit + '）' : chart.title
      return { ...chart, title, option, layout }
    }
    const option = { ...chart.option }
    return {
      ...chart, option,
      layout
    }
  })
})

// 获取图表样式
const getChartStyle = (chart: ChartConfig & { layout?: LayoutItem }) => {
  const layout = chart.layout
  const styles = {
    backgroundColor: palette.value?.mode === 'tech' ? '#102941' : palette.value?.mode === 'dark' ? '#242f40' : '#fff',
    ...chart.styles
  }

  // 如果有布局信息，使用网格布局
  if (layout) {
    return {
      gridRow: `${layout.y + 1} / span ${layout.h}`,
      gridColumn: `${layout.x + 1} / span ${layout.w}`,
      ...styles
    }
  }

  // 否则使用绝对定位
  return styles
}

// 获取图表组件
const components: Record<string, any> = {
  line: defineAsyncComponent(() => import('./charts/WmsLineChart.vue')),
  bar: defineAsyncComponent(() => import('./charts/WmsBarChart.vue')),
  pie: defineAsyncComponent(() => import('./charts/WmsPieChart.vue')),
  card: defineAsyncComponent(() => import('./charts/WmsCardChart.vue')),
  number: defineAsyncComponent(() => import('./charts/WmsNumberChart.vue'))
}
const getChartComponent = (type: ChartType) => components[type] || components.number
</script>

<style scoped lang="scss">
.dashboard-viewer {
  position: relative;
  width: 100%;
  height: 100%;
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  grid-auto-rows: minmax(108px, auto);
  gap: 16px;
  padding: 16px;
  box-sizing: border-box;
  overflow: auto;

  .source-message { display: grid; height: 100%; place-content: center; gap: 8px; text-align: center; }
  .limit { position: absolute; top: 12px; right: 12px; }
  .chart-item {
    position: relative;
    min-height: 0;
    min-width: 0;
    > :deep(div) { box-sizing: border-box; }
    :deep(.chart-title), :deep(.number-title) { color: inherit; }
    border-radius: 8px;
    overflow: hidden;
    transition: all 0.3s ease;

    &:hover {
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
    }
  }
}
</style>
