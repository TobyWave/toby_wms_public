<template>
  <div class="error-page">
    <div class="error-content">
      <h1>404</h1>
      <h2>页面不存在</h2>
      <p>抱歉，您访问的页面不存在或已被删除</p>
      <el-button icon="HomeFilled" type="primary" @click="goHome">返回首页</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const goHome = () => {
  router.push('/')
}
</script>

<style scoped lang="scss">
.error-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f0f2f5;
}

.error-content {
  text-align: center;

  .error-image {
    width: 350px;
    margin-bottom: 30px;
  }

  h1 {
    font-size: 72px;
    color: #409EFF;
    margin: 0;
  }

  h2 {
    font-size: 24px;
    color: #303133;
    margin: 20px 0;
  }

  p {
    font-size: 16px;
    color: #606266;
    margin-bottom: 30px;
  }
}
</style>