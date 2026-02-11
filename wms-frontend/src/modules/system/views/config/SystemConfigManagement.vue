<template>
  <div class="system-config-management">
    <!-- 系统配置卡片 -->
    <el-card shadow="never" class="config-card">
      <template #header>
        <div class="card-header">
          <span>系统信息配置</span>
        </div>
      </template>

      <el-form :model="configForm" label-width="120px" class="config-form">
        <!-- Logo配置 -->
        <el-form-item label="系统Logo">
          <div class="logo-upload-container">
            <el-upload
              class="logo-uploader"
              :show-file-list="false"
              :before-upload="beforeLogoUpload"
              :http-request="handleLogoUpload"
              accept="image/*"
            >
              <img v-if="configForm.logo" :src="configForm.logo" class="logo-preview" />
              <el-icon v-else class="logo-uploader-icon"><Plus /></el-icon>
            </el-upload>
            <div class="logo-upload-tips">
              <p>建议尺寸：200x60像素</p>
              <p>支持格式：JPG、PNG、GIF</p>
              <p>文件大小：不超过5MB</p>
            </div>
          </div>
        </el-form-item>

        <!-- 系统名称 -->
        <el-form-item label="系统名称">
          <el-input
            v-model="configForm.systemName"
            placeholder="请输入系统名称"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>

        <!-- 系统简称 -->
        <el-form-item label="系统简称">
          <el-input
            v-model="configForm.systemShortName"
            placeholder="请输入系统简称"
            maxlength="10"
            show-word-limit
          />
          <div class="form-tip">侧边栏折叠时显示的简称</div>
        </el-form-item>
      </el-form>

      <!-- 操作按钮 -->
      <div class="form-actions">
        <el-button type="primary" :loading="saving" @click="handleSave">
          保存配置
        </el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </el-card>

    <!-- 预览卡片 -->
    <el-card shadow="never" class="preview-card">
      <template #header>
        <span>效果预览</span>
      </template>

      <div class="preview-container">
        <div class="preview-sidebar">
          <div class="preview-logo">
            <img v-if="configForm.logo" :src="configForm.logo" class="preview-logo-img" />
            <span v-else class="preview-logo-text">{{ configForm.systemShortName }}</span>
          </div>
          <div class="preview-menu">
            <div class="preview-menu-item"></div>
            <div class="preview-menu-item"></div>
            <div class="preview-menu-item"></div>
          </div>
        </div>
        <div class="preview-sidebar-collapsed">
          <div class="preview-logo">
            <img v-if="configForm.logo" :src="configForm.logo" class="preview-logo-img-collapsed" />
            <span v-else class="preview-logo-text-collapsed">{{ configForm.systemShortName }}</span>
          </div>
          <div class="preview-menu">
            <div class="preview-menu-item"></div>
            <div class="preview-menu-item"></div>
            <div class="preview-menu-item"></div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, type UploadProps } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { configApi, type SysConfig } from '@/modules/system/api/config'

defineOptions({
  name: 'SystemConfigManagement'
})

const saving = ref(false)

const configForm = reactive({
  logo: '',
  systemName: 'WMS管理系统',
  systemShortName: 'WMS',
  configs: [] as SysConfig[]
})

// 加载配置
const loadConfigs = async () => {
  try {
    const configs = await configApi.getAllConfigs() as SysConfig[]
    configForm.configs = configs

    // 提取配置值
    const configMap = configs.reduce((acc, config) => {
      acc[config.configKey] = config
      return acc
    }, {} as Record<string, SysConfig>)

    configForm.logo = configMap['system.logo']?.configValue || ''
    configForm.systemName = configMap['system.name']?.configValue || 'WMS管理系统'
    configForm.systemShortName = configMap['system.short_name']?.configValue || 'WMS'
  } catch (error) {
    ElMessage.error('加载配置失败')
  }
}

// Logo上传前验证
const beforeLogoUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB!')
    return false
  }
  return true
}

// 处理Logo上传
const handleLogoUpload = async (options: any) => {
  try {
    const response = await configApi.uploadLogo(options.file) as any
    configForm.logo = response.url
    ElMessage.success('Logo上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || 'Logo上传失败')
  }
}

// 保存配置
const handleSave = async () => {
  saving.value = true
  try {
    // 查找对应的配置并更新
    const logoConfig = configForm.configs.find(c => c.configKey === 'system.logo')
    const nameConfig = configForm.configs.find(c => c.configKey === 'system.name')
    const shortNameConfig = configForm.configs.find(c => c.configKey === 'system.short_name')

    if (logoConfig) {
      await configApi.updateConfig({
        id: logoConfig.id,
        configValue: configForm.logo
      })
    }

    if (nameConfig) {
      await configApi.updateConfig({
        id: nameConfig.id,
        configValue: configForm.systemName
      })
    }

    if (shortNameConfig) {
      await configApi.updateConfig({
        id: shortNameConfig.id,
        configValue: configForm.systemShortName
      })
    }

    ElMessage.success('配置保存成功')
  } catch (error: any) {
    ElMessage.error(error.message || '配置保存失败')
  } finally {
    saving.value = false
  }
}

// 重置配置
const handleReset = () => {
  loadConfigs()
}

onMounted(() => {
  loadConfigs()
})
</script>

<style scoped lang="scss">
.system-config-management {
  .config-card {
    margin-bottom: 20px;
  }

  .config-form {
    max-width: 800px;

    .logo-upload-container {
      display: flex;
      gap: 20px;

      .logo-uploader {
        :deep(.el-upload) {
          border: 1px dashed var(--el-border-color);
          border-radius: 6px;
          cursor: pointer;
          position: relative;
          overflow: hidden;
          transition: var(--el-transition-duration-fast);

          &:hover {
            border-color: var(--el-color-primary);
          }
        }

        .logo-uploader-icon {
          font-size: 28px;
          color: #8c939d;
          width: 200px;
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
        }

        .logo-preview {
          width: 200px;
          height: 60px;
          display: block;
          object-fit: contain;
        }
      }

      .logo-upload-tips {
        flex: 1;
        padding: 10px 0;

        p {
          margin: 0;
          font-size: 12px;
          color: #909399;
          line-height: 1.8;
        }
      }
    }

    .form-tip {
      font-size: 12px;
      color: #909399;
      margin-top: 4px;
    }
  }

  .form-actions {
    display: flex;
    gap: 10px;
    padding-top: 20px;
    border-top: 1px solid #ebeef5;
    max-width: 800px;
  }

  .preview-card {
    .preview-container {
      display: flex;
      gap: 40px;
      justify-content: center;
      align-items: flex-start;
      padding: 20px 0;

      .preview-sidebar {
        width: 200px;
        background-color: #304156;
        border-radius: 4px;
        overflow: hidden;

        .preview-logo {
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: #2b3a4a;
          color: #fff;
          font-size: 20px;
          font-weight: bold;

          .preview-logo-img {
            max-width: 180px;
            max-height: 50px;
            object-fit: contain;
          }

          .preview-logo-text {
            text-align: center;
          }
        }

        .preview-menu {
          padding: 10px;

          .preview-menu-item {
            height: 40px;
            margin-bottom: 8px;
            background-color: rgba(255, 255, 255, 0.1);
            border-radius: 4px;
          }
        }
      }

      .preview-sidebar-collapsed {
        width: 64px;
        background-color: #304156;
        border-radius: 4px;
        overflow: hidden;

        .preview-logo {
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: #2b3a4a;
          color: #fff;
          font-size: 14px;
          font-weight: bold;

          .preview-logo-img-collapsed {
            max-width: 44px;
            max-height: 44px;
            object-fit: contain;
          }

          .preview-logo-text-collapsed {
            text-align: center;
          }
        }

        .preview-menu {
          padding: 8px;

          .preview-menu-item {
            height: 32px;
            margin-bottom: 6px;
            background-color: rgba(255, 255, 255, 0.1);
            border-radius: 4px;
          }
        }
      }
    }
  }
}
</style>
