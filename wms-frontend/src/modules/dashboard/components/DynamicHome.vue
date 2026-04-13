<template>
  <div class="dynamic-home" :class="themeClass">
    <!-- 空白模式 -->
    <div v-if="configType === 'blank'" class="blank-home">
      <el-empty description="首页未配置" />
    </div>

    <!-- 背景图片模式 -->
    <div
      v-else-if="configType === 'background'"
      class="background-home"
      :style="{ backgroundImage: `url(${backgroundImage})` }"
    >
      <div class="background-overlay"></div>
    </div>

    <!-- 大屏模式 -->
    <div v-else-if="configType === 'dashboard'" class="dashboard-home">
      <DashboardViewer
        v-if="chartConfigs.length > 0"
        :layout-config="layoutConfig"
        :chart-configs="chartConfigs"
        :theme-config="themeConfig"
      />
      <el-empty v-else description="大屏未配置" />
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-overlay">
      <el-icon class="is-loading"><Loading /></el-icon>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, watch } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { useDashboardConfigStore } from '../stores/dashboard-config'
import { dashboardWs } from '@/utils/websocket'
import DashboardViewer from './DashboardViewer.vue'
import type { DashboardConfigType } from '../types/dashboard-config'

const dashboardConfigStore = useDashboardConfigStore()

// 加载状态
const loading = computed(() => dashboardConfigStore.loading)

// 配置类型
const configType = computed((): DashboardConfigType => dashboardConfigStore.configType || 'blank')

// 背景图片
const backgroundImage = computed(() => dashboardConfigStore.backgroundImage)

// 布局配置
const layoutConfig = computed(() => dashboardConfigStore.layoutConfig)

// 图表配置
const chartConfigs = computed(() => dashboardConfigStore.chartConfigs)

// 主题配置
const themeConfig = computed(() => dashboardConfigStore.themeConfig)

// 主题样式类
const themeClass = computed(() => {
  const mode = themeConfig.value?.mode || 'light'
  return `theme-${mode}`
})

// 加载默认配置
const loadConfig = async () => {
  try {
    await dashboardConfigStore.loadDefaultConfig()
  } catch (error) {
    console.error('加载首页配置失败:', error)
  }
}

// 监听配置变化，订阅实时数据
watch(
  () => configType.value,
  (newType) => {
    if (newType === 'dashboard') {
      // 订阅实时数据
      dashboardWs.subscribeDashboardData({
        onOverviewUpdate: (data) => {
          console.log('Overview update:', data)
          // 更新统计数据
        },
        onInventoryUpdate: (data) => {
          console.log('Inventory update:', data)
        },
        onInboundUpdate: (data) => {
          console.log('Inbound update:', data)
        },
        onOutboundUpdate: (data) => {
          console.log('Outbound update:', data)
        }
      })
    } else {
      // 取消订阅
      dashboardWs.unsubscribeAll()
    }
  },
  { immediate: true }
)

onMounted(() => {
  loadConfig()
})

onUnmounted(() => {
  // 取消订阅
  dashboardWs.unsubscribeAll()
})
</script>

<style scoped lang="scss">
.dynamic-home {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;

  &.theme-light {
    --bg-color: #f5f7fa;
    --text-color: #303133;
    --card-bg: #ffffff;
  }

  &.theme-dark {
    --bg-color: #1a1a1a;
    --text-color: #e5e5e5;
    --card-bg: #2d2d2d;
  }

  &.theme-tech {
    --bg-color: #0b1120;
    --text-color: #00f0ff;
    --card-bg: rgba(11, 17, 32, 0.8);
  }
}

.blank-home {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  background-color: var(--bg-color);
}

.background-home {
  position: relative;
  width: 100%;
  height: 100%;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;

  .background-overlay {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background-color: rgba(0, 0, 0, 0.3);
  }
}

.dashboard-home {
  width: 100%;
  height: 100%;
  background-color: var(--bg-color);
}

.loading-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: rgba(0, 0, 0, 0.5);
  z-index: 9999;

  .el-icon {
    font-size: 48px;
    color: #409eff;
  }
}
</style>
