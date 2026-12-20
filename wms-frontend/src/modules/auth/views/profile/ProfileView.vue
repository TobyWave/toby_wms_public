<script setup lang="ts">
import { showFailure } from '@/utils/requestError'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, UploadUserFile, UploadProps } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { authApi, type ProfileUpdateParams } from '@/modules/auth/api/auth'
import { uploadAvatar } from '@/api/upload'
import { useAuthedSrc } from '@/utils/authedMedia'

const userStore = useUserStore()
const profileFormRef = ref<FormInstance>()

const profileForm = reactive<ProfileUpdateParams>({
  nickname: '',
  email: '',
  phone: '',
  avatar: ''
})
const avatarSrc = useAuthedSrc(computed(() => profileForm.avatar))

const fileList = ref<UploadUserFile[]>([])

// 上传相关状态
const uploading = ref(false)
const uploadProgress = ref(0)

const profileFormRules: FormRules = {
  nickname: [
    { max: 30, message: '昵称长度不能超过30个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号格式', trigger: 'blur' }
  ]
}

// 获取用户信息
const getUserInfo = async () => {
  try {
    const userInfo = await authApi.getUserInfo()
    Object.assign(profileForm, {
      nickname: userInfo.nickname || '',
      email: userInfo.email || '',
      phone: userInfo.phone || '',
      avatar: userInfo.avatar || ''
    })
    if (userInfo.avatar) {
      fileList.value = [{
        name: 'avatar',
        url: userInfo.avatar
      }]
    }
  } catch (error) {
    showFailure(error, '获取用户信息失败')
  }
}

// 保存个人信息
const handleSave = async () => {
  if (!profileFormRef.value) return
  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const userInfo = await authApi.updateProfile(profileForm)
        // 更新store中的用户信息
        userStore.setUserInfo(userInfo)
        ElMessage.success('保存成功')
      } catch (error: any) {
        showFailure(error, '保存失败')
      }
    }
  })
}

// 头像上传
const handleAvatarChange: UploadProps['onChange'] = async (uploadFile) => {
  if (!uploadFile.raw) return

  // 验证文件类型
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
  if (!allowedTypes.includes(uploadFile.raw.type)) {
    ElMessage.error('只支持 JPG、PNG、GIF、WEBP 格式的图片')
    return
  }

  // 验证文件大小（5MB）
  const maxSize = 5 * 1024 * 1024
  if (uploadFile.raw.size > maxSize) {
    ElMessage.error('图片大小不能超过 5MB')
    return
  }

  // 本地预览
  profileForm.avatar = URL.createObjectURL(uploadFile.raw)
  fileList.value = [uploadFile]

  // 自动上传到服务器
  uploading.value = true
  uploadProgress.value = 0

  try {
    const avatarUrl = await uploadAvatar(uploadFile.raw, (percent) => {
      uploadProgress.value = percent
    })

    // 上传成功，更新表单中的URL
    profileForm.avatar = avatarUrl

    // 保存到后端
    const userInfo = await authApi.updateProfile({ avatar: avatarUrl })

    // 更新store中的用户信息
    userStore.setUserInfo(userInfo)

    ElMessage.success('头像上传成功')
  } catch (error: any) {
    showFailure(error, '头像上传失败')
    // 上传失败，恢复原头像
    const userInfo = await authApi.getUserInfo()
    profileForm.avatar = userInfo.avatar || ''
    if (userInfo.avatar) {
      fileList.value = [{
        name: 'avatar',
        url: userInfo.avatar
      }]
    } else {
      fileList.value = []
    }
  } finally {
    uploading.value = false
    uploadProgress.value = 0
  }
}

onMounted(() => {
  getUserInfo()
})
</script>

<template>
  <div class="profile-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span class="title">个人信息</span>
        </div>
      </template>

      <div class="profile-content">
        <!-- 头像区域 -->
        <div class="avatar-section">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :auto-upload="false"
            :on-change="handleAvatarChange"
            :disabled="uploading"
          >
            <div v-if="uploading" class="avatar-uploading">
              <el-progress type="circle" :percentage="uploadProgress" :width="120" />
            </div>
            <el-avatar v-else-if="avatarSrc" :size="120" :src="avatarSrc" />
            <el-avatar v-else :size="120">
              <el-icon :size="60"><UserFilled /></el-icon>
            </el-avatar>
            <div class="avatar-tip">
              {{ uploading ? `上传中 ${uploadProgress}%` : '点击上传头像' }}
            </div>
          </el-upload>
        </div>

        <!-- 表单区域 -->
        <div class="form-section">
          <el-form
            ref="profileFormRef"
            :model="profileForm"
            :rules="profileFormRules"
            label-width="80px"
            class="profile-form"
          >
            <el-form-item label="用户名">
              <el-input v-model="userStore.username" disabled />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button icon="Check" type="primary" @click="handleSave">保存</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped lang="scss">
.profile-container {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;

  .card-header {
    .title {
      font-size: 16px;
      font-weight: 600;
    }
  }

  .profile-content {
    display: flex;
    gap: 40px;

    .avatar-section {
      flex-shrink: 0;
      text-align: center;

      .avatar-uploader {
        cursor: pointer;

        .avatar-uploading {
          width: 120px;
          height: 120px;
          display: flex;
          align-items: center;
          justify-content: center;
        }

        .avatar-tip {
          margin-top: 10px;
          font-size: 12px;
          color: #909399;
        }
      }
    }

    .form-section {
      flex: 1;
      min-width: 0;

      .profile-form {
        max-width: 400px;
      }
    }
  }
}
</style>
