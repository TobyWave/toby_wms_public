<template>
  <aside class="copilot" aria-label="业务副驾驶">
    <header>✦ 业务副驾驶 <el-button text @click="emit('close')">收起</el-button></header>
    <small>{{ mode === 'filter' ? '筛选' : mode === 'action' ? '操作' : '只读' }} · {{ page }}</small>
    <p v-if="summary">打开时的摘要 · {{ summary }}</p>
    <el-radio-group v-if="target || actions" v-model="mode" size="small" :disabled="busy">
      <el-radio-button value="ask">问答</el-radio-button>
      <el-radio-button v-if="target" value="filter">筛选</el-radio-button>
      <el-radio-button v-if="actions" value="action">操作</el-radio-button>
    </el-radio-group>
    <template v-if="mode === 'ask'">
      <p v-if="!question">{{ askHint }}</p>
      <el-button v-if="question && askExamples.length" link @click="expanded = !expanded">{{ expanded ? '收起推荐问题' : '显示推荐问题' }}</el-button>
      <div v-if="askExamples.length && (!question || expanded)" class="examples">
        <span>推荐问题</span>
        <el-button v-for="item in askExamples" :key="item" size="small" :disabled="asking || viewing" @click="askExample(item)">{{ item }}</el-button>
      </div>
      <div class="reply" aria-live="polite">
        <template v-if="question">
          <b>{{ question }}</b>
          <template v-if="asking"><p>{{ askingHint }}</p></template>
          <template v-else-if="queryHit">
            <b>实际条件</b>
            <ul>
              <li v-for="(line, index) in queryHit.lines" :key="index">{{ line }}</li>
            </ul>
            <p v-if="!queryHit.lines.length">当前查询没有可展示的条件。</p>
            <p>全量匹配总数：{{ queryHit.total }}。按菜单权限和本次条件独立统计，不限当前分页，不叠加原筛选。</p>
            <p>将替换原条件。</p>
            <p v-if="askError">{{ askError }}</p>
          </template>
          <p v-else>{{ askError || answer }}</p>
        </template>
        <template v-else>输入问题后发送。确认前不会改写页面筛选。</template>
      </div>
      <el-input v-model="input" type="textarea" :rows="4" maxlength="2000" :disabled="asking" placeholder="输入问题，Ctrl + Enter 发送" @keydown.ctrl.enter.prevent="send" />
      <el-button type="primary" :disabled="!input.trim() || viewing" :loading="asking" @click="send">发送</el-button>
      <el-button v-if="queryHit" type="primary" :disabled="asking" :loading="viewing" @click="viewDetails">查看明细</el-button>
    </template>
    <ActionPreview v-else-if="mode === 'action' && actions" :actions="actions" />
    <template v-else-if="mode === 'filter' && target">
      <p>发送问题、菜单业务描述、授权字段定义和当天日期，不上传行数据。数字仅支持等值筛选。</p>
      <p v-if="target?.fields.length">授权字段：{{ target.fields.join('、') }}</p>
      <p v-else>当前没有可展示的授权字段定义。</p>
      <div v-if="target?.examples.length" class="examples">
        <span>推荐问题</span>
        <el-button v-for="item in target.examples" :key="item" size="small" :disabled="busy" @click="useExample(item)">{{ item }}</el-button>
      </div>
      <div class="reply" aria-live="polite">
        <template v-if="preview">
          <b>预览条件</b>
          <ul>
            <li v-for="(line, index) in preview.lines" :key="index">{{ line }}</li>
          </ul>
          <p v-if="!preview.lines.length">当前预览没有可回填的条件。</p>
          <p>将保留其他筛选，覆盖同名筛选。应用后查询全部符合记录并回到第一页。</p>
        </template>
        <template v-else-if="filterError">{{ filterError }}</template>
        <template v-else>输入筛选描述后生成预览。确认前不会改写查询条件，也不会发送行数据。</template>
        <p v-if="preview && filterError">{{ filterError }}</p>
      </div>
      <el-input v-model="filterInput" type="textarea" :rows="4" maxlength="2000" :disabled="busy" placeholder="描述筛选条件，Ctrl + Enter 生成预览" @keydown.ctrl.enter.prevent="propose" />
      <el-button :disabled="!filterInput.trim() || applying" :loading="proposing" @click="propose">生成预览</el-button>
      <el-button type="primary" :disabled="!preview || proposing" :loading="applying" @click="confirmApply">确认回填并查询</el-button>
    </template>
  </aside>
</template>
<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { generate } from './agent'
import type { ActionTarget } from './actionTarget'
import type { QueryTarget } from './queryAssistant'
import ActionPreview from './ActionPreview.vue'

type QueryHit = { lines: string[]; total: number; apply(): Promise<void> }
type CopilotTarget = QueryTarget
const expanded = ref(false)

const props = defineProps<{ page: string; initial: string; summary: string; target?: CopilotTarget; actions?: ActionTarget }>()
const emit = defineEmits<{ close: [] }>()
const mode = ref<'ask' | 'filter' | 'action'>('ask')
const input = ref(props.initial)
const asking = ref(false)
const viewing = ref(false)
const question = ref('')
const answer = ref('')
const askError = ref('')
const queryHit = ref<QueryHit | null>(null)
const filterInput = ref(props.initial)
const proposing = ref(false)
const applying = ref(false)
const preview = ref<{ lines: string[]; apply: () => Promise<void> } | null>(null)
const filterError = ref('')
const busy = computed(() => proposing.value || applying.value)
const askingHint = computed(() => !props.target?.query ? '正在分析…' : '正在查询…')
const askExamples = computed(() => {
  const seen = new Set<string>()
  const items: string[] = []
  for (const item of props.target?.examples ?? []) {
    if (!item || seen.has(item)) continue
    seen.add(item)
    items.push(item)
  }
  return items
})
const askHint = computed(() => props.target?.query
    ? '按菜单权限做真实查询，不上传行数据。模型可收到问题、授权字段及选项、业务描述和日期。普通问答附带页面名称和摘要。'
    : '可以询问当前页面或规则命中的含义。只发送页面名称、上方摘要和本次问题，不上传行数据，请勿填写敏感信息。')
let seq = 0
let askSeq = 0

function clearPreview() {
  seq += 1
  preview.value = null
  filterError.value = ''
}

function clearAsk() {
  askSeq += 1
  asking.value = false
  viewing.value = false
  question.value = ''
  answer.value = ''
  askError.value = ''
  queryHit.value = null
}

function staleAsk(token: number, target: CopilotTarget | undefined) {
  return token !== askSeq || mode.value !== 'ask' || props.target !== target || props.page !== pageAtAsk
}

let pageAtAsk = props.page

watch(mode, value => {
  if (value === 'filter' && !filterInput.value) filterInput.value = input.value
  clearPreview()
  askSeq += 1
  asking.value = false
  viewing.value = false
})
watch(() => props.target, target => {
  clearPreview()
  clearAsk()
  if (!target && mode.value === 'filter') mode.value = 'ask'
})
watch(() => props.page, () => {
  clearPreview()
  clearAsk()
})
watch(() => props.actions, actions => {
  if (!actions && mode.value === 'action') mode.value = 'ask'
})
watch(filterInput, () => {
  clearPreview()
})
onUnmounted(() => {
  seq += 1
  askSeq += 1
})

function useExample(text: string) {
  filterInput.value = text
}

async function askExample(text: string) {
  if (asking.value || viewing.value) return
  input.value = text
  await send()
}

async function send() {
  const prompt = input.value.trim()
  if (!prompt || asking.value || viewing.value) return
  const target = props.target
  const token = ++askSeq
  pageAtAsk = props.page
  asking.value = true
  expanded.value = false
  question.value = prompt
  input.value = ''
  answer.value = ''
  askError.value = ''
  queryHit.value = null
  try {
    if (target?.query) {
      try {
        const result = await target.query(prompt)
        if (staleAsk(token, target)) return
        if (result) {
          queryHit.value = result
          return
        }
      } catch (e) {
        if (staleAsk(token, target)) return
        askError.value = e instanceof Error ? e.message : '查询失败，请稍后重试'
        if (!input.value) input.value = prompt
        return
      }
    }
    const reply = await generate('ask', prompt, [props.page, props.summary].join('\n'))
    if (staleAsk(token, target)) return
    answer.value = reply
  } catch (e) {
    if (staleAsk(token, target)) return
    answer.value = e instanceof Error ? e.message : '暂时无法获取建议'
    if (!input.value) input.value = prompt
  } finally {
    if (token === askSeq) asking.value = false
  }
}

async function viewDetails() {
  const current = queryHit.value
  const target = props.target
  if (!current || mode.value !== 'ask' || viewing.value || asking.value) return
  const token = askSeq
  viewing.value = true
  askError.value = ''
  try {
    await current.apply()
    if (token !== askSeq || mode.value !== 'ask' || props.target !== target) return
  } catch (e) {
    if (token !== askSeq || mode.value !== 'ask' || props.target !== target) return
    askError.value = e instanceof Error ? e.message : '查看明细失败'
  } finally {
    if (token === askSeq) viewing.value = false
  }
}

async function propose() {
  const target = props.target
  const prompt = filterInput.value.trim()
  if (!target || mode.value !== 'filter' || !prompt || busy.value) return
  const token = ++seq
  proposing.value = true
  preview.value = null
  filterError.value = ''
  try {
    const result = await target.propose(prompt)
    if (token !== seq || mode.value !== 'filter' || !props.target) return
    preview.value = result
  } catch (e) {
    if (token !== seq || mode.value !== 'filter' || !props.target) return
    filterError.value = e instanceof Error ? e.message : '暂时无法生成筛选预览'
  } finally {
    proposing.value = false
  }
}

async function confirmApply() {
  const current = preview.value
  const target = props.target
  if (!current || !target || mode.value !== 'filter' || applying.value || proposing.value) return
  const token = seq
  applying.value = true
  filterError.value = ''
  try {
    await current.apply()
    if (token !== seq || mode.value !== 'filter' || !props.target) return
    preview.value = null
  } catch (e) {
    if (token !== seq || mode.value !== 'filter' || !props.target) return
    filterError.value = e instanceof Error ? e.message : '回填查询失败'
  } finally {
    applying.value = false
  }
}
</script>
<style scoped>
.copilot { display: flex; flex: 0 0 320px; flex-direction: column; gap: 14px; padding: 16px; border-left: 1px solid var(--el-border-color); background: var(--el-bg-color); font-size: 14px; overflow: auto; overflow-wrap: anywhere; }
header { display: flex; align-items: center; justify-content: space-between; font-weight: 600; color: var(--el-color-primary); }
.reply { flex: 1; min-height: 120px; overflow: auto; white-space: pre-wrap; line-height: 1.7; }
.examples { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.examples .el-button { white-space: normal; height: auto; overflow-wrap: anywhere; max-width: 100%; margin: 0; }
.examples span { color: var(--el-text-color-secondary); }
ul { margin: 8px 0 0; padding-left: 18px; }
p { background: var(--el-fill-color-light); padding: 12px; border-radius: 8px; white-space: pre-wrap; }
@media (max-width: 1000px) { .copilot { position: fixed; inset: 0 0 0 auto; width: min(340px, 100vw); z-index: 1900; } }
</style>
