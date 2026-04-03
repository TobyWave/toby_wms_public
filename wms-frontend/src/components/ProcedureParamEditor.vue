<template>
  <div class="procedure-param-editor">
    <div class="param-header">
      <span>参数列表</span>
      <el-button type="primary" size="small" @click="addParam">+ 添加参数</el-button>
    </div>

    <div v-if="params.length === 0" class="empty-hint">
      暂无参数配置，点击"添加参数"按钮添加
    </div>

    <div v-for="(param, index) in params" :key="index" class="param-row">
      <div class="param-actions">
        <el-button type="danger" size="small" text @click="removeParam(index)">删除</el-button>
        <span class="param-index">参数 {{ index + 1 }}</span>
      </div>

      <el-form :model="param" label-width="100px" size="small">
        <el-row :gutter="10">
          <el-col :span="6">
            <el-form-item label="参数名">
              <el-input v-model="param.name" placeholder="如: p_user_id" />
            </el-form-item>
          </el-col>

          <el-col :span="6">
            <el-form-item label="参数类型">
              <el-select v-model="param.type" placeholder="选择类型">
                <el-option label="IN（输入）" value="IN" />
                <el-option label="OUT（输出）" value="OUT" />
                <el-option label="INOUT（输入输出）" value="INOUT" />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="6">
            <el-form-item label="数据类型">
              <el-select v-model="param.dataType" placeholder="选择类型">
                <el-option label="VARCHAR" value="VARCHAR" />
                <el-option label="INT" value="INT" />
                <el-option label="BIGINT" value="BIGINT" />
                <el-option label="DECIMAL" value="DECIMAL" />
                <el-option label="DATE" value="DATE" />
                <el-option label="DATETIME" value="DATETIME" />
                <el-option label="BOOLEAN" value="BOOLEAN" />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="6">
            <el-form-item label="长度">
              <el-input-number v-model="param.length" :min="1" :max="65535" placeholder="可选" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="10">
          <el-col :span="12">
            <el-form-item
              label="参数值"
              v-if="param.type === 'IN' || param.type === 'INOUT'"
            >
              <el-input v-model="param.value" placeholder="如: #{id} 或直接值">
                <template #prepend>
                  <el-select v-model="valueMode[index]" style="width: 100px">
                    <el-option label="占位符" value="placeholder" />
                    <el-option label="固定值" value="fixed" />
                  </el-select>
                </template>
              </el-input>
              <div class="form-tip">
                占位符格式: #{字段名}，如 #{id}, #{name}
              </div>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item
              label="返回字段名"
              v-if="param.type === 'OUT' || param.type === 'INOUT'"
            >
              <el-input
                v-model="param.outField"
                placeholder="留空则使用参数名"
              />
              <div class="form-tip">
                OUT参数返回到结果中的字段名
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <div class="json-preview">
      <div class="preview-header">JSON预览</div>
      <el-input
        :model-value="jsonPreview"
        type="textarea"
        :rows="4"
        readonly
        class="json-textarea"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'

/**
 * 存储过程参数配置接口
 */
export interface ProcedureParamConfig {
  /** 参数名 */
  name?: string
  /** 参数类型: IN, OUT, INOUT */
  type?: string
  /** 数据类型: VARCHAR, INT, BIGINT, DATETIME 等 */
  dataType?: string
  /** 参数值（支持占位符 #{fieldName}） */
  value?: string
  /** 输出参数的返回字段名 */
  outField?: string
  /** 数据类型长度 */
  length?: number
  /** 小数位数 */
  scale?: number
}

interface Props {
  modelValue: string // JSON字符串
}

interface Emits {
  (e: 'update:modelValue', value: string): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 参数列表
const params = ref<ProcedureParamConfig[]>([])

// 参数值模式（占位符/固定值）
const valueMode = ref<Record<number, 'placeholder' | 'fixed'>>({})

// JSON预览
const jsonPreview = computed(() => {
  return JSON.stringify(params.value.filter(p => p.name), null, 2)
})

// 初始化：从JSON字符串解析参数
watch(
  () => props.modelValue,
  (newValue) => {
    if (newValue && params.value.length === 0) {
      try {
        const parsed = JSON.parse(newValue)
        if (Array.isArray(parsed)) {
          params.value = parsed
          // 初始化valueMode
          parsed.forEach((p, i) => {
            if (p.value?.startsWith('#')) {
              valueMode.value[i] = 'placeholder'
            } else {
              valueMode.value[i] = 'fixed'
            }
          })
        }
      } catch (e) {
        console.error('解析参数配置失败:', e)
      }
    }
  },
  { immediate: true }
)

// 监听参数变化，同步到父组件
watch(
  params,
  (newParams) => {
    emit('update:modelValue', JSON.stringify(newParams.filter(p => p.name), null, 2))
  },
  { deep: true }
)

/**
 * 添加新参数
 */
function addParam() {
  params.value.push({
    name: '',
    type: 'IN',
    dataType: 'VARCHAR',
    value: '',
    outField: '',
    length: undefined
  })
}

/**
 * 删除参数
 */
function removeParam(index: number) {
  params.value.splice(index, 1)
  delete valueMode.value[index]
}
</script>

<style scoped lang="scss">
.procedure-param-editor {
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  padding: 16px;
  background-color: var(--el-bg-color-page);

  .param-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    font-weight: 500;
  }

  .empty-hint {
    text-align: center;
    color: var(--el-text-color-secondary);
    padding: 32px 0;
    font-size: 14px;
  }

  .param-row {
    background-color: var(--el-bg-color);
    border: 1px solid var(--el-border-color);
    border-radius: 4px;
    padding: 12px;
    margin-bottom: 12px;

    .param-actions {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;
      padding-bottom: 8px;
      border-bottom: 1px dashed var(--el-border-color);

      .param-index {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }

    .form-tip {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      margin-top: 4px;
      line-height: 1.4;
    }
  }

  .json-preview {
    margin-top: 16px;

    .preview-header {
      font-size: 13px;
      color: var(--el-text-color-secondary);
      margin-bottom: 8px;
    }

    .json-textarea {
      font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
      font-size: 12px;
    }
  }
}
</style>
