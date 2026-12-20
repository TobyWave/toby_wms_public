<template>
  <div class="login-container">
    <div class="left-panel">
      <div class="brand-content">
        <div class="wordmark">
          <svg viewBox="0 0 44 44" fill="none" aria-hidden="true">
            <path d="M2 13 22 3 42 13 22 23Z" fill="#66ffe0"/>
            <path d="M2 21 22 31 42 21M2 29 22 39 42 29" stroke="#36cee5" stroke-width="4"/>
          </svg>
          <span>TOBY LOW CODE</span>
        </div>
        <h1>Toby 低代码平台</h1>
        <p>动态表单 <span>·</span> 可配置工作台</p>
      </div>
    </div>

    <div class="right-panel">
      <div class="login-card">
        <div class="card-header">
          <h2>欢迎登录</h2>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username" label="用户名">
            <el-input
              v-model="loginForm.username"
              autocomplete="username"
              placeholder="请输入用户名"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password" label="密码">
            <el-input
              v-model="loginForm.password"
              autocomplete="current-password"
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
            <el-button icon="Right"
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
import { showFailure } from '@/utils/requestError'
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/modules/user'
import type { LoginRequest } from '@/types'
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
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}

async function submit(data: LoginRequest) {
  if (loading.value) return
  loading.value = true
  try {
    await userStore.login(data)
    ElMessage.success('登录成功')
    await router.replace((route.query.redirect as string) || '/')
  } catch (error) {
    showFailure(error, '登录失败')
  } finally {
    loading.value = false
  }
}

const handleLogin = async () => {
  if (loading.value) return
  if (await loginFormRef.value?.validate().catch(() => false)) await submit(loginForm)
}

onMounted(() => {
  if (userStore.isLogin) {
    router.push('/')
    return
  }
})
</script>

<style scoped lang="scss">
@use '@/assets/styles/auth/login-dark.scss' as *;

.mode-tabs {
  display: flex;
  margin-bottom: 24px;
  padding: 4px;
  background: #061b3066;
  border-radius: 10px;

  button {
    flex: 1;
    padding: 10px 2px;
    border: 0;
    border-radius: 7px;
    background: transparent;
    color: #acc3d8;
    cursor: pointer;

    transition: background-color .2s, color .2s;
    &:hover { color: #e0ffff; }
    &[aria-pressed="true"] {
      background: linear-gradient(115deg, #29e6c52b, #30bfff20);
      box-shadow: inset 0 0 0 1px #67ffec47, inset 0 -2px 0 #58ead8;
      color: #8effed;
    }
  }
}

.device-login {
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 9px;
  text-align: center;
  min-height: 258px;
  color: #76eadd;
  strong { letter-spacing: .04em; font-size: 18px; color: #f4faff; }
  span { font-size: 14px; color: #acc3d8; }
}

.retry {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-top: 6px;
  padding: 9px 22px;
  border: 1px solid #63f5df80;
  border-radius: 8px;
  background: linear-gradient(105deg, #16c5ad35, #1889d12b);
  color: #9effef;
  font: inherit;
  font-size: 14px;
  cursor: pointer;
  &:hover { background-color: #22d5bf26; box-shadow: 0 0 18px #36ebd821; }
}
</style>
