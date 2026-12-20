<template>
  <div class="home-page-config workspace-list">
    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <strong>{{ sysText('BI 大屏与首页配置') }}</strong>
          <el-space wrap>
            <el-button icon="Coin" @click="sourceManager?.show()">{{ sysText('数据源管理') }}</el-button>
            <el-button icon="Plus" @click="handleCreate">{{ sysText('新增首页配置') }}</el-button>
            <el-button type="primary" :icon="Plus" @click="createBoard">{{ sysText('新建 BI 大屏') }}</el-button>
          </el-space>
        </div>
      </template>

      <BiSourceManager ref="sourceManager" />
      <el-alert type="info" :closable="false" style="margin-bottom: 16px"
        :title="sysText('请添加图表并绑定 SQL 数据源。应用布局并保存后，点击「设为默认」即可切换全系统首页。')" />
      <!-- 配置列表 -->
      <div class="table-region">
        <el-table height="100%" :data="configList" v-loading="loading" border>
          <el-table-column prop="configName" :label="sysText('配置名称')" min-width="200" />
          <el-table-column prop="configType" :label="sysText('配置类型')" min-width="120">
            <template #default="{ row }">
              <el-tag :type="getConfigTypeTag(row.configType)">
                {{ getConfigTypeName(row.configType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="isDefault" :label="sysText('默认配置')" width="100" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.isDefault" type="success">{{ sysText('是') }}</el-tag>
              <el-tag v-else type="info">{{ sysText('否') }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="isActive" :label="sysText('状态')" width="80" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.isActive" type="success">{{ sysText('启用') }}</el-tag>
              <el-tag v-else type="danger">{{ sysText('禁用') }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="updateTime" :label="sysText('更新时间')" min-width="180">
            <template #default="{ row }">{{ displayDateTime(row.updateTime) }}</template>
          </el-table-column>
          <el-table-column :label="sysText('操作')" width="315" fixed="right">
            <template #default="{ row }">
              <el-button icon="View" link type="primary" @click="handlePreview(row)">{{ sysText('预览') }}</el-button>
              <el-button icon="Edit" link type="primary" @click="handleEdit(row)">{{ sysText('编辑') }}</el-button>
              <el-button icon="Grid" v-if="row.configType === 'dashboard'" link type="primary"
                @click="handleEdit(row); handleOpenDesigner()">{{ sysText('设计大屏') }}</el-button>
              <el-button icon="Star" v-if="!row.isDefault && row.isActive" link type="primary" @click="handleSetDefault(row)">
                {{ sysText('设为默认') }}
              </el-button>
              <el-button icon="Delete" v-if="!row.isDefault" link type="danger" @click="handleDelete(row)">{{ sysText('删除') }}</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadConfigList"
          @current-change="loadConfigList"
        />
      </div>
    </el-card>

    <!-- 配置表单对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form :model="formData" :rules="formRules" ref="formRef" label-width="120px">
        <el-form-item :label="sysText('配置名称')" prop="configName">
          <el-input v-model="formData.configName" :placeholder="sysText('请输入配置名称')" />
        </el-form-item>

        <el-form-item :label="sysText('配置类型')" prop="configType">
          <el-radio-group v-model="formData.configType" @change="handleConfigTypeChange">
            <el-radio label="workbench">{{ sysText(sysText('工作台')) }}</el-radio>
            <el-radio label="blank">{{ sysText(sysText('空白页面')) }}</el-radio>
            <el-radio label="background">{{ sysText(sysText('背景图片')) }}</el-radio>
            <el-radio label="dashboard">{{ sysText(sysText('大屏模式')) }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 背景图片配置 -->
        <template v-if="formData.configType === 'background'">
          <el-form-item :label="sysText(sysText('背景图片'))" prop="backgroundImage">
            <el-upload
              class="image-uploader"
              :action="uploadUrl"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              :before-upload="beforeUpload"
            >
              <img v-if="formBackgroundSrc" :src="formBackgroundSrc" class="uploaded-image" />
              <el-icon v-else class="uploader-icon"><Plus /></el-icon>
            </el-upload>
          </el-form-item>
        </template>

        <!-- 大屏配置 -->
        <template v-if="formData.configType === 'dashboard'">
          <el-form-item :label="sysText('主题模式')">
            <el-radio-group v-if="formData.themeConfig" v-model="formData.themeConfig.mode">
              <el-radio label="light">{{ sysText('明亮') }}</el-radio>
              <el-radio label="dark">{{ sysText('暗黑') }}</el-radio>
              <el-radio label="tech">{{ sysText('科技蓝') }}</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="sysText('进入设计器')">
            <el-button type="primary" @click="handleOpenDesigner">
              <el-icon><Edit /></el-icon>
              {{ sysText('打开大屏设计器') }}
            </el-button>
          </el-form-item>
        </template>

        <el-form-item :label="sysText('是否启用')">
          <el-switch v-model="formData.isActive" :disabled="editingDefault" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button icon="Close" @click="dialogVisible = false">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSubmit" :loading="submitting">{{ sysText('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- 预览对话框 -->
    <DashboardDesigner v-if="designing" :config="formData" @close="designing = false"
      @apply="value => { Object.assign(formData, value); designing = false }" />
    <el-dialog v-model="previewVisible" destroy-on-close :title="sysText('预览')" width="90%" top="5vh">
      <div class="preview-container">
        <Workbench v-if="previewConfig.configType === 'workbench'" preview />
        <div v-else-if="previewConfig.configType === 'blank'" class="blank-preview">
          <el-empty :description="sysText(sysText('空白页面'))" />
        </div>
        <div
          v-else-if="previewConfig.configType === 'background'"
          class="background-preview"
          :style="{ backgroundImage: previewBackgroundSrc ? `url(${previewBackgroundSrc})` : 'none' }"
        ></div>
        <div v-else-if="previewConfig.configType === 'dashboard'" class="dashboard-preview">
          <DashboardViewer
            v-if="previewConfig.chartConfigs?.length"
            :layout-config="previewConfig.layoutConfig || []"
            :chart-configs="previewConfig.chartConfigs"
            :theme-config="previewConfig.themeConfig"
          />
          <el-empty v-else :description="sysText('大屏未配置')" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { displayDateTime } from '@/utils/displayDateTime'
import BiSourceManager from '@/modules/dashboard/components/BiSourceManager.vue'
import DashboardDesigner from '@/modules/dashboard/components/DashboardDesigner.vue'
import Workbench from '@/modules/dashboard/components/Workbench.vue'
import { defineAsyncComponent, ref, reactive, onMounted, computed } from 'vue'
import { useAuthedSrc } from '@/utils/authedMedia'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadProps } from 'element-plus'
import { Plus, Edit } from '@element-plus/icons-vue'
import { useDashboardConfigStore } from '@/modules/dashboard/stores/dashboard-config'
import type { DashboardConfig, DashboardConfigType } from '@/modules/dashboard/types/dashboard-config'
const DashboardViewer = defineAsyncComponent(() => import('@/modules/dashboard/components/DashboardViewer.vue'))

const sourceManager = ref<InstanceType<typeof BiSourceManager>>()
const editingDefault = ref(false)
const dashboardConfigStore = useDashboardConfigStore()

// 查询参数
const query = reactive({
  page: 1,
  pageSize: 10
})

// 列表数据
const configList = ref<DashboardConfig[]>([])
const total = ref(0)
const loading = ref(false)

// 对话框
const dialogVisible = ref(false)
const dialogTitle = computed(() => (formData.id ? sysText('编辑配置') : sysText('新增配置')))
const formRef = ref<FormInstance>()

// 表单数据
const formData = reactive<Partial<DashboardConfig>>({
  configName: '',
  configType: 'workbench' as DashboardConfigType,
  backgroundImage: '',
  isActive: true,
  themeConfig: {
    name: '默认主题',
    mode: 'light'
  }
})

// 表单规则
const formRules: FormRules = {
  configName: [{ required: true, message: sysText('请输入配置名称'), trigger: 'blur' }],
  configType: [{ required: true, message: sysText('请选择配置类型'), trigger: 'change' }]
}

// 提交中
const submitting = ref(false)

// 上传地址
const uploadUrl = '/api/file/upload'

// 预览
const previewVisible = ref(false)
const previewConfig = ref<Partial<DashboardConfig>>({})
const formBackgroundSrc = useAuthedSrc(computed(() => formData.backgroundImage || ''))
const previewBackgroundSrc = useAuthedSrc(computed(() => previewConfig.value.backgroundImage || ''))

// 加载配置列表
const loadConfigList = async () => {
  try {
    loading.value = true
    const data = await dashboardConfigStore.loadConfigList(query)
    configList.value = data.list
    total.value = Number(data.total)
  } catch (error) {
    showFailure(error, sysText('加载配置列表失败'))
  } finally {
    loading.value = false
  }
}

// 获取配置类型标签
const getConfigTypeTag = (type: DashboardConfigType) => {
  const map: Record<DashboardConfigType, string> = {
    workbench: 'primary',
    blank: 'info',
    background: 'warning',
    dashboard: 'success'
  }
  return map[type] || 'info'
}

// 获取配置类型名称
const getConfigTypeName = (type: DashboardConfigType) => {
  const map: Record<DashboardConfigType, string> = {
    workbench: sysText('工作台'),
    blank: sysText('空白页面'),
    background: sysText('背景图片'),
    dashboard: sysText('大屏模式')
  }
  return map[type] || type
}

// 新增配置
function createBoard() {
  handleCreate()
  Object.assign(formData, { layoutConfig: [], chartConfigs: [] }, { configType: 'dashboard', configName: '自定义大屏' })
  designing.value = true
}

const handleCreate = () => {
  editingDefault.value = false
  Object.assign(formData, {
    id: undefined,
    chartConfigs: [], layoutConfig: [],
    configName: '',
    configType: 'workbench' as DashboardConfigType,
    backgroundImage: '',
    isActive: true,
    themeConfig: {
      name: '默认主题',
      mode: 'light'
    }
  })
  dialogVisible.value = true
}

// 编辑配置
const handleEdit = (row: DashboardConfig) => {
  editingDefault.value = !!row.isDefault
  Object.assign(formData, {
    id: row.id,
    chartConfigs: row.chartConfigs || [], layoutConfig: row.layoutConfig || [],
    configName: row.configName,
    configType: row.configType,
    backgroundImage: row.backgroundImage || '',
    isActive: row.isActive,
    themeConfig: row.themeConfig ? { ...row.themeConfig } : { name: '默认主题', mode: 'light' }
  })
  dialogVisible.value = true
}

// 配置类型变化
const handleConfigTypeChange = () => {
  // 类型变化时清空相关配置
  if (formData.configType !== 'background') {
    formData.backgroundImage = ''
  }
}

// 上传前
const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error(sysText('只能上传图片文件!'))
    return false
  }
  if (!isLt5M) {
    ElMessage.error(sysText('图片大小不能超过 5MB!'))
    return false
  }
  return true
}

// 上传成功
const handleUploadSuccess: UploadProps['onSuccess'] = (response) => {
  if (response.code === 200) {
    formData.backgroundImage = response.data.url
    ElMessage.success(sysText('上传成功'))
  } else {
    ElMessage.error(response.message || sysText('上传失败'))
  }
}

// 打开设计器
const designing = ref(false)
const handleOpenDesigner = () => { designing.value = true }

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return
    if (formData.configType === 'dashboard' && !formData.chartConfigs?.length) {
      ElMessage.warning(sysText('请先打开大屏设计器添加图表并应用布局'))
      return
    }

    try {
      submitting.value = true
      if (formData.id) {
        await dashboardConfigStore.updateConfig(formData.id, formData)
        ElMessage.success(sysText('更新成功'))
      } else {
        await dashboardConfigStore.createConfig(formData as DashboardConfig)
        ElMessage.success(sysText('创建成功'))
      }
      dialogVisible.value = false
      loadConfigList()
    } catch (error: any) {
      showFailure(error, sysText('保存失败'))
    } finally {
      submitting.value = false
    }
  })
}

// 预览
const handlePreview = (row: DashboardConfig) => {
  previewConfig.value = row
  previewVisible.value = true
}

// 设为默认
const handleSetDefault = async (row: DashboardConfig) => {
  try {
    await ElMessageBox.confirm(sysText('确认将 {0} 设为默认配置吗？', row.configName), sysText('提示'), {
      type: 'warning'
    })
    await dashboardConfigStore.setDefaultConfig(row.id!)
    ElMessage.success(sysText('设置成功'))
    loadConfigList()
  } catch (error) {
    if (error !== 'cancel') {
      showFailure(error, sysText('设置失败'))
    }
  }
}

// 删除
const handleDelete = async (row: DashboardConfig) => {
  try {
    await ElMessageBox.confirm(sysText('确认删除配置 {0} 吗？', row.configName), sysText('提示'), {
      type: 'warning'
    })
    await dashboardConfigStore.deleteConfig(row.id!)
    ElMessage.success(sysText('删除成功'))
    loadConfigList()
  } catch (error) {
    if (error !== 'cancel') {
      showFailure(error, sysText('删除失败'))
    }
  }
}

onMounted(() => {
  loadConfigList()
})
</script>

<style scoped lang="scss">
.home-page-config {
  .card-header {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    justify-content: space-between;
    align-items: center;
  }

  .pagination-container {
    margin-top: 20px;
    display: flex;
    justify-content: flex-end;
  }

  .image-uploader {
    .uploaded-image {
      width: 300px;
      height: 200px;
      object-fit: cover;
      display: block;
    }

    .uploader-icon {
      font-size: 28px;
      color: #8c939d;
      width: 300px;
      height: 200px;
      text-align: center;
      line-height: 200px;
      border: 1px dashed #d9d9d9;
      border-radius: 6px;
      cursor: pointer;
      &:hover {
        border-color: #409eff;
      }
    }
  }

  .preview-container {
    height: 70vh;
    overflow: auto;

    .blank-preview,
    .background-preview,
    .dashboard-preview {
      width: 100%;
      height: 100%;
    }

    .background-preview {
      background-size: cover;
      background-position: center;
      background-repeat: no-repeat;
    }
  }
}
</style>
