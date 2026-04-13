<template>
  <div class="home-page-config">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>首页配置管理</span>
          <el-button type="primary" @click="handleCreate">
            <el-icon><Plus /></el-icon>
            新增配置
          </el-button>
        </div>
      </template>

      <!-- 配置列表 -->
      <el-table :data="configList" v-loading="loading" border>
        <el-table-column prop="configName" label="配置名称" width="200" />
        <el-table-column prop="configType" label="配置类型" width="120">
          <template #default="{ row }">
            <el-tag :type="getConfigTypeTag(row.configType)">
              {{ getConfigTypeName(row.configType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="isDefault" label="默认配置" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault" type="success">是</el-tag>
            <el-tag v-else type="info">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="isActive" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isActive" type="success">启用</el-tag>
            <el-tag v-else type="danger">禁用</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handlePreview(row)">预览</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button v-if="!row.isDefault" link type="success" @click="handleSetDefault(row)">
              设为默认
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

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
        <el-form-item label="配置名称" prop="configName">
          <el-input v-model="formData.configName" placeholder="请输入配置名称" />
        </el-form-item>

        <el-form-item label="配置类型" prop="configType">
          <el-radio-group v-model="formData.configType" @change="handleConfigTypeChange">
            <el-radio label="blank">空白页面</el-radio>
            <el-radio label="background">背景图片</el-radio>
            <el-radio label="dashboard">大屏模式</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 背景图片配置 -->
        <template v-if="formData.configType === 'background'">
          <el-form-item label="背景图片" prop="backgroundImage">
            <el-upload
              class="image-uploader"
              :action="uploadUrl"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              :before-upload="beforeUpload"
            >
              <img v-if="formData.backgroundImage" :src="formData.backgroundImage" class="uploaded-image" />
              <el-icon v-else class="uploader-icon"><Plus /></el-icon>
            </el-upload>
          </el-form-item>
        </template>

        <!-- 大屏配置 -->
        <template v-if="formData.configType === 'dashboard'">
          <el-form-item label="主题模式">
            <el-radio-group v-model="formData.themeConfig.mode">
              <el-radio label="light">明亮</el-radio>
              <el-radio label="dark">暗黑</el-radio>
              <el-radio label="tech">科技蓝</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="进入设计器">
            <el-button type="primary" @click="handleOpenDesigner">
              <el-icon><Edit /></el-icon>
              打开大屏设计器
            </el-button>
          </el-form-item>
        </template>

        <el-form-item label="是否启用">
          <el-switch v-model="formData.isActive" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewVisible" title="预览" width="90%" top="5vh">
      <div class="preview-container">
        <div v-if="previewConfig.configType === 'blank'" class="blank-preview">
          <el-empty description="空白页面" />
        </div>
        <div
          v-else-if="previewConfig.configType === 'background'"
          class="background-preview"
          :style="{ backgroundImage: `url(${previewConfig.backgroundImage})` }"
        ></div>
        <div v-else-if="previewConfig.configType === 'dashboard'" class="dashboard-preview">
          <DashboardViewer
            v-if="previewConfig.chartConfigs?.length"
            :layout-config="previewConfig.layoutConfig || []"
            :chart-configs="previewConfig.chartConfigs"
            :theme-config="previewConfig.themeConfig"
          />
          <el-empty v-else description="大屏未配置" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadProps } from 'element-plus'
import { Plus, Edit } from '@element-plus/icons-vue'
import { useDashboardConfigStore } from '@/modules/dashboard/stores/dashboard-config'
import type { DashboardConfig, DashboardConfigType } from '@/modules/dashboard/types/dashboard-config'
import DashboardViewer from '@/modules/dashboard/components/DashboardViewer.vue'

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
const dialogTitle = computed(() => (formData.id ? '编辑配置' : '新增配置'))
const formRef = ref<FormInstance>()

// 表单数据
const formData = reactive<Partial<DashboardConfig>>({
  configName: '',
  configType: 'blank' as DashboardConfigType,
  backgroundImage: '',
  isActive: true,
  themeConfig: {
    name: '默认主题',
    mode: 'light'
  }
})

// 表单规则
const formRules: FormRules = {
  configName: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
  configType: [{ required: true, message: '请选择配置类型', trigger: 'change' }]
}

// 提交中
const submitting = ref(false)

// 上传地址
const uploadUrl = '/api/file/upload'

// 预览
const previewVisible = ref(false)
const previewConfig = ref<Partial<DashboardConfig>>({})

// 加载配置列表
const loadConfigList = async () => {
  try {
    loading.value = true
    const data = await dashboardConfigStore.loadConfigList(query)
    configList.value = data.list
    total.value = data.total
  } catch (error) {
    ElMessage.error('加载配置列表失败')
  } finally {
    loading.value = false
  }
}

// 获取配置类型标签
const getConfigTypeTag = (type: DashboardConfigType) => {
  const map: Record<DashboardConfigType, string> = {
    blank: 'info',
    background: 'warning',
    dashboard: 'success'
  }
  return map[type] || 'info'
}

// 获取配置类型名称
const getConfigTypeName = (type: DashboardConfigType) => {
  const map: Record<DashboardConfigType, string> = {
    blank: '空白页面',
    background: '背景图片',
    dashboard: '大屏模式'
  }
  return map[type] || type
}

// 新增配置
const handleCreate = () => {
  Object.assign(formData, {
    id: undefined,
    configName: '',
    configType: 'blank' as DashboardConfigType,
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
  Object.assign(formData, {
    id: row.id,
    configName: row.configName,
    configType: row.configType,
    backgroundImage: row.backgroundImage || '',
    isActive: row.isActive,
    themeConfig: row.themeConfig || { name: '默认主题', mode: 'light' }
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
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB!')
    return false
  }
  return true
}

// 上传成功
const handleUploadSuccess: UploadProps['onSuccess'] = (response) => {
  if (response.code === 200) {
    formData.backgroundImage = response.data.url
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

// 打开设计器
const handleOpenDesigner = () => {
  // TODO: 打开大屏设计器
  ElMessage.info('大屏设计器功能开发中...')
}

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    try {
      submitting.value = true
      if (formData.id) {
        await dashboardConfigStore.updateConfig(formData.id, formData)
        ElMessage.success('更新成功')
      } else {
        await dashboardConfigStore.createConfig(formData as DashboardConfig)
        ElMessage.success('创建成功')
      }
      dialogVisible.value = false
      loadConfigList()
    } catch (error) {
      ElMessage.error(formData.id ? '更新失败' : '创建失败')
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
    await ElMessageBox.confirm(`确认将 "${row.configName}" 设为默认配置吗？`, '提示', {
      type: 'warning'
    })
    await dashboardConfigStore.setDefaultConfig(row.id!)
    ElMessage.success('设置成功')
    loadConfigList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('设置失败')
    }
  }
}

// 删除
const handleDelete = async (row: DashboardConfig) => {
  try {
    await ElMessageBox.confirm(`确认删除配置 "${row.configName}" 吗？`, '提示', {
      type: 'warning'
    })
    await dashboardConfigStore.deleteConfig(row.id!)
    ElMessage.success('删除成功')
    loadConfigList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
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
