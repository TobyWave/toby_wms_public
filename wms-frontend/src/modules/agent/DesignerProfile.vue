<template>
  <el-button v-if="agent?.features.value.personal" link type="primary" @click="open">个人模型</el-button>
  <el-dialog v-model="visible" append-to-body title="个人模型" width="min(520px, 94vw)" :close-on-click-modal="!busy" :close-on-press-escape="!busy" :show-close="!busy" @closed="reset">
    <el-alert v-if="!canUpload" type="warning" :closable="false" show-icon
      title="当前页面不是 HTTPS，且不是 localhost 访问，禁止上传密钥。" />
    <p class="hint">密钥仅在当前账号的服务端内存保留 8 小时。清除后回退到部署默认配置。关闭对话框会清空已填写的密钥。</p>
    <p class="status">当前：{{ statusText }}</p>
    <el-form label-width="72px" @submit.prevent>
      <el-form-item label="服务">
        <el-select v-model="provider" placeholder="请选择服务" :disabled="busy || !providers.length" style="width: 100%">
          <el-option v-for="item in providers" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>
      <el-form-item label="模型">
        <el-input v-model="model" maxlength="100" show-word-limit placeholder="模型标识，最长 100 个字符" :disabled="busy" />
      </el-form-item>
      <el-form-item label="密钥">
        <el-input v-model="secret" type="password" show-password maxlength="4096" autocomplete="off"
          placeholder="必填，最长 4096 个字符" :disabled="busy || !canUpload" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="busy || !configured" @click="clear">清除配置</el-button>
      <el-button :disabled="busy" @click="visible = false">关闭</el-button>
      <el-button type="primary" :loading="busy" :disabled="!canSave" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { capabilities, clearProfile, getProfile, saveProfile, useAgent } from './agent'

const agent = useAgent()
const visible = ref(false)
const busy = ref(false)
const providers = ref<string[]>([])
const provider = ref('')
const model = ref('')
const secret = ref('')
const expiresAt = ref(0)
const savedProvider = ref('')
const savedModel = ref('')
const canUpload = location.protocol === 'https:' || location.hostname === 'localhost'
const configured = computed(() => expiresAt.value > 0)
const statusText = computed(() => {
  if (!configured.value) return '未设置，使用部署默认配置'
  const until = new Date(expiresAt.value).toLocaleString()
  return [savedProvider.value, savedModel.value].filter(Boolean).join(' / ') + '，有效至 ' + until
})
const canSave = computed(() => canUpload && !busy.value && providers.value.includes(provider.value)
  && !!model.value.trim() && model.value.trim().length <= 100 && !!secret.value && secret.value.length <= 4096)

function wipeSecret() {
  secret.value = ''
}
function reset() {
  wipeSecret()
  providers.value = []
  provider.value = ''
  model.value = ''
  expiresAt.value = 0
  savedProvider.value = ''
  savedModel.value = ''
  busy.value = false
}
async function refreshFeatures() {
  if (!agent) return
  agent.features.value = await capabilities()
}
async function load() {
  const profile = await getProfile()
  providers.value = profile.providers || []
  savedProvider.value = profile.provider || ''
  savedModel.value = profile.model || ''
  provider.value = providers.value.includes(profile.provider) ? profile.provider : ''
  model.value = profile.model || ''
  expiresAt.value = profile.expiresAt || 0
}
async function open() {
  visible.value = true
  wipeSecret()
  busy.value = true
  try {
    await load()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '读取个人模型失败')
  } finally {
    busy.value = false
  }
}
async function save() {
  if (!canSave.value) return
  if (!canUpload) {
    ElMessage.warning('当前页面不是 HTTPS，且不是 localhost 访问，禁止上传密钥')
    return
  }
  const nextProvider = provider.value
  const nextModel = model.value.trim()
  const nextKey = secret.value
  wipeSecret()
  busy.value = true
  try {
    await saveProfile(nextProvider, nextModel, nextKey)
    await refreshFeatures()
    await load()
    ElMessage.success('个人模型已保存，将在 8 小时后失效')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    busy.value = false
  }
}
async function clear() {
  busy.value = true
  try {
    await clearProfile()
    wipeSecret()
    await refreshFeatures()
    await load()
    ElMessage.success('已清除个人模型，回退到部署默认配置')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '清除失败')
  } finally {
    busy.value = false
  }
}
</script>
<style scoped>
.hint, .status { margin: 0 0 12px; color: var(--el-text-color-regular); line-height: 1.6; }
.status { color: var(--el-text-color-secondary); }
.el-alert { margin-bottom: 12px; }
</style>
