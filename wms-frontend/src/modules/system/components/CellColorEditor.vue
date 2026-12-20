<template>
  <el-button icon="Setting" link type="primary" size="small" @click="open">
    {{ column.colorRules?.length ? sysText('{0} 条规则', column.colorRules.length) : sysText('设置') }}
  </el-button>
  <el-dialog v-model="visible" append-to-body width="min(980px, 94vw)"
    :title="sysText('条件颜色') + ' · ' + (column.columnName || column.field)">
    <p>{{ sysText('从上到下匹配，首条命中的规则生效。等于和不等于按原始文本比较，大小关系按数值比较，空值跳过。') }}</p>
    <p>{{ sysText('多列命中整行规则时，以列配置顺序为准。当前列颜色优先于整行颜色。') }}</p>
    <div v-for="(rule, index) in draft" :key="index" class="condition">
      <el-select v-model="rule.field" :placeholder="sysText('判断字段')" filterable>
        <el-option v-for="col in columns" :key="col.field" :label="col.columnName || col.field" :value="col.field" />
      </el-select>
      <el-select v-model="rule.operator">
        <el-option v-for="(label, op) in operators" :key="op" :label="sysText(label)" :value="op" />
      </el-select>
      <el-select v-model="rule.valueType" @change="rule.value = ''">
        <el-option :label="sysText('固定值')" value="literal" />
        <el-option :label="sysText('字段')" value="field" />
      </el-select>
      <el-select v-if="rule.valueType === 'field'" v-model="rule.value" :placeholder="sysText('比较字段')" filterable>
        <el-option v-for="col in columns" :key="col.field" :label="col.columnName || col.field" :value="col.field" />
      </el-select>
      <el-input v-else v-model="rule.value" :placeholder="sysText('比较值')" />
      <el-color-picker v-model="rule.color" :predefine="palette" color-format="hex" />
      <el-radio-group v-model="rule.scope" :aria-label="sysText('着色范围')" size="small">
        <el-radio-button value="column">{{ sysText('当前列') }}</el-radio-button>
        <el-radio-button value="row">{{ sysText('当前行') }}</el-radio-button>
      </el-radio-group>
      <el-button icon="Top" link type="primary" :disabled="!index" @click="draft.splice(index - 1, 0, ...draft.splice(index, 1))">{{ sysText('上移') }}</el-button>
      <el-button icon="Delete" link type="danger" @click="draft.splice(index, 1)">{{ sysText('删除') }}</el-button>
    </div>
    <el-button icon="Plus" type="primary" plain @click="add">{{ sysText('添加规则') }}</el-button>
    <template #footer>
      <el-button icon="Close" @click="visible = false">{{ sysText('取消') }}</el-button>
      <el-button icon="Check" type="primary" @click="save">{{ sysText('确定') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { CellColorRule, ColumnConfig } from '../api/menu'

const props = defineProps<{ column: ColumnConfig, columns: ColumnConfig[] }>()
const visible = ref(false)
const draft = ref<CellColorRule[]>([])
const palette = ['#C62828', '#AC5100', '#167446', '#2259B0']
const operators = { eq: '等于', ne: '不等于', gt: '大于', ge: '大于等于', lt: '小于', le: '小于等于' }

function open() {
  draft.value = (props.column.colorRules || []).map(rule => ({ ...rule, scope: rule.scope || 'column' }))
  visible.value = true
}

function add() {
  draft.value.push({ field: props.column.field, operator: 'eq', valueType: 'literal', scope: 'column',
    value: '', color: palette[draft.value.length % palette.length] })
}

function save() {
  const fields = new Set(props.columns.map(col => col.field).filter(Boolean))
  for (const rule of draft.value) {
    if (!fields.has(rule.field) || !rule.color || !rule.value.trim() ||
        (rule.valueType === 'field' ? !fields.has(rule.value) :
          !['eq', 'ne'].includes(rule.operator) && !Number.isFinite(Number(rule.value)))) {
      ElMessage.warning(sysText('请检查判断字段、比较值和颜色，大小比较需填写数字或选择字段'))
      return
    }
  }
  props.column.colorRules = draft.value.length ? draft.value : undefined
  visible.value = false
}
</script>

<style scoped>
.condition {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 115px 105px minmax(0, 1fr) 36px auto auto auto;
  gap: 8px;
  align-items: center;
  margin-bottom: 12px;
}
.condition .el-button { margin: 0; }
@media (max-width: 960px) {
  .condition { grid-template-columns: repeat(4, minmax(0, 1fr)); }
}
@media (max-width: 600px) {
  .condition { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
