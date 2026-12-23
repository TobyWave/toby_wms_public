<template>
  <el-dialog v-model="visible" append-to-body title="AI 助手 · 当前账号" width="min(640px, 94vw)"
    @closed="emit('close')">
    <el-alert v-if="failed" type="warning" :closable="false" show-icon
      title="无法读取助手状态，请检查后端版本和连接。下方显示上次读取的状态。" />
    <div v-loading="loading" class="features">
      <section v-for="item in items" :key="item.title">
        <div class="heading">
          <strong>{{ item.title }}</strong>
          <el-tag size="small" :type="item.enabled ? 'success' : 'info'">
            {{ item.enabled ? '已启用' : '未启用或未授权' }}
          </el-tag>
        </div>
        <p>{{ item.enabled ? item.usage : item.setup }}</p>
      </section>
    </div>
    <p class="note">管理员可在「系统管理 → AI 模型管理」设置共享模型和授权。保存后点击“重新检查”即可刷新状态。</p>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button type="primary" :loading="loading" @click="refresh">重新检查</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { capabilities, useAgent } from './agent'

const agent = useAgent()
const emit = defineEmits<{ close: [] }>()
const visible = ref(true)
const failed = ref(false)
const loading = ref(false)
const items = computed(() => {
  const state = agent?.features.value
  return [
    {
      title: '配置助手', enabled: state?.designer,
      usage: '在 SQL 下方点击“配置助手”，生成查询或预览列和颜色规则。',
      setup: state?.personal
        ? '请先点击“个人模型”并保存模型和密钥。'
        : '请管理员启用配置助手，并授权当前登录名或角色。使用时还需要菜单管理权限。'
    },
    {
      title: '个人模型', enabled: state?.personal,
      usage: '在 SQL 下方点击“个人模型”，选择服务并填写模型名称和密钥。个人配置有效期为 8 小时。',
      setup: '请管理员为当前账号授权配置助手，并在后端设置 AGENT_DESIGNER_PROVIDERS。示例格式为 team=https://model.example/v1/chat/completions，请替换为已批准的服务地址。'
    },
    {
      title: '业务副驾驶', enabled: state?.copilot,
      usage: '点击顶部搜索旁的对话图标。简单列表还需在“自然语言筛选”中选择字段并发布，才能使用筛选模式。',
      setup: '请管理员启用业务副驾驶，并授权当前登录名或角色。启用后顶部搜索旁会出现对话图标。'
    }
  ]
})

async function refresh() {
  if (!agent || loading.value) return
  loading.value = true
  try {
    agent.features.value = await capabilities()
    failed.value = false
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(refresh)
</script>

<style scoped>
.features { display: grid; gap: 12px; margin-top: 8px; }
section { padding: 14px; background: var(--el-fill-color-light); border-radius: 8px; }
.heading { display: flex; gap: 12px; align-items: center; color: var(--el-text-color-primary); }
p { margin: 8px 0 0; line-height: 1.65; overflow-wrap: anywhere; }
.note { font-size: 13px; color: var(--el-text-color-secondary); margin-top: 14px; }
</style>
