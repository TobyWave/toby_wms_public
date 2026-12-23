<template>
  <div class="model-management">
    <el-card shadow="never" class="panel">
      <template #header>
        <div class="header">
          <div>
            <strong>AI 模型管理</strong>
            <p>分别维护配置助手与业务副驾驶。保存后立即生效，密钥只提交不回显。</p>
          </div>
          <el-tag size="small" :type="current.loaded && current.enabled ? 'success' : 'info'">
            {{ current.loaded ? (current.enabled ? '已启用' : '未启用') : '未加载' }}
          </el-tag>
        </div>
      </template>

      <el-tabs :model-value="mode" class="mode-tabs" @tab-change="switchMode">
        <el-tab-pane label="配置助手" name="designer" />
        <el-tab-pane label="业务副驾驶" name="copilot" />
      </el-tabs>

      <el-alert v-if="current.loadError" type="error" :closable="false" show-icon
        :title="current.loadError + '。加载失败时不能覆盖保存，请重新加载。'" />
      <el-alert v-if="!secure" type="warning" :closable="false" show-icon
        title="当前页面不是 HTTPS，且不是 localhost 或回环地址，请使用 HTTPS 或 localhost 访问后再保存、拉取模型或测试连接。" />
      <el-alert v-if="mode === 'designer'" type="info" :closable="false" show-icon
        title="配置助手仍需菜单管理权限。账号或角色授权不能替代该权限。" />
      <el-alert v-if="allAccounts" type="warning" :closable="false" show-icon
        :title="mode === 'designer' ? '登录名包含 *，将授权全部已登录账号。配置助手仍需菜单管理权限。' : '登录名包含 *，将授权全部已登录账号。'" />
      <el-alert v-if="reuseBlocked && current.hasKey" type="warning" :closable="false" show-icon
        title="已切换云端/本地或修改接口地址，不会复用原密钥。请重新填写密钥，留空将清除旧密钥。" />

      <div v-loading="current.loading" class="body">
        <div class="meta">
          <span>来源：{{ current.source === 'file' ? '已保存配置' : '环境变量' }}</span>
          <span>密钥：{{ keyStatus }}</span>
        </div>

        <el-form class="form" label-width="108px" @submit.prevent>
          <el-form-item label="启用">
            <el-switch :model-value="current.enabled" :disabled="formLocked" @update:model-value="set('enabled', !!$event)" />
          </el-form-item>
          <el-form-item label="类型">
            <el-radio-group :model-value="current.kind" :disabled="formLocked" @update:model-value="set('kind', $event === 'local' ? 'local' : 'cloud')">
              <el-radio-button value="cloud">云端</el-radio-button>
              <el-radio-button value="local">本地</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="接口地址">
            <el-input :model-value="current.url" :disabled="formLocked" maxlength="500"
              placeholder="完整 Chat Completions 地址，例如 https://model.example/v1/chat/completions"
              @update:model-value="set('url', String($event || ''))" />
            <small>{{ current.kind === 'local' ? '从后端服务器访问，请填写 localhost 或内网 IP，支持 HTTP 和 HTTPS。' : '请填写公网 HTTPS 地址，密钥请单独填写。' }}</small>
          </el-form-item>
          <el-form-item label="模型">
            <div class="model-row">
              <el-select :model-value="current.model" filterable allow-create default-first-option
                :disabled="formLocked" placeholder="可拉取后选择，也可直接填写模型标识"
                @update:model-value="set('model', String($event || ''))">
                <el-option v-for="item in modelOptions" :key="item" :label="item" :value="item" />
              </el-select>
              <el-button :loading="current.fetching" :disabled="!canProbe" @click="fetchModels">拉取模型</el-button>
            </div>
          </el-form-item>
          <el-form-item label="密钥">
            <template v-if="current.editingKey">
              <el-input :key="mode" :model-value="current.key" type="password" show-password maxlength="4096"
                autocomplete="new-password" :disabled="formLocked || !secure" :placeholder="keyPlaceholder"
                @update:model-value="set('key', String($event || ''))" />
              <el-button link :disabled="formLocked" @click="set('editingKey', false)">取消输入</el-button>
            </template>
            <template v-else>
              <span v-if="current.hasKey && !reuseBlocked && !current.clearKey">使用已保存密钥</span>
              <el-button link type="primary" :disabled="formLocked || current.clearKey || !secure"
                @click="set('editingKey', true)">
                {{ current.hasKey && !reuseBlocked ? '更换密钥' : '填写密钥' }}
              </el-button>
            </template>
          </el-form-item>
          <el-form-item label="清除密钥">
            <el-checkbox :model-value="current.clearKey" :disabled="formLocked || !current.hasKey || reuseBlocked"
              @update:model-value="set('clearKey', !!$event)">清除已保存密钥</el-checkbox>
          </el-form-item>
          <el-form-item label="登录名">
            <el-select :model-value="current.users" multiple filterable allow-create default-first-option
              :disabled="formLocked" placeholder="输入登录名后回车，可多选"
              @update:model-value="set('users', asCodes($event))">
              <el-option v-for="item in userOptions" :key="item" :label="item === '*' ? '*（全部账号）' : item" :value="item" />
            </el-select>
          </el-form-item>
          <el-form-item label="角色编码">
            <el-select :model-value="current.roles" multiple filterable allow-create default-first-option
              :disabled="formLocked" placeholder="输入完整角色编码后回车，例如 ROLE_ADMIN，可多选"
              @update:model-value="set('roles', asCodes($event))">
              <el-option v-for="item in current.roles" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
        </el-form>

        <el-alert v-if="current.testResult" type="success" :closable="false" show-icon :title="current.testResult" />

        <div class="actions">
          <el-button :disabled="current.loading || current.saving" @click="reload">重新加载</el-button>
          <el-button :loading="current.testing" :disabled="!canProbe" @click="runTest">测试连接</el-button>
          <el-button type="primary" :loading="current.saving" :disabled="!canSave" @click="save">保存</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  canSubmitSecrets,
  createModelAdminSession,
  endpointChanged,
  hasAllAccounts,
  type AdminTab
} from './modelAdmin'

const session = createModelAdminSession()
const mode = computed(() => session.active.value)
const current = computed(() => session.tab(mode.value))
const secure = computed(() => canSubmitSecrets())
const formLocked = computed(() => current.value.loading || current.value.saving || !!current.value.loadError || !current.value.loaded)
const canSave = computed(() => session.canSave(mode.value) && secure.value && !current.value.fetching && !current.value.testing)
const canProbe = computed(() => current.value.loaded && !current.value.loadError && !formLocked.value && secure.value
  && !!current.value.url.trim() && !current.value.fetching && !current.value.testing)
const reuseBlocked = computed(() => {
  if (!current.value.loaded) return false
  return endpointChanged(current.value, { kind: current.value.boundKind, url: current.value.boundUrl })
})
const allAccounts = computed(() => hasAllAccounts(current.value.users))
const keyStatus = computed(() => {
  if (current.value.editingKey && current.value.key) return '将使用新输入的密钥，尚未保存'
  if (reuseBlocked.value) return current.value.hasKey ? '原密钥保留但不会用于新地址' : '未保存'
  if (current.value.clearKey) return '保存后清除'
  return current.value.hasKey ? '已保存，页面不回显' : '未保存'
})
const keyPlaceholder = computed(() => {
  if (!secure.value) return '当前环境禁止填写密钥'
  if (reuseBlocked.value) return '地址或类型已变更，请重新填写密钥'
  return current.value.hasKey ? '留空则保留已保存密钥' : '可选，按服务要求填写'
})
const modelOptions = computed(() => unique([current.value.model, ...current.value.models]))
const userOptions = computed(() => unique(['*', ...current.value.users]))

function unique(values: string[]) {
  return [...new Set(values.map(item => item.trim()).filter(Boolean))]
}
function asCodes(value: unknown) {
  return Array.isArray(value) ? value.map(item => String(item)) : []
}
function set<K extends keyof AdminTab>(key: K, value: AdminTab[K]) {
  session.patch(mode.value, { [key]: value } as Partial<AdminTab>)
}
function switchMode(name: string | number) {
  session.active.value = name === 'copilot' ? 'copilot' : 'designer'
}
async function reload() {
  await session.load(mode.value, true)
  if (session.tab(mode.value).loadError) ElMessage.error(session.tab(mode.value).loadError)
}
async function fetchModels() {
  try {
    const models = await session.fetchModels(mode.value)
    if (models && !models.length) ElMessage.info('未返回可用模型，可继续手填')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '拉取模型失败')
  }
}
async function runTest() {
  try {
    const result = await session.test(mode.value)
    if (result) ElMessage.success('测试完成')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '测试失败')
  }
}
async function save() {
  try {
    await session.save(mode.value)
    ElMessage.success('已保存并立即生效')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  }
}

onMounted(() => { void session.loadAll() })
onBeforeUnmount(() => session.wipeSecrets())

defineExpose({ session, reload, save, fetchModels, runTest, switchMode })
</script>

<style scoped>
.model-management {
  height: 100%;
  overflow: auto;
  padding: 12px;
  box-sizing: border-box;
}
.panel { min-width: 0; }
.header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.header strong { color: var(--ink, #19354b); font-size: 16px; }
.header p, .meta { margin: 6px 0 0; color: var(--el-text-color-secondary); line-height: 1.6; }
.mode-tabs { margin-bottom: 8px; }
.el-alert { margin-bottom: 10px; }
.body { min-width: 0; }
.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin: 0 0 14px;
}
.form { max-width: 760px; }
.form :deep(.el-select) { width: 100%; }
.model-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
.model-row .el-select { flex: 1; min-width: 0; }
.actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
.actions .el-button + .el-button { margin-left: 0; }
@media (max-width: 720px) {
  .model-management { padding: 8px; }
  .header { flex-direction: column; }
  .form :deep(.el-form-item) { display: block; }
  .form :deep(.el-form-item__label) { width: auto !important; justify-content: flex-start; }
  .model-row { flex-direction: column; }
  .actions { justify-content: stretch; }
  .actions .el-button { flex: 1; }
}
</style>
