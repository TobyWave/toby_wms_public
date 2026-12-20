<template>
  <div class="procedure-param-editor">
    <div class="param-header">
      <span>{{ sysText('参数列表') }}</span>
      <el-button icon="Plus" type="primary" size="small" @click="addParam">{{ sysText('添加参数') }}</el-button>
    </div>

    <div v-if="params.length === 0" class="empty-hint">
      {{ sysText('暂无参数配置，点击&quot;添加参数&quot;按钮添加') }}
    </div>

    <div v-for="(param, index) in params" :key="index" class="param-row">
      <div class="param-actions">
        <el-space>
          <el-button-group size="small">
            <el-button
              :disabled="index === 0"
              @click="moveUp(index)"
              :title="sysText('上移')"
            >
              <el-icon><Top /></el-icon>
            </el-button>
            <el-button
              :disabled="index === params.length - 1"
              @click="moveDown(index)"
              :title="sysText('下移')"
            >
              <el-icon><Bottom /></el-icon>
            </el-button>
          </el-button-group>
          <el-button type="danger" size="small" @click="removeParam(index)">
            <el-icon><Delete /></el-icon>
            {{ sysText('删除') }}
          </el-button>
        </el-space>
        <span class="param-index">{{ sysText('参数') }} {{ index + 1 }}</span>
      </div>

      <el-form :model="param" label-width="80px" size="small">
        <el-row :gutter="12">
          <el-col :span="5">
            <el-form-item :label="sysText('参数名')">
              <el-input v-model="param.name" :placeholder="sysText('如: p_user_id')" />
            </el-form-item>
          </el-col>

          <el-col :span="4">
            <el-form-item :label="sysText('参数类型')">
              <el-select v-model="param.type" :placeholder="sysText('选择类型')" style="width: 100%">
                <el-option :label="sysText('IN（输入）')" value="IN" />
                <el-option :label="sysText('OUT（输出）')" value="OUT" />
                <el-option :label="sysText('INOUT（输入输出）')" value="INOUT" />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="5">
            <el-form-item :label="sysText('数据类型')">
              <el-select v-model="param.dataType" :placeholder="sysText('选择类型')" style="width: 100%">
                <el-option label="VARCHAR" value="VARCHAR" />
                <el-option label="INT" value="INT" />
                <el-option label="BIGINT" value="BIGINT" />
                <el-option label="DECIMAL" value="DECIMAL" />
                <el-option label="DATE" value="DATE" />
                <el-option label="DATETIME" value="DATETIME" />
                <el-option label="BOOLEAN" value="BOOLEAN" />
                <el-option label="TIME" value="TIME" />
                <el-option label="FLOAT" value="FLOAT" />
                <el-option label="DOUBLE" value="DOUBLE" />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="4">
            <el-form-item :label="sysText('长度')">
              <el-input-number v-model="param.length" :min="1" :max="65535" :placeholder="sysText('可选')" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>

          <el-col :span="6">
            <el-form-item
              :label="sysText('参数值')"
              v-if="param.type === 'IN' || param.type === 'INOUT'"
            >
              <el-input v-model="param.value" :placeholder="sysText('如: #{id}')">
                <template #prepend>
                  <el-select v-model="valueMode[index]" style="width: 80px">
                    <el-option :label="sysText('占位符')" value="placeholder" />
                    <el-option :label="sysText('固定值')" value="fixed" />
                  </el-select>
                </template>
              </el-input>
              <div class="form-tip">
                {{ sysText('占位符格式: #{字段名}') }}
              </div>
            </el-form-item>

            <el-form-item
              :label="sysText('返回字段')"
              v-if="param.type === 'OUT' || param.type === 'INOUT'"
            >
              <el-input
                v-model="param.outField"
                :placeholder="sysText('留空则使用参数名')"
              />
              <div class="form-tip">
                {{ sysText('OUT参数返回到结果中的字段名') }}
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <div class="json-preview">
      <div class="preview-header">{{ sysText('JSON预览') }}</div>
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
import { sysText } from '@/locales/systemText'
import { ref, computed, watch } from 'vue'
import { Top, Bottom, Delete } from '@element-plus/icons-vue'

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
    // 根据参数类型动态过滤字段
    const cleanedParams = newParams
      .filter(p => p.name)
      .map(p => {
        const cleaned: any = {
          name: p.name,
          type: p.type || 'IN',
          dataType: p.dataType || 'VARCHAR'
        }

        // IN 和 INOUT 类型需要 value 字段
        if (p.type === 'IN' || p.type === 'INOUT') {
          cleaned.value = p.value !== undefined ? p.value : ''
        }

        // OUT 和 INOUT 类型需要 outField 字段
        if (p.type === 'OUT' || p.type === 'INOUT') {
          cleaned.outField = p.outField !== undefined ? p.outField : ''
        }

        // 保留其他有值的字段
        if (p.length !== undefined) {
          cleaned.length = p.length
        }
        if (p.scale !== undefined) {
          cleaned.scale = p.scale
        }

        return cleaned
      })

    emit('update:modelValue', JSON.stringify(cleanedParams, null, 2))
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

/**
 * 上移参数
 */
function moveUp(index: number) {
  if (index === 0) return
  const temp = params.value[index - 1]
  params.value[index - 1] = params.value[index]
  params.value[index] = temp
}

/**
 * 下移参数
 */
function moveDown(index: number) {
  if (index === params.value.length - 1) return
  const temp = params.value[index + 1]
  params.value[index + 1] = params.value[index]
  params.value[index] = temp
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
