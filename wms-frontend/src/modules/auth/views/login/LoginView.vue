<template>
  <div class="login-container">
    <!-- 左侧视觉区 -->
    <div class="left-panel">
      <CircuitBackground />
      <div class="brand-content">
        <h1 class="brand-title">智能仓储管理</h1>
        <p class="brand-subtitle">赋能新能源 · 智造未来</p>
        <p class="brand-subtitle-en">SMART WAREHOUSE MANAGEMENT</p>
      </div>
      <BatteryGraphic class="battery-graphic" />
    </div>

    <!-- 右侧登录区 -->
    <div class="right-panel">
      <div class="login-card">
        <div class="card-header">
          <div class="logo-icon">
            <svg class="battery-logo" viewBox="0 0 24 24" fill="none">
              <rect x="2" y="7" width="16" height="10" rx="2" stroke="white" stroke-width="1.5"/>
              <path d="M18 10V14" stroke="white" stroke-width="1.5" stroke-linecap="round"/>
              <path d="M8 10L10 14L8 14L10 18" stroke="url(#logoGradient)" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
              <defs>
                <linearGradient id="logoGradient" x1="8" y1="10" x2="10" y2="18">
                  <stop offset="0%" stop-color="#00F0FF"/>
                  <stop offset="100%" stop-color="#00D9A5"/>
                </linearGradient>
              </defs>
            </svg>
          </div>
          <h2>智能仓储管理系统</h2>
          <p class="subtitle">WMS Management System</p>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="请输入用户名"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              clearable
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-btn"
              :loading="loading"
              @click="handleLogin"
            >
              {{ loading ? '登录中...' : '登录' }}
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/modules/user'
import type { LoginRequest } from '@/types'
import CircuitBackground from './components/CircuitBackground.vue'
import BatteryGraphic from './components/BatteryGraphic.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loginFormRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive<LoginRequest>({
  username: '',
  password: ''
})

const loginRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return

  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await userStore.login(loginForm)
        ElMessage.success('登录成功')

        const redirect = (route.query.redirect as string) || '/'
        await router.push(redirect)
      } catch (error: any) {
        ElMessage.error(error.message || '登录失败，请检查用户名和密码')
      } finally {
        loading.value = false
      }
    }
  })
}

onMounted(() => {
  if (userStore.isLogin) {
    router.push('/')
  }
})
</script>

<style scoped lang="scss">
@use '@/assets/styles/auth/login-dark.scss' as *;
</style>
