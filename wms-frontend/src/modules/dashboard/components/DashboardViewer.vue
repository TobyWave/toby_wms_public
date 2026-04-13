<template>
  <div class="dashboard-viewer" :style="viewerStyle">
    <!-- 图表容器 -->
    <div
      v-for="chart in renderCharts"
      :key="chart.id"
      class="chart-item"
      :style="getChartStyle(chart)"
    >
      <component
        :is="getChartComponent(chart.type)"
        :config="chart"
        :data="getChartData(chart)"
        :theme="themeConfig"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ChartConfig, LayoutItem, ThemeConfig } from '../types/dashboard-config'
import type { ChartType } from '../types/dashboard-config'
import { useDashboardConfigStore } from '../stores/dashboard-config'

// Props
interface Props {
  layoutConfig: LayoutItem[]
  chartConfigs: ChartConfig[]
  themeConfig?: ThemeConfig
}

const props = withDefaults(defineProps<Props>(), {
  themeConfig: undefined
})

const dashboardConfigStore = useDashboardConfigStore()

// 查看器样式
const viewerStyle = computed(() => {
  const theme = props.themeConfig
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
    return {
      ...chart,
      layout
    }
  })
})

// 获取图表样式
const getChartStyle = (chart: ChartConfig & { layout?: LayoutItem }) => {
  const layout = chart.layout
  const styles = chart.styles || {}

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
const getChartComponent = (type: ChartType) => {
  // 动态导入图表组件（只导入已创建的组件）
  const components: Record<string, any> = {
    line: () => import('./charts/WmsLineChart.vue'),
    bar: () => import('./charts/WmsBarChart.vue'),
    pie: () => import('./charts/WmsPieChart.vue'),
    card: () => import('./charts/WmsCardChart.vue'),
    number: () => import('./charts/WmsNumberChart.vue')
  }

  // 未实现的图表类型暂时使用number组件
  return components[type] || components.number
}

// 获取图表数据
const getChartData = (chart: ChartConfig) => {
  // 从 store 中获取对应的数据
  // 这里可以根据 chart.dataSourceId 或其他方式获取数据
  return dashboardConfigStore.statsData
}
</script>

<style scoped lang="scss">
.dashboard-viewer {
  position: relative;
  width: 100%;
  height: 100%;
  display: grid;
  grid-template-columns: repeat(12, 1fr);
  grid-auto-rows: minmax(100px, auto);
  gap: 16px;
  padding: 16px;
  box-sizing: border-box;
  overflow: auto;

  .chart-item {
    position: relative;
    min-height: 200px;
    border-radius: 8px;
    overflow: hidden;
    transition: all 0.3s ease;

    &:hover {
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
    }
  }
}
</style>
