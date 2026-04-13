<template>
  <div class="dashboard-view">
    <!-- 使用动态首页组件 -->
    <DynamicHome />
  </div>
</template>

<script setup lang="ts">
import DynamicHome from '@/modules/dashboard/components/DynamicHome.vue'

defineOptions({
  name: 'Dashboard'
})
</script>

<style scoped lang="scss">
.dashboard-view {
  width: 100%;
  height: 100%;
}
</style>
