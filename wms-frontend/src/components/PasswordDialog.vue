<script setup lang="ts">
import { showFailure } from '@/utils/requestError'
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { authApi, type PasswordChangeParams } from '@/modules/auth/api/auth'
import { useUserStore } from '@/store/modules/user'
import { useI18n } from '@/locales'

const emit = defineEmits<{
  close: []
}>()

const { t } = useI18n()

const dialogVisible = ref(true)
const passwordFormRef = ref<FormInstance>()

const passwordForm = reactive<PasswordChangeParams>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const passwordFormRules = computed<FormRules>(() => ({
  oldPassword: [
    { required: true, message: t('password.oldPasswordRequired'), trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: t('password.newPasswordRequired'), trigger: 'blur' },
    { min: 6, max: 20, message: t('password.newPasswordLength'), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('password.confirmPasswordRequired'), trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error(t('password.passwordMismatch')))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}))

const handleClose = () => {
  emit('close')
}

const handleSubmit = async () => {
  if (!passwordFormRef.value) return
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        await authApi.changePassword({
          oldPassword: passwordForm.oldPassword,
          newPassword: passwordForm.newPassword,
          confirmPassword: passwordForm.confirmPassword
        })
        ElMessage.success(t('password.changeSuccess'))
        emit('close')
        const userStore = useUserStore()
        const generation = Number(userStore.authGeneration || 0)
        const token = userStore.token || ''
        setTimeout(() => {
          if (Number(userStore.authGeneration || 0) !== generation || (userStore.token || '') !== token) return
          window.location.href = '/login'
        }, 1500)
      } catch (error: any) {
        showFailure(error, t('password.changeFailed'))
      }
    }
  })
}
</script>

<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('password.changePassword')"
    width="500px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form
      ref="passwordFormRef"
      :model="passwordForm"
      :rules="passwordFormRules"
      label-width="100px"
    >
      <el-form-item :label="t('password.oldPassword')" prop="oldPassword">
        <el-input
          v-model="passwordForm.oldPassword"
          type="password"
          :placeholder="t('password.oldPasswordPlaceholder')"
          show-password
        />
      </el-form-item>
      <el-form-item :label="t('password.newPassword')" prop="newPassword">
        <el-input
          v-model="passwordForm.newPassword"
          type="password"
          :placeholder="t('password.newPasswordPlaceholder')"
          show-password
        />
      </el-form-item>
      <el-form-item :label="t('password.confirmPassword')" prop="confirmPassword">
        <el-input
          v-model="passwordForm.confirmPassword"
          type="password"
          :placeholder="t('password.confirmPasswordPlaceholder')"
          show-password
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button icon="Close" @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button icon="Check" type="primary" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>
