<template>
  <el-dialog :model-value="true" :title="sysText('大屏设计器')" width="92%" top="4vh" append-to-body
    :close-on-click-modal="false" @close="emit('close')">
    <BiSourceManager ref="manager" @changed="revision++" />
    <BiBindingDialog ref="binding" />
    <el-button icon="Coin" @click="manager?.show()">{{ sysText('数据源管理') }}</el-button>
    <el-button icon="Plus" type="primary" @click="add">{{ sysText('添加图表') }}</el-button>
    <el-table :data="charts" max-height="280" :empty-text="sysText('添加图表后可以调整位置与尺寸')">
      <el-table-column :label="sysText('标题')" min-width="130">
        <template #default="{ row }"><el-input v-model="row.title" /></template>
      </el-table-column>
      <el-table-column :label="sysText('图表')" width="115">
        <template #default="{ row }">
          <el-select v-model="row.type" @change="changeType(row)">
            <el-option v-for="[key, label] in types" :key="key" :label="sysText(label)" :value="key" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('数据来源 / 指标')" min-width="210">
        <template #default="{ row }">
          <el-button icon="Coin" v-if="row.dataSourceId" link type="primary" @click="binding?.show(row)">
            {{ row.option.sourceName || sysText('SQL 数据源') }} · {{ row.option.valueField }}
          </el-button>
        </template>
      </el-table-column>
      <el-table-column :label="sysText('字段映射')" width="134">
        <template #default="{ row }">
          <el-button :icon="row.dataSourceId ? 'Edit' : 'Link'" link type="primary" @click="binding?.show(row)">{{ row.dataSourceId ? sysText('修改') : sysText('绑定 SQL') }}</el-button>
        </template>
      </el-table-column>
      <el-table-column v-for="field in dimensions" :key="field.key" :label="field.label" width="97">
        <template #default="{ row }">
          <el-input-number v-model="layout(row)[field.key]" :controls="false" :precision="0"
            :min="field.min" :max="field.max" style="width: 72px" />
        </template>
      </el-table-column>
      <el-table-column width="75"><template #default="{ $index }">
        <el-button icon="Delete" link type="danger" @click="remove($index)">{{ sysText('移除') }}</el-button>
      </template></el-table-column>
    </el-table>
    <p>{{ sysText('预览 · 每行 12 格，行列从 0 开始。应用后请保存首页配置。') }}</p>
    <div style="height: 40vh; overflow: auto">
      <DashboardViewer :key="revision" :chart-configs="charts" :layout-config="layouts" :theme-config="config.themeConfig" />
    </div>
    <template #footer>
      <el-button icon="Close" @click="emit('close')">{{ sysText('取消') }}</el-button>
      <el-button icon="Check" type="primary" @click="apply">{{ sysText('应用布局') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { validLayout } from '../biLayout'
import BiSourceManager from './BiSourceManager.vue'
import BiBindingDialog from './BiBindingDialog.vue'
import DashboardViewer from './DashboardViewer.vue'
import { ChartType, type ChartConfig, type DashboardConfig, type LayoutItem } from '../types/dashboard-config'

const revision = ref(0)
const manager = ref<InstanceType<typeof BiSourceManager>>()
const binding = ref<InstanceType<typeof BiBindingDialog>>()
const props = defineProps<{ config: Partial<DashboardConfig> }>()
const emit = defineEmits<{ close: []; apply: [value: Partial<DashboardConfig>] }>()
const charts = ref<ChartConfig[]>(JSON.parse(JSON.stringify(props.config.chartConfigs || [])))
const layouts = ref<LayoutItem[]>(JSON.parse(JSON.stringify(props.config.layoutConfig || [])))
const types = [['number', '数字'], ['bar', '柱状图'], ['line', '折线图'], ['pie', '饼图']]
const dimensions = [
  { key: 'x', label: sysText('列'), min: 0, max: 11 }, { key: 'y', label: sysText('行'), min: 0, max: 100 },
  { key: 'w', label: sysText('宽'), min: 1, max: 12 }, { key: 'h', label: sysText('高'), min: 1, max: 12 }
] as const
function changeType(row: ChartConfig) {
  if (row.type !== 'number' && !row.option.labelField) binding.value?.show(row)
}
function remove(index: number) {
  const [chart] = charts.value.splice(index, 1)
  layouts.value = layouts.value.filter(l => l.id !== chart.layoutId)
}
function layout(chart: ChartConfig) {
  return layouts.value.find(item => item.id === chart.layoutId)!
}
function position(id: string) {
  layouts.value.push({ id, x: 0, y: Math.max(0, ...layouts.value.map(l => l.y + l.h)), w: 6, h: 3 })
}
for (const chart of charts.value) {
  chart.option ||= {}
  chart.layoutId ||= chart.id
  if (!layout(chart)) position(chart.layoutId)
}
function add() {
  const id = 'chart-' + Date.now()
  position(id)
  charts.value.push({ id, layoutId: id, type: ChartType.NUMBER, title: '新图表', option: {} })
}
function apply() {
  if (charts.value.some(chart => !chart.dataSourceId)) return ElMessage.warning('请为每个图表绑定 SQL 数据源')
  const active = charts.value.map(layout)
  if (charts.value.some(c => c.dataSourceId && (!c.option.valueField || (c.type !== 'number' && !c.option.labelField)))) {
    return ElMessage.warning(sysText('请补全 SQL 图表的字段映射'))
  }
  if (!active.length || charts.value.some(c => !c.title.trim()) || !validLayout(active)) {
    return ElMessage.warning(sysText('请添加图表并检查标题、尺寸和图表重叠'))
  }
  emit('apply', { layoutConfig: active, chartConfigs: charts.value })
}
</script>
