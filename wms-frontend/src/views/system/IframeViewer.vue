<template>
  <div class="iframe-viewer">
    <div v-if="!url" class="no-url">
      <el-icon><WarningFilled /></el-icon>
      <p>未设置有效地址</p>
      <p v-if="menuId" class="debug-info">Menu ID: {{ menuId }}</p>
    </div>
    <iframe
      v-else
      :src="url"
      frameborder="0"
      class="iframe-content"
      @load="handleLoad"
      @error="handleLoadError"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'

defineOptions({
  name: 'IframeViewer'
})

const props = defineProps<{
  menuId?: string
  url?: string
}>()

const url = computed(() => {
  return props.url || ''
})

const hasLoaded = ref(false)

onMounted(() => {
  if (url.value && !url.value.startsWith('http://') && !url.value.startsWith('https://')) {
    ElMessage.warning('URL 格式可能不正确，应以 http:// 或 https:// 开头')
  }
})

const handleLoad = () => {
  hasLoaded.value = true
}

const handleLoadError = () => {
  ElMessage.error('页面加载失败，该网站可能不允许在 iframe 中嵌入')
}
</script>

<style scoped lang="scss">
.iframe-viewer {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;

  .iframe-content {
    width: 100%;
    height: 100%;
    border: none;
  }

  .no-url {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    color: #909399;

    .el-icon {
      font-size: 64px;
      margin-bottom: 16px;
    }

    p {
      font-size: 16px;
      margin: 0;
    }

    .debug-info {
      font-size: 12px;
      margin-top: 8px;
      color: #f56c6c;
    }
  }
}
</style>
