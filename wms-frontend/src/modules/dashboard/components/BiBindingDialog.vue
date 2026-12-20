<template>
  <el-dialog v-model="visible" :title="sysText('绑定 SQL 数据源')" width="min(540px, 94vw)" append-to-body>
    <el-form label-width="116px" v-if="chart">
      <el-form-item :label="sysText('数据源')">
        <el-select v-model="id" filterable @change="load">
          <el-option v-for="s in sources" :key="s.id" :label="s.name + ' · ' + s.sourceCode" :value="s.id!" :disabled="!s.enabled" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="chart.type !== 'number'" :label="chart.type === 'pie' ? sysText('分类字段') : sysText('X 轴字段')">
        <el-select v-model="label" :loading="loading">
          <el-option v-for="f in fields" :key="f.name" :label="f.name" :value="f.name" />
        </el-select>
      </el-form-item>
      <el-form-item :label="chart.type === 'number' || chart.type === 'pie' ? sysText('数值字段') : sysText('Y 轴字段')">
        <el-select v-model="value" :loading="loading">
          <el-option v-for="f in fields.filter(col => col.numeric)" :key="f.name" :label="f.name" :value="f.name" />
        </el-select>
      </el-form-item>
      <el-form-item :label="sysText('单位')"><el-input v-model.trim="unit" maxlength="12" :placeholder="sysText('可选，例如 件、次、%')" /></el-form-item>
      <el-alert v-if="error" type="error" :title="error" :closable="false" />
      <el-alert v-else-if="data" type="info" :closable="false"
        :title="sysText('每 {0} 秒刷新。', data.refreshInterval) + (chart.type === 'number' ? sysText('数字卡片取第一行，请在 SQL 中完成汇总。') : sysText('按 SQL 查询顺序展示，最多 500 行。'))" />
    </el-form>
    <template #footer>
      <el-button icon="Close" @click="visible = false">{{ sysText('取消') }}</el-button>
      <el-button icon="Check" type="primary" :disabled="!data || !value || (chart?.type !== 'number' && !label)" @click="bind">{{ sysText('应用映射') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { inlineFailure } from '@/utils/requestError'
import { computed, ref, shallowRef } from 'vue'
import { biSourceApi, type BiData, type BiSource } from '../api/biSource'
import type { ChartConfig } from '../types/dashboard-config'

const chart = shallowRef<ChartConfig>()
const sources = ref<BiSource[]>([])
const data = shallowRef<BiData>()
const fields = computed(() => data.value?.fields || [])
const id = ref('')
const label = ref('')
const value = ref('')
const unit = ref('')
const error = ref('')
const visible = ref(false)
const loading = ref(false)
let generation = 0
async function show(row: ChartConfig) {
  sources.value = await biSourceApi.list()
  chart.value = row
  unit.value = row.option.unit || ''
  id.value = row.dataSourceId || sources.value.find(s => s.enabled)?.id || ''
  visible.value = true
  await load()
}
async function load() {
  const current = ++generation
  data.value = undefined
  error.value = ''
  label.value = value.value = ''
  const selected = sources.value.find(s => s.id === id.value)
  if (!selected?.enabled) {
    error.value = '请选择启用的数据源，或先在数据源管理中新增'
    return
  }
  loading.value = true
  try {
    const result = await biSourceApi.data(id.value)
    if (generation !== current) return
    data.value = result
    const old = chart.value?.dataSourceId === id.value ? chart.value.option : {}
    const numbers = fields.value.filter(f => f.numeric)
    value.value = numbers.find(f => f.name === old.valueField)?.name || numbers[0]?.name || ''
    label.value = fields.value.find(f => f.name === old.labelField)?.name
      || fields.value.find(f => f.name !== value.value)?.name || ''
    if (!value.value) error.value = '查询结果缺少数值列，请在 SQL 中转换为数值类型'
  } catch (e: any) {
    if (generation === current) error.value = inlineFailure(e)
  } finally { if (generation === current) loading.value = false }
}
function bind() {
  if (!chart.value || !data.value) return
  chart.value.dataSourceId = id.value
  chart.value.option = { labelField: label.value, valueField: value.value, unit: unit.value,
    sourceName: sources.value.find(s => s.id === id.value)?.name }
  visible.value = false
}
defineExpose({ show })
</script>
