<template>
  <div class="dict-management workspace-list">
    <!-- 查询和按钮区域 -->
    <el-card shadow="never" class="search-card">
      <div class="search-form-wrapper">
        <el-form :inline="true" :model="dictTypeQuery" class="search-form">
          <el-form-item :label="sysText('字典编码')">
            <el-input
              v-model="dictTypeQuery.dictCode"
              :placeholder="sysText('请输入字典编码')"
              clearable
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item :label="sysText('字典名称')">
            <el-input
              v-model="dictTypeQuery.dictName"
              :placeholder="sysText('请输入字典名称')"
              clearable
              @keyup.enter="handleSearch"
            />
          </el-form-item>
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            {{ sysText('查询') }}
          </el-button>
          <el-button @click="handleReset">
            <el-icon><RefreshLeft /></el-icon>
            {{ sysText('重置') }}
          </el-button>
        </div>
      </div>

      <!-- 按钮栏 -->
      <div class="button-bar">
        <el-button type="primary" @click="openDictTypeDialog()">
          <el-icon><Plus /></el-icon>
          {{ sysText('新增字典类型') }}
        </el-button>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card shadow="never" class="table-card">
      <!-- 字典类型表格 -->
      <div class="table-region">
        <el-table
          height="100%"
          :data="dictTypes"
          v-loading="loading"
          border
          stripe
          style="width: 100%"
          @row-click="selectDictType"
        >
          <el-table-column prop="sortNumber" :label="sysText('排序')" width="80" align="center" />
          <el-table-column prop="dictCode" :label="sysText('字典编码')" width="200" align="center"/>
          <el-table-column prop="dictName" :label="sysText('字典名称')" width="200" align="center"/>
          <el-table-column prop="description" :label="sysText('描述')" show-overflow-tooltip align="center"/>
          <el-table-column prop="status" :label="sysText('状态')" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? sysText('启用') : sysText('禁用') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="sysText('操作')" width="240" align="center" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click.stop="openDictItemDialog(row)" class="operation-button">
                <el-icon><Setting /></el-icon>
                {{ sysText('配置项') }}
              </el-button>
              <el-button type="primary" link size="small" @click.stop="openDictTypeDialog(row)" class="operation-button">
                <el-icon><Edit /></el-icon>
                {{ sysText('编辑') }}
              </el-button>
              <el-button type="danger" link size="small" @click.stop="handleDeleteDictType(row.id)" class="operation-button">
                <el-icon><Delete /></el-icon>
                {{ sysText('删除') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 字典类型分页 -->
      <el-pagination
        v-model:current-page="dictTypeQuery.pageNum"
        v-model:page-size="dictTypeQuery.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="dictTypeTotal"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end"
        @size-change="loadDictTypes"
        @current-change="loadDictTypes"
      />
    </el-card>

    <!-- 字典类型编辑对话框 -->
    <el-dialog
      v-model="dictTypeDialogVisible"
      :title="dictTypeDialogTitle"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="dictTypeFormRef"
        :model="dictTypeForm"
        :rules="dictTypeFormRules"
        label-width="100px"
      >
        <el-form-item :label="sysText('字典编码')" prop="dictCode">
          <el-input v-model="dictTypeForm.dictCode" :placeholder="sysText('请输入字典编码')" />
        </el-form-item>
        <el-form-item :label="sysText('字典名称')" prop="dictName">
          <el-input v-model="dictTypeForm.dictName" :placeholder="sysText('请输入字典名称')" />
        </el-form-item>
        <el-form-item :label="sysText('描述')" prop="description">
          <el-input
            v-model="dictTypeForm.description"
            type="textarea"
            :rows="3"
            :placeholder="sysText('请输入描述')"
          />
        </el-form-item>
        <el-form-item :label="sysText('状态')" prop="status">
          <el-radio-group v-model="dictTypeForm.status">
            <el-radio :value="1">{{ sysText('启用') }}</el-radio>
            <el-radio :value="0">{{ sysText('禁用') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="sysText('排序')" prop="sortNumber">
          <el-input-number v-model="dictTypeForm.sortNumber" :min="0" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button icon="Close" @click="dictTypeDialogVisible = false">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSaveDictType">{{ sysText('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- 字典项配置对话框 -->
    <el-dialog
      v-model="dictItemDialogVisible"
      :title="`${currentDictType?.dictName} - ${sysText('配置项')}`"
      width="1000px"
      :close-on-click-modal="false"
    >
      <div class="dict-item-dialog">
        <!-- 工具栏 -->
        <div class="toolbar">
          <el-button type="primary" @click="openDictItemFormDialog()">
            <el-icon><Plus /></el-icon>
            {{ sysText('新增字典项') }}
          </el-button>
        </div>

        <!-- 字典项列表 -->
        <el-table
          :data="dictItems"
          v-loading="itemLoading"
          border
          stripe
          style="width: 100%; margin-top: 16px"
        >
          <el-table-column prop="sortNumber" :label="sysText('排序')" width="65" align="center" />
          <el-table-column prop="itemCode" :label="sysText('项编码')" width="200" align="center" />
          <el-table-column prop="itemName" :label="sysText('项名称')" width="200" align="center" />
          <el-table-column prop="itemValue" :label="sysText('项值')" width="140" align="center" />
          <el-table-column prop="description" :label="sysText('描述')" show-overflow-tooltip align="center" />
          <el-table-column prop="status" :label="sysText('状态')" width="65" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? sysText('启用') : sysText('禁用') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="sysText('操作')" width="160" align="center" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click="openDictItemFormDialog(row)" class="operation-button">
                <el-icon><Edit /></el-icon>
                {{ sysText('编辑') }}
              </el-button>
              <el-button type="danger" link size="small" @click="handleDeleteDictItem(row.id)" class="operation-button">
                <el-icon><Delete /></el-icon>
                {{ sysText('删除') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <!-- 字典项编辑对话框 -->
    <el-dialog
      v-model="dictItemFormDialogVisible"
      :title="dictItemFormDialogTitle"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="dictItemFormRef"
        :model="dictItemForm"
        :rules="dictItemFormRules"
        label-width="100px"
      >
        <el-form-item :label="sysText('项编码')" prop="itemCode">
          <el-input v-model="dictItemForm.itemCode" :placeholder="sysText('请输入项编码')" />
        </el-form-item>
        <el-form-item :label="sysText('项名称')" prop="itemName">
          <el-input v-model="dictItemForm.itemName" :placeholder="sysText('请输入项名称')" />
        </el-form-item>
        <el-form-item :label="sysText('项值')" prop="itemValue">
          <el-input v-model="dictItemForm.itemValue" :placeholder="sysText('请输入项值')" />
        </el-form-item>
        <el-form-item :label="sysText('描述')" prop="description">
          <el-input
            v-model="dictItemForm.description"
            type="textarea"
            :rows="3"
            :placeholder="sysText('请输入描述')"
          />
        </el-form-item>
        <el-form-item :label="sysText('状态')" prop="status">
          <el-radio-group v-model="dictItemForm.status">
            <el-radio :value="1">{{ sysText('启用') }}</el-radio>
            <el-radio :value="0">{{ sysText('禁用') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="sysText('排序')" prop="sortNumber">
          <el-input-number v-model="dictItemForm.sortNumber" :min="0" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button icon="Close" @click="dictItemFormDialogVisible = false">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSaveDictItem">{{ sysText('确定') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Edit, Delete, Setting, Search, RefreshLeft } from '@element-plus/icons-vue'
import { dictApi, type DictType, type DictItem } from '@/modules/system/api/dict'

defineOptions({
  name: 'DictManagement'
})

// 数据
const loading = ref(false)
const itemLoading = ref(false)
const dictTypes = ref<DictType[]>([])
const dictItems = ref<DictItem[]>([])
const dictTypeTotal = ref(0)
const currentDictType = ref<DictType | null>(null)

// 字典类型查询条件
const dictTypeQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  dictCode: '',
  dictName: ''
})

// 字典类型对话框
const dictTypeDialogVisible = ref(false)
const dictTypeDialogTitle = ref(sysText('新增字典类型'))
const dictTypeFormRef = ref<FormInstance>()
const dictTypeForm = reactive({
  id: undefined as number | undefined,
  dictCode: '',
  dictName: '',
  description: '',
  status: 1,
  sortNumber: 0
})

// 字典项对话框
const dictItemDialogVisible = ref(false)
const dictItemFormDialogVisible = ref(false)
const dictItemFormDialogTitle = ref(sysText('新增字典项'))
const dictItemFormRef = ref<FormInstance>()
const dictItemForm = reactive({
  id: undefined as number | undefined,
  dictTypeId: 0,
  itemCode: '',
  itemName: '',
  itemValue: '',
  description: '',
  status: 1,
  sortNumber: 0
})

// 表单验证规则
const dictTypeFormRules: FormRules = {
  dictCode: [{ required: true, message: sysText('请输入字典编码'), trigger: 'blur' }],
  dictName: [{ required: true, message: sysText('请输入字典名称'), trigger: 'blur' }]
}

const dictItemFormRules: FormRules = {
  itemCode: [{ required: true, message: sysText('请输入项编码'), trigger: 'blur' }],
  itemName: [{ required: true, message: sysText('请输入项名称'), trigger: 'blur' }],
  itemValue: [{ required: true, message: sysText('请输入项值'), trigger: 'blur' }]
}

// 加载数据
const loadDictTypes = async () => {
  loading.value = true
  try {
    const data = await dictApi.getDictTypePage(dictTypeQuery) as any
    dictTypes.value = data.records
    dictTypeTotal.value = Number(data.total || 0)
  } catch (error) {
    showFailure(error, sysText('加载数据失败'))
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  dictTypeQuery.pageNum = 1
  loadDictTypes()
}

// 重置
const handleReset = () => {
  dictTypeQuery.dictCode = ''
  dictTypeQuery.dictName = ''
  dictTypeQuery.pageNum = 1
  loadDictTypes()
}

const loadDictItems = async () => {
  if (!currentDictType.value) return

  itemLoading.value = true
  try {
    const data = await dictApi.getDictItemsByTypeId(currentDictType.value.id)
    dictItems.value = (data as any)?.data || data
  } catch (error) {
    showFailure(error, sysText('加载字典项失败'))
  } finally {
    itemLoading.value = false
  }
}

// 选择字典类型
const selectDictType = (row: DictType) => {
  currentDictType.value = row
}

// 打开字典类型对话框
const openDictTypeDialog = (row?: DictType) => {
  if (row) {
    dictTypeDialogTitle.value = sysText('编辑字典类型')
    Object.assign(dictTypeForm, row)
  } else {
    dictTypeDialogTitle.value = sysText('新增字典类型')
    Object.assign(dictTypeForm, {
      id: undefined,
      dictCode: '',
      dictName: '',
      description: '',
      status: 1,
      sortNumber: 0
    })
  }
  dictTypeDialogVisible.value = true
}

// 保存字典类型
const handleSaveDictType = async () => {
  if (!dictTypeFormRef.value) return

  await dictTypeFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        if (dictTypeForm.id) {
          await dictApi.updateDictType({
            id: String(dictTypeForm.id),
            dictCode: dictTypeForm.dictCode,
            dictName: dictTypeForm.dictName,
            description: dictTypeForm.description,
            status: dictTypeForm.status,
            sortNumber: dictTypeForm.sortNumber
          })
          ElMessage.success(sysText('更新成功'))
        } else {
          await dictApi.createDictType(dictTypeForm)
          ElMessage.success(sysText('创建成功'))
        }
        dictTypeDialogVisible.value = false
        loadDictTypes()
      } catch (error: any) {
        showFailure(error, sysText('操作失败'))
      }
    }
  })
}

// 删除字典类型
const handleDeleteDictType = (id: string) => {
  ElMessageBox.confirm(sysText('确定要删除该字典类型吗？'), sysText('提示'), {
    type: 'warning'
  }).then(async () => {
    try {
      await dictApi.deleteDictType(id)
      ElMessage.success(sysText('删除成功'))
      loadDictTypes()
    } catch (error: any) {
      showFailure(error, sysText('删除失败'))
    }
  })
}

// 打开字典项配置对话框
const openDictItemDialog = (row: DictType) => {
  currentDictType.value = row
  dictItemDialogVisible.value = true
  loadDictItems()
}

// 打开字典项编辑对话框
const openDictItemFormDialog = (row?: DictItem) => {
  if (!currentDictType.value) return

  if (row) {
    dictItemFormDialogTitle.value = sysText('编辑字典项')
    Object.assign(dictItemForm, row)
  } else {
    dictItemFormDialogTitle.value = sysText('新增字典项')
    Object.assign(dictItemForm, {
      id: undefined,
      dictTypeId: currentDictType.value.id,
      itemCode: '',
      itemName: '',
      itemValue: '',
      description: '',
      status: 1,
      sortNumber: 0
    })
  }
  dictItemFormDialogVisible.value = true
}

// 保存字典项
const handleSaveDictItem = async () => {
  if (!dictItemFormRef.value) return

  await dictItemFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        if (dictItemForm.id) {
          await dictApi.updateDictItem({
            id: String(dictItemForm.id),
            itemCode: dictItemForm.itemCode,
            itemName: dictItemForm.itemName,
            itemValue: dictItemForm.itemValue,
            description: dictItemForm.description,
            status: dictItemForm.status,
            sortNumber: dictItemForm.sortNumber
          })
          ElMessage.success(sysText('更新成功'))
        } else {
          await dictApi.createDictItem({
            ...dictItemForm,
            dictTypeId: String(dictItemForm.dictTypeId)
          })
          ElMessage.success(sysText('创建成功'))
        }
        dictItemFormDialogVisible.value = false
        loadDictItems()
      } catch (error: any) {
        showFailure(error, sysText('操作失败'))
      }
    }
  })
}

// 删除字典项
const handleDeleteDictItem = (id: string) => {
  ElMessageBox.confirm(sysText('确定要删除该字典项吗？'), sysText('提示'), {
    type: 'warning'
  }).then(async () => {
    try {
      await dictApi.deleteDictItem(id)
      ElMessage.success(sysText('删除成功'))
      loadDictItems()
    } catch (error: any) {
      showFailure(error, sysText('删除失败'))
    }
  })
}

onMounted(() => {
  loadDictTypes()
})
</script>

<style scoped lang="scss">
.dict-management {
  .search-card {
    :deep(.el-card__body) {
      padding: 8px 12px;
    }

    .search-form-wrapper {
      display: flex;
      align-items: flex-start;
      gap: 8px;

      .search-form {
        flex: 1;
        min-width: 0;

        :deep(.el-form) {
          display: flex;
          flex-wrap: wrap;
        }

        :deep(.el-form-item) {
          margin-bottom: 10px;
          margin-right: 10px;
        }
      }

      .search-actions {
        display: flex;
        align-items: flex-start;
        gap: 8px;
        flex-shrink: 0;
      }
    }

    .button-bar {
      margin-top: 1px;
      padding-top: 8px;
      border-top: 1px solid #ebeef5;
      display: flex;
      gap: 8px;
    }
  }

  .table-card {
    :deep(.el-card__body) {
      padding: 8px 12px;
    }

    :deep(.el-pagination) {
      display: flex !important;
      justify-content: flex-end;
      margin-top: 16px;
    }

    :deep(.el-table) {
      .el-table__row {
        cursor: pointer;

        &:hover {
          background-color: #f5f7fa;
        }
      }
    }
  }

  // 操作按钮样式优化
  :deep(.operation-button) {
    padding: 0 4px !important;
    margin: 0 2px;
    font-size: 12px;
    white-space: nowrap;
  }

  .dict-item-dialog {
    max-height: 500px;
    overflow-y: auto;
  }
}
</style>
