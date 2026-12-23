<template>
  <div class="inline-add-bar">
    <div class="inline-add-bar__info">
      <span>{{ sysText('已添加 {0} 行', count) }}</span>
      <span class="inline-add-bar__hint">{{ sysText('（未填值的行保存时将自动跳过）') }}</span>
    </div>
    <div class="inline-add-bar__actions">
      <el-button icon="Plus" size="small" :disabled="saving" @click="emit('add')">{{ sysText('新增一行') }}</el-button>
      <el-button icon="Check" type="primary" size="small" :loading="saving" @click="emit('save')">
        {{ count > 1 ? sysText('保存全部（{0}）', filledCount) : sysText('保存') }}
      </el-button>
      <el-button icon="Close" size="small" :disabled="saving" @click="emit('cancel')">
        {{ count > 1 ? sysText('取消全部') : sysText('取消') }}
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'

defineProps<{ count: number; filledCount: number; saving?: boolean }>()
const emit = defineEmits<{ add: []; save: []; cancel: [] }>()
</script>

<style scoped>
.inline-add-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
  padding: 6px 8px;
  border: 1px solid #e2ebf2;
  background: #f7fafc;
}

.inline-add-bar__info {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  color: #3d4f61;
  font-size: 13px;
}

.inline-add-bar__hint {
  color: #7a8b9a;
  font-size: 12px;
}

.inline-add-bar__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
}

.inline-add-bar__actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
