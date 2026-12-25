<template>
  <div class="system-config-management">
    <!-- 基本信息配置卡片 -->
    <el-card shadow="never" class="config-card">
      <template #header>
        <div class="card-header">
          <span>{{ sysText('基本信息配置') }}</span>
        </div>
      </template>

      <el-form :model="configForm" label-width="120px" class="config-form">
        <!-- Logo配置 -->
        <el-form-item :label="sysText('系统Logo')">
          <div class="logo-upload-container">
            <el-upload
              class="logo-uploader"
              :class="{ 'use-nav-background': logoSrc && logoSrc !== DEFAULT_LOGO && !addWhiteBackground }"
              :show-file-list="false"
              :before-upload="beforeLogoUpload"
              :http-request="handleLogoUpload"
              accept="image/*"
            >
              <img v-if="logoSrc" :src="logoSrc" @error="logoSrc = logoSrc === DEFAULT_LOGO ? '' : DEFAULT_LOGO" :class="{ 'white-background': addWhiteBackground || logoSrc === DEFAULT_LOGO }" class="logo-preview" />
              <el-icon v-else class="logo-uploader-icon"><Plus /></el-icon>
            </el-upload>
            <div class="logo-upload-options">
              <el-checkbox @update:model-value="addWhiteBackground = !!$event" :disabled="logoSrc === DEFAULT_LOGO" :model-value="logoSrc === DEFAULT_LOGO || addWhiteBackground">
                {{ sysText('自动添加白色背景') }}
              </el-checkbox>
              <el-button v-if="configForm.logo" link type="primary" @click="configForm.logo = ''">{{ sysText('恢复默认') }}</el-button>
            </div>
            <div class="logo-upload-tips">
              <p>{{ sysText('建议尺寸：200x60像素') }}</p>
              <p>{{ sysText('支持格式：JPG、PNG、GIF') }}</p>
              <p>{{ sysText('文件大小：不超过5MB') }}</p>
            </div>
          </div>
        </el-form-item>

        <!-- 浏览器图标配置 -->
        <el-form-item :label="sysText('浏览器图标')">
          <div class="favicon-upload-container">
            <el-upload
              class="favicon-uploader"
              :show-file-list="false"
              :before-upload="beforeFaviconUpload"
              :http-request="handleFaviconUpload"
              accept=".png,.ico"
            >
              <img v-if="faviconSrc" :src="faviconSrc" @error="faviconSrc = faviconSrc === DEFAULT_ICON ? '' : DEFAULT_ICON" class="favicon-preview" />
              <el-icon v-else class="favicon-uploader-icon"><Plus /></el-icon>
            </el-upload>
            <el-button v-if="configForm.favicon" link type="primary" @click="configForm.favicon = ''">{{ sysText('恢复默认') }}</el-button>
            <div class="favicon-upload-tips">
              <p>{{ sysText('建议尺寸：32x32像素或16x16像素') }}</p>
              <p>{{ sysText('支持格式：PNG、ICO') }}</p>
              <p>{{ sysText('文件大小：不超过1MB') }}</p>
            </div>
          </div>
        </el-form-item>

        <!-- 浏览器标题配置 -->
        <el-form-item :label="sysText('浏览器标题')">
          <el-input
            v-model="configForm.browserTitle"
            :placeholder="sysText('请输入浏览器标签页显示的标题')"
            maxlength="50"
            show-word-limit
          />
          <div class="form-tip">{{ sysText('显示在浏览器标签页上的标题') }}</div>
        </el-form-item>

        <!-- 系统名称 -->
        <el-form-item :label="sysText('系统名称')">
          <el-input
            v-model="configForm.systemName"
            :placeholder="sysText('请输入系统名称')"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>

        <!-- 系统简称 -->
        <el-form-item :label="sysText('系统简称')">
          <el-input
            v-model="configForm.systemShortName"
            :placeholder="sysText('请输入系统简称')"
            maxlength="10"
            show-word-limit
          />
          <div class="form-tip">{{ sysText('侧边栏折叠时显示的简称') }}</div>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="config-card">
      <template #header><div class="card-header">{{ sysText('登录配置') }}</div></template>
      <el-form label-width="120px" class="config-form">
        <el-form-item :label="sysText('空闲自动退出')">
          <el-input-number v-model="timeoutMinutes" :min="1" :max="1440" :precision="0" :disabled="!hasIdleConfig" />
          <div class="form-tip">{{ hasIdleConfig
            ? sysText('连续无操作达到设定分钟数后退出登录，后台刷新不计入操作。')
            : sysText('默认 10 分钟，执行迁移 V20261216_01 后可修改。') }}</div>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 水印配置卡片 -->
    <el-card shadow="never" class="config-card watermark-card">
      <template #header>
        <div class="card-header">
          <span>{{ sysText('水印配置') }}</span>
        </div>
      </template>

      <el-form :model="watermarkForm" label-width="120px" class="config-form">
        <!-- 启用水印 -->
        <el-form-item :label="sysText('启用水印')">
          <el-switch v-model="watermarkForm.enabled" />
          <div class="form-tip">{{ sysText('启用后将在系统页面显示水印') }}</div>
        </el-form-item>

        <!-- 水印类型选择 -->
        <template v-if="watermarkForm.enabled">
          <!-- 水印文字 -->
          <el-form-item :label="sysText('水印文字')">
            <el-input
              v-model="watermarkForm.text"
              :placeholder="sysText('请输入水印文字')"
              maxlength="50"
              show-word-limit
              :disabled="watermarkForm.useImage"
            />
            <div class="form-tip">{{ sysText('当未使用水印图片时显示此文字') }}</div>
          </el-form-item>

          <!-- 水印图片 -->
          <el-form-item :label="sysText('水印图片')">
            <div class="watermark-upload-container">
              <el-upload
                class="watermark-uploader"
                :show-file-list="false"
                :before-upload="beforeWatermarkUpload"
                :http-request="handleWatermarkUpload"
                accept="image/*"
              >
                <img v-if="watermarkSrc" :src="watermarkSrc" class="watermark-preview" />
                <div v-else class="watermark-upload-placeholder">
                  <el-icon class="watermark-uploader-icon"><Plus /></el-icon>
                  <span>{{ sysText('上传水印图片') }}</span>
                </div>
              </el-upload>
              <div class="watermark-upload-actions">
                <el-checkbox v-model="watermarkForm.useImage" @change="handleWatermarkTypeChange">
                  {{ sysText('使用图片优先') }}
                </el-checkbox>
              </div>
            </div>
            <div class="form-tip">{{ sysText('建议使用透明背景的PNG图片，尺寸建议100x100像素') }}</div>
          </el-form-item>
        </template>
      </el-form>
    </el-card>

    <!-- 通知配置卡片 -->
    <el-card shadow="never" class="config-card">
      <template #header>
        <div class="card-header">
          <span>{{ sysText('通知配置') }}</span>
        </div>
      </template>

      <el-form label-width="120px" class="config-form">
        <el-form-item :label="sysText('右下角弹窗提示')">
          <el-switch v-model="notificationPopupEnabled" :disabled="!hasNotificationPopupConfig" />
          <div class="form-tip">{{ hasNotificationPopupConfig
            ? sysText('开启后，收到新的未读通知时在页面右下角弹窗提示。')
            : sysText('默认关闭。执行迁移 V20261224_04 后可开启。') }}</div>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作按钮 -->
    <el-card shadow="never" class="actions-card">
      <div class="form-actions">
        <el-button icon="Check" type="primary" :loading="saving" @click="handleSave">
          {{ sysText('保存配置') }}
        </el-button>
        <el-button icon="RefreshLeft" @click="handleReset">{{ sysText('重置') }}</el-button>
      </div>
    </el-card>

    <!-- 预览卡片 -->
    <el-card shadow="never" class="preview-card">
      <template #header>
        <div class="preview-card-header">
          <span>{{ sysText('效果预览') }}</span>
          <el-radio-group v-model="previewBackground" size="small">
            <el-radio-button value="dark">{{ sysText('深色背景') }}</el-radio-button>
            <el-radio-button value="light">{{ sysText('浅色背景') }}</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="preview-container">
        <!-- 侧边栏预览 -->
        <div class="preview-section">
          <div class="preview-title">{{ sysText('展开状态') }}</div>
          <div class="preview-sidebar" :class="`preview-sidebar-${previewBackground}`">
            <div class="preview-logo" :class="`preview-logo-${previewBackground}`">
              <img v-if="logoSrc" :src="logoSrc" @error="logoSrc = logoSrc === DEFAULT_LOGO ? '' : DEFAULT_LOGO" :class="{ 'white-background': addWhiteBackground || logoSrc === DEFAULT_LOGO }" class="preview-logo-img" />
              <span v-else class="preview-logo-text">{{ configForm.systemName }}</span>
            </div>
            <div class="preview-menu">
              <div class="preview-menu-item"></div>
              <div class="preview-menu-item"></div>
              <div class="preview-menu-item"></div>
            </div>
          </div>
        </div>

        <!-- 折叠状态预览 -->
        <div class="preview-section">
          <div class="preview-title">{{ sysText('折叠状态') }}</div>
          <div class="preview-sidebar-collapsed" :class="`preview-sidebar-collapsed-${previewBackground}`">
            <div class="preview-logo" :class="`preview-logo-${previewBackground}`">
              <img v-if="logoSrc" :src="logoSrc === DEFAULT_LOGO ? DEFAULT_ICON : logoSrc" @error="logoSrc = logoSrc === DEFAULT_LOGO ? '' : DEFAULT_LOGO" :class="{ 'white-background': addWhiteBackground || logoSrc === DEFAULT_LOGO }" class="preview-logo-img-collapsed" />
              <span v-else class="preview-logo-text-collapsed">{{ configForm.systemShortName }}</span>
            </div>
            <div class="preview-menu">
              <div class="preview-menu-item"></div>
              <div class="preview-menu-item"></div>
              <div class="preview-menu-item"></div>
            </div>
          </div>
        </div>

        <!-- 水印预览 -->
        <div class="preview-section" v-if="watermarkForm.enabled">
          <div class="preview-title">{{ sysText('水印效果') }}</div>
          <div class="preview-watermark-container">
            <div class="preview-watermark-item">
              <img v-if="watermarkSrc && watermarkForm.useImage" :src="watermarkSrc" class="preview-watermark-image" />
              <div v-else class="preview-watermark-text">{{ watermarkForm.text || sysText('水印文字') }}</div>
              <div v-if="currentWatermarkUser" class="preview-watermark-user">{{ currentWatermarkUser }}</div>
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, type UploadProps } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { IDLE_MINUTES, idleMinutes } from '@/modules/auth/idleLogout'
import { configApi, type SysConfig } from '@/modules/system/api/config'
import { DEFAULT_ICON, DEFAULT_LOGO } from '@/utils/browserConfig'
import { useAuthedSrc } from '@/utils/authedMedia'
import { LOGO_BACKGROUND_KEY, NOTIFICATION_POPUP_KEY, systemImageUrl, useSystemConfigStore } from '@/store/modules/systemConfig'
import { useUserStore } from '@/store/modules/user'
import { getWatermarkUser } from '@/components/watermarkContent'

defineOptions({
  name: 'SystemConfigManagement'
})

const saving = ref(false)
const systemConfigStore = useSystemConfigStore()
const userStore = useUserStore()
const currentWatermarkUser = computed(() => getWatermarkUser({
  username: userStore.username,
  nickname: userStore.nickname
}))
const addWhiteBackground = ref(true)
const previewBackground = ref<'dark' | 'light'>('dark')

const configForm = reactive({
  logo: '',
  favicon: '',
  browserTitle: 'Toby 低代码平台',
  systemName: 'Toby 低代码平台',
  systemShortName: 'Toby'
})

const watermarkForm = reactive({
  enabled: false,
  text: 'Toby 低代码平台',
  image: '',
  useImage: false
})
const logoSrc = useAuthedSrc(computed(() => systemImageUrl(configForm.logo) || DEFAULT_LOGO))
const faviconSrc = useAuthedSrc(computed(() => systemImageUrl(configForm.favicon) || DEFAULT_ICON))
const watermarkSrc = useAuthedSrc(computed(() => watermarkForm.image))

const configs = ref<SysConfig[]>([])
const timeoutMinutes = ref(idleMinutes())
const notificationPopupEnabled = ref(false)
const hasIdleConfig = computed(() => configs.value.some(row => row.configKey === IDLE_MINUTES))
const hasNotificationPopupConfig = computed(() => configs.value.some(row => row.configKey === NOTIFICATION_POPUP_KEY))

// 加载配置
const loadConfigs = async () => {
  try {
    const response = await configApi.getAllConfigs() as any
    const allConfigs: SysConfig[] = response.data || response
    configs.value = allConfigs

    // 提取配置值
    const configMap = allConfigs.reduce((acc: Record<string, SysConfig>, config: SysConfig) => {
      acc[config.configKey] = config
      return acc
    }, {} as Record<string, SysConfig>)

    // 基本配置
    timeoutMinutes.value = idleMinutes(configMap[IDLE_MINUTES]?.configValue)
    addWhiteBackground.value = configMap[LOGO_BACKGROUND_KEY]?.configValue !== '0'
    configForm.logo = configMap['system.logo']?.configValue || ''
    configForm.favicon = configMap['system.favicon']?.configValue || ''
    configForm.browserTitle = configMap['system.browser_title']?.configValue || 'Toby 低代码平台'
    configForm.systemName = configMap['system.name']?.configValue || 'Toby 低代码平台'
    configForm.systemShortName = configMap['system.short_name']?.configValue || 'Toby'

    // 水印配置
    watermarkForm.enabled = (configMap['system.watermark.enabled']?.configValue || '0') === '1'
    watermarkForm.text = configMap['system.watermark.text']?.configValue || 'Toby 低代码平台'
    watermarkForm.image = configMap['system.watermark.image']?.configValue || ''
    watermarkForm.useImage = !!watermarkForm.image

    // 通知配置
    notificationPopupEnabled.value = configMap[NOTIFICATION_POPUP_KEY]?.configValue === '1'
  } catch (error) {
    showFailure(error, sysText('加载配置失败'))
  }
}

// Logo上传前验证
const beforeLogoUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error(sysText('只能上传图片文件!'))
    return false
  }
  if (!isLt5M) {
    ElMessage.error(sysText('图片大小不能超过5MB!'))
    return false
  }

  return true
}

// 处理Logo上传
const handleLogoUpload = async (options: any) => {
  try {
    const response = await configApi.uploadLogo(options.file) as any
    configForm.logo = response.url
    ElMessage.success(sysText('Logo上传成功'))
  } catch (error: any) {
    showFailure(error, sysText('Logo上传失败'))
  }
}

// 水印图片上传前验证
const beforeWatermarkUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error(sysText('只能上传图片文件!'))
    return false
  }
  if (!isLt5M) {
    ElMessage.error(sysText('图片大小不能超过5MB!'))
    return false
  }
  return true
}

// 浏览器图标上传前验证
const beforeFaviconUpload: UploadProps['beforeUpload'] = (file) => {
  // 允许的文件扩展名
  const validExtensions = ['.ico', '.png']
  const fileExtension = '.' + file.name.split('.').pop()?.toLowerCase()

  const isValidExtension = validExtensions.includes(fileExtension)
  const isLt1M = file.size / 1024 / 1024 < 1

  if (!isValidExtension) {
    ElMessage.error(sysText('只支持 ICO、PNG 格式的图标!'))
    return false
  }
  if (!isLt1M) {
    ElMessage.error(sysText('图片大小不能超过1MB!'))
    return false
  }

  return true
}

// 处理浏览器图标上传
const handleFaviconUpload = async (options: any) => {
  try {
    const response = await configApi.uploadFavicon(options.file) as any
    configForm.favicon = response.url
    ElMessage.success(sysText('浏览器图标上传成功'))
  } catch (error: any) {
    showFailure(error, sysText('浏览器图标上传失败'))
  }
}

// 处理水印图片上传
const handleWatermarkUpload = async (options: any) => {
  try {
    const response = await configApi.uploadLogo(options.file) as any
    watermarkForm.image = response.url
    watermarkForm.useImage = true
    ElMessage.success(sysText('水印图片上传成功'))
  } catch (error: any) {
    showFailure(error, sysText('水印图片上传失败'))
  }
}

// 水印类型切换
const handleWatermarkTypeChange = () => {
  // 切换类型时的处理
}

// 保存配置
const handleSave = async () => {
  saving.value = true
  try {
    const configMap = configs.value.reduce((acc, config) => {
      acc[config.configKey] = config
      return acc
    }, {} as Record<string, SysConfig>)

    // 更新基本配置
    const updates: Array<{ id: number; configValue: string }> = []

    const backgroundConfig = configMap[LOGO_BACKGROUND_KEY]
    if (!backgroundConfig) {
      throw new Error(sysText('缺少 Logo 白底配置，请先执行系统 Logo 白底配置迁移脚本'))
    }
    const backgroundValue = addWhiteBackground.value ? '1' : '0'
    updates.push({ id: backgroundConfig.id, configValue: backgroundValue })

    const logoConfig = configMap['system.logo']
    if (logoConfig) {
      updates.push({ id: logoConfig.id, configValue: configForm.logo || '' })
    }

    const faviconConfig = configMap['system.favicon']
    if (faviconConfig) {
      updates.push({ id: faviconConfig.id, configValue: configForm.favicon || '' })
    } else {
      console.warn('[SystemConfig] 未找到 system.favicon 配置项，浏览器图标将不会保存到数据库')
    }

    const browserTitleConfig = configMap['system.browser_title']
    if (browserTitleConfig) {
      updates.push({ id: browserTitleConfig.id, configValue: configForm.browserTitle || '' })
    } else {
      console.warn('[SystemConfig] 未找到 system.browser_title 配置项，浏览器标题将不会保存到数据库')
    }

    const nameConfig = configMap['system.name']
    if (nameConfig) {
      updates.push({ id: nameConfig.id, configValue: configForm.systemName || '' })
    }

    const shortNameConfig = configMap['system.short_name']
    if (shortNameConfig) {
      updates.push({ id: shortNameConfig.id, configValue: configForm.systemShortName || '' })
    }

    // 更新水印配置 - 始终更新，即使禁用也要保存配置
    const watermarkEnabledConfig = configMap['system.watermark.enabled']
    if (watermarkEnabledConfig) {
      updates.push({ id: watermarkEnabledConfig.id, configValue: watermarkForm.enabled ? '1' : '0' })
    }

    const watermarkTextConfig = configMap['system.watermark.text']
    if (watermarkTextConfig) {
      updates.push({ id: watermarkTextConfig.id, configValue: watermarkForm.text || '' })
    }

    const watermarkImageConfig = configMap['system.watermark.image']
    if (watermarkImageConfig) {
      updates.push({ id: watermarkImageConfig.id, configValue: watermarkForm.image || '' })
    }

    const idleConfig = configMap[IDLE_MINUTES]
    if (idleConfig) {
      if (idleMinutes(String(timeoutMinutes.value)) !== timeoutMinutes.value) {
        throw new Error(sysText('请输入 1 到 1440 之间的整数分钟数'))
      }
      updates.push({ id: idleConfig.id, configValue: String(timeoutMinutes.value) })
    }
    const notificationPopupConfig = configMap[NOTIFICATION_POPUP_KEY]
    const notificationPopupValue = notificationPopupEnabled.value ? '1' : '0'
    if (notificationPopupConfig) {
      updates.push({ id: notificationPopupConfig.id, configValue: notificationPopupValue })
    }

    // 批量更新
    for (const update of updates) {
      await configApi.updateConfig(update)
    }


    if (idleConfig) {
      systemConfigStore.configs[IDLE_MINUTES] = String(timeoutMinutes.value)
      localStorage.setItem(IDLE_MINUTES, String(timeoutMinutes.value))
    }
    if (notificationPopupConfig) {
      systemConfigStore.configs[NOTIFICATION_POPUP_KEY] = notificationPopupValue
    }
    systemConfigStore.configs[LOGO_BACKGROUND_KEY] = backgroundValue
    systemConfigStore.configs['system.watermark.enabled'] = watermarkForm.enabled ? '1' : '0'
    systemConfigStore.configs['system.watermark.text'] = watermarkForm.text || ''
    systemConfigStore.configs['system.watermark.image'] = watermarkForm.image || ''
    systemConfigStore.logoUrl = configForm.logo
    systemConfigStore.setFavicon(configForm.favicon || '')
    systemConfigStore.setBrowserTitle(configForm.browserTitle || '')

    // 检查是否有配置项缺失
    const missingConfigs = []
    if (!faviconConfig) missingConfigs.push('system.favicon')
    if (!browserTitleConfig) missingConfigs.push('system.browser_title')

    if (missingConfigs.length > 0) {
      ElMessage.warning(sysText('配置已保存，但以下配置项在数据库中不存在: {0}。请联系管理员添加这些配置项。', missingConfigs.join('、')))
    } else {
      ElMessage.success(sysText('配置保存成功'))
    }
  } catch (error: any) {
    showFailure(error, sysText('配置保存失败'))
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
.white-background { background-color: #fff; }
.system-config-management {
  padding: 20px;

  .config-card {
    margin-bottom: 20px;

    &.watermark-card {
      .config-form {
        max-width: 800px;
      }
    }
  }

  .actions-card {
    margin-bottom: 20px;

    .form-actions {
      display: flex;
      gap: 10px;
      padding: 10px 0;
    }
  }

  .card-header {
    font-weight: bold;
    font-size: 16px;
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
          width: 200px;
          height: 60px;

          &:hover {
            border-color: var(--el-color-primary);
          }
        }

        .logo-uploader-icon {
          font-size: 28px;
          color: #8c939d;
          width: 100%;
          height: 100%;
          display: flex;
          align-items: center;
          justify-content: center;
        }

        &.use-nav-background {
          :deep(.el-upload) { background: var(--nav); }
          .logo-preview { filter: var(--nav-logo-filter, none); }
        }

        .logo-preview {
          width: 100%;
          height: 100%;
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

    .favicon-upload-container {
      display: flex;
      gap: 20px;

      .favicon-uploader {
        :deep(.el-upload) {
          border: 1px dashed var(--el-border-color);
          border-radius: 6px;
          cursor: pointer;
          position: relative;
          overflow: hidden;
          transition: var(--el-transition-duration-fast);
          width: 64px;
          height: 64px;

          &:hover {
            border-color: var(--el-color-primary);
          }
        }

        .favicon-uploader-icon {
          font-size: 28px;
          color: #8c939d;
          width: 100%;
          height: 100%;
          display: flex;
          align-items: center;
          justify-content: center;
        }

        .favicon-preview {
          width: 100%;
          height: 100%;
          display: block;
          object-fit: contain;
        }
      }

      .favicon-upload-tips {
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

    .watermark-upload-container {
      display: flex;
      gap: 20px;
      align-items: center;

      .watermark-uploader {
        :deep(.el-upload) {
          border: 1px dashed var(--el-border-color);
          border-radius: 6px;
          cursor: pointer;
          position: relative;
          overflow: hidden;
          transition: var(--el-transition-duration-fast);
          width: 120px;
          height: 80px;

          &:hover {
            border-color: var(--el-color-primary);
          }
        }

        .watermark-upload-placeholder {
          width: 100%;
          height: 100%;
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          color: #8c939d;
          font-size: 12px;
          gap: 8px;
        }

        .watermark-uploader-icon {
          font-size: 24px;
        }

        .watermark-preview {
          width: 100%;
          height: 100%;
          display: block;
          object-fit: contain;
        }
      }

      .watermark-upload-actions {
        display: flex;
        flex-direction: column;
        gap: 8px;
      }
    }

    .form-tip {
      font-size: 12px;
      color: #909399;
      margin-top: 4px;
    }
  }

  .preview-card {
    .preview-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .preview-container {
      display: flex;
      flex-wrap: wrap;
      gap: 20px;
      padding: 20px 0;

      .preview-section {
        flex: 1;
        min-width: 200px;

        .preview-title {
          font-size: 14px;
          color: #606266;
          margin-bottom: 10px;
          text-align: center;
        }
      }

      // 深色背景预览
      .preview-sidebar-dark {
        width: 200px;
        background-color: #304156;
        border-radius: 4px;
        overflow: hidden;
      }

      // 浅色背景预览
      .preview-sidebar-light {
        width: 200px;
        background-color: #ffffff;
        border: 1px solid #e6e6e6;
        border-radius: 4px;
        overflow: hidden;
      }

      .preview-sidebar {
        .preview-logo-dark {
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: #2b3a4a;
          color: #fff;
          font-size: 20px;
          font-weight: bold;
        }

        .preview-logo-light {
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: #ffffff;
          color: #304156;
          font-size: 20px;
          font-weight: bold;
          border-bottom: 1px solid #e6e6e6;
        }

        .preview-logo {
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

      // 深色背景折叠预览
      .preview-sidebar-collapsed-dark {
        width: 64px;
        background-color: #304156;
        border-radius: 4px;
        overflow: hidden;
      }

      // 浅色背景折叠预览
      .preview-sidebar-collapsed-light {
        width: 64px;
        background-color: #ffffff;
        border: 1px solid #e6e6e6;
        border-radius: 4px;
        overflow: hidden;
      }

      .preview-sidebar-collapsed {
        .preview-logo {
          height: 60px;
          display: flex;
          align-items: center;
          justify-content: center;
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

      .preview-watermark-container {
        width: 200px;
        height: 150px;
        background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
        border-radius: 8px;
        display: flex;
        align-items: center;
        justify-content: center;
        position: relative;
        overflow: hidden;

        &::before {
          content: '';
          position: absolute;
          top: 0;
          left: 0;
          right: 0;
          bottom: 0;
          background-image: linear-gradient(45deg, transparent 30%, rgba(255, 255, 255, 0.3) 50%, transparent 70%);
          background-size: 20px 20px;
          pointer-events: none;
        }

        .preview-watermark-item {
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          gap: 2px;
          position: relative;
          z-index: 1;
          transform: rotate(-20deg);
        }

        .preview-watermark-image {
          max-width: 80px;
          max-height: 60px;
          object-fit: contain;
        }

        .preview-watermark-text {
          font-size: 18px;
          line-height: 1.25;
          color: rgba(0, 0, 0, 0.15);
          font-weight: 600;
          letter-spacing: 0.5px;
          text-align: center;
          white-space: nowrap;
        }

        .preview-watermark-user {
          font-size: 14px;
          line-height: 1.25;
          color: rgba(0, 0, 0, 0.15);
          font-weight: 500;
          text-align: center;
          white-space: nowrap;
        }
      }
    }
  }
}
</style>
