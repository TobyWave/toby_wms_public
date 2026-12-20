<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="500px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-loading="loading" class="user-role-dialog">
      <el-form label-width="80px">
        <el-form-item :label="sysText('用户')">
          <el-tag type="info" size="large">
            {{ userInfo?.username }} ({{ userInfo?.nickname || '-' }})
          </el-tag>
        </el-form-item>

        <el-divider />

        <el-form-item :label="sysText('角色列表')">
          <el-checkbox-group v-model="selectedRoleIds">
            <el-checkbox
              v-for="role in availableRoles"
              :key="role.id"
              :label="role.id"
              :disabled="role.status === 0"
            >
              {{ role.name }}
              <el-tag v-if="role.code" size="small" style="margin-left: 8px">{{ role.code }}</el-tag>
              <span v-if="role.description" style="color: #909399; margin-left: 8px">({{ role.description }})</span>
            </el-checkbox>
          </el-checkbox-group>

          <el-empty
            v-if="availableRoles.length === 0 && !loading"
            :description="sysText('暂无可用角色')"
            :image-size="100"
          />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button icon="Close" @click="handleClose" size="large">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSave" :loading="saving" size="large">
          {{ sysText('保存') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { roleApi, type Role } from '@/modules/system/api/role'
import { userApi } from '@/modules/system/api/user'

interface Props {
  modelValue: boolean
  userId: string
  userInfo?: {
    username: string
    nickname?: string
  }
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void
  (e: 'success'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const title = computed(() => sysText('分配角色'))
const loading = ref(false)
const saving = ref(false)
const availableRoles = ref<Role[]>([])
const selectedRoleIds = ref<string[]>([])

// 加载角色列表和用户角色
const loadData = async () => {
  loading.value = true
  try {
    // 1. 加载所有角色
    const result = await roleApi.getRoleList({ pageSize: 1000 }) as any
    availableRoles.value = result?.data?.records || result?.records || []

    // 2. 加载用户的角色ID列表
    const roleIds = await userApi.getUserRoleIds(props.userId)
    selectedRoleIds.value = roleIds?.data || roleIds || []
  } catch (error: any) {
    showFailure(error, sysText('加载数据失败'))
  } finally {
    loading.value = false
  }
}

// 保存
const handleSave = async () => {
  saving.value = true
  try {
    await userApi.assignRoles(props.userId, selectedRoleIds.value)
    ElMessage.success(sysText('保存成功'))
    emit('success')
    handleClose()
  } catch (error: any) {
    showFailure(error, sysText('保存失败'))
  } finally {
    saving.value = false
  }
}

const handleClose = () => {
  visible.value = false
  // 清空选中状态
  selectedRoleIds.value = []
}

// 监听对话框打开和 userId 变化
watch([() => props.modelValue, () => props.userId], ([newVisible, newUserId]) => {
  if (newVisible && newUserId) {
    loadData()
  }
}, { immediate: true })
</script>

<style scoped>
.user-role-dialog {
  min-height: 200px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
