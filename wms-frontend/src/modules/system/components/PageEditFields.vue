<template>
  <el-form-item
    v-for="col in columns"
    :key="col.field"
    :label="(col.isHidden || col.hiddenInForm) ? '' : label(col)"
    :prop="col.field"
    v-show="!(col.isHidden || col.hiddenInForm)"
  >
    <!-- 密码框 -->
    <el-input
      v-if="col.controlTypeCode === 'ControlType_Password'"
      v-model="editForm[col.field]"
      type="password"
      :placeholder="detail ? t('message.inputPlaceholder', { field: label(col) }) : dialogMode === 'edit' ? sysText('不修改请留空') : sysText('请输入密码')"
      :disabled="(!detail && col.isReadonly) || dialogMode === 'view'"
      show-password
    />
    <!-- 文本框 -->
    <el-input
      v-else-if="col.controlTypeCode === 'ControlType_String'"
      :placeholder="detail ? t('message.inputPlaceholder', { field: label(col) }) : undefined"
      v-model="editForm[col.field]"
      :disabled="col.isReadonly || dialogMode === 'view'"
    />
    <!-- 数字框 -->
    <el-input-number
      v-else-if="col.controlTypeCode === 'ControlType_Number'"
      v-model="editForm[col.field]"
      :disabled="col.isReadonly || dialogMode === 'view'"
      style="width: 100%"
    />
    <!-- 下拉框（仅当控件类型是下拉框且配置了数据源时） -->
    <el-select
      v-else-if="col.controlTypeCode === 'ControlType_Select' && (detail || col.dataSource)"
      v-model="editForm[col.field]"
      :placeholder="t('message.selectPlaceholder', { field: label(col) })"
      :disabled="(!detail && col.isReadonly) || dialogMode === 'view'"
      clearable
      style="width: 100%"
    >
      <el-option
        v-for="item in options(col.field, detailIndex)"
        :key="item.id"
        :label="item.text"
        :value="item.id"
      />
    </el-select>
    <!-- 多选下拉框 -->
    <el-select
      v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && (detail || col.dataSource)"
      v-model="editForm[col.field]"
      :placeholder="t('message.selectPlaceholder', { field: label(col) })"
      :disabled="(!detail && col.isReadonly) || dialogMode === 'view'"
      clearable
      multiple
      :collapse-tags="!detail"
      :collapse-tags-tooltip="!detail"
      style="width: 100%"
    >
      <el-option
        v-for="item in options(col.field, detailIndex)"
        :key="item.id"
        :label="item.text"
        :value="item.id"
      />
    </el-select>
    <!-- 树形下拉 / 树形多选 -->
    <TreeSelectInput
      v-else-if="(col.controlTypeCode === 'ControlType_TreeSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && (detail || col.dataSource)"
      v-model="editForm[col.field]"
      :options="options(col.field, detailIndex)"
      :multiple="col.controlTypeCode === 'ControlType_MultiTreeSelect'"
      :collapse-tags="!detail"
      :collapse-tags-tooltip="!detail"
      :check-strictly="col.treeCheckStrictly"
      :default-expand-all="col.treeDefaultExpandAll"
      :placeholder="t('message.selectPlaceholder', { field: label(col) })"
      :disabled="(!detail && col.isReadonly) || dialogMode === 'view'"
    />
    <!-- 颜色选择 -->
    <ColorFieldInput
      v-else-if="col.controlTypeCode === 'ControlType_Color'"
      v-model="editForm[col.field]"
      :disabled="col.isReadonly || dialogMode === 'view'"
    />
    <!-- 布尔值使用 switch -->
    <el-switch
      v-else-if="col.controlTypeCode === 'ControlType_Boolean' "
      v-model="editForm[col.field]"
      :active-value="!detail && typeof editForm[col.field] === 'string' ? '1' : 1"
      :inactive-value="!detail && typeof editForm[col.field] === 'string' ? '0' : 0"
      :disabled="(!detail && col.isReadonly) || dialogMode === 'view'"
    />
    <!-- 日期 -->
    <el-date-picker
      v-else-if="col.controlTypeCode === 'ControlType_Date'"
      v-model="editForm[col.field]"
      type="date"
      :placeholder="detail ? t('message.selectPlaceholder', { field: label(col) }) : undefined"
      value-format="YYYY-MM-DD"
      :disabled="col.isReadonly || dialogMode === 'view'"
      style="width: 100%"
    />
    <!-- 日期时间 -->
    <el-date-picker
      v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
      v-model="editForm[col.field]"
      type="datetime"
      :placeholder="detail ? t('message.selectPlaceholder', { field: label(col) }) : undefined"
      value-format="YYYY-MM-DD HH:mm:ss"
      :disabled="col.isReadonly || dialogMode === 'view'"
      style="width: 100%"
    />
    <!-- 文件上传控件 -->
    <div v-else-if="col.controlTypeCode === 'ControlType_FileUpload'" class="file-upload-wrapper">
      <el-upload
        :disabled="col.isReadonly || dialogMode === 'view'"
        :show-file-list="true"
        :on-remove="(file: any) => (detail ? uploads.handleDetailFileRemove : uploads.handleFileRemove)(col.field, file)"
        :on-change="(file: any) => (detail ? uploads.handleDetailFileChange : uploads.handleFileChange)(col.field, file)"
        :file-list="(detail ? uploads.getDetailFileList : uploads.getFileList)(col.field)"
        :auto-upload="false"
        class="file-upload-control"
      >
        <el-button type="primary" size="small">
          <el-icon><Upload /></el-icon>
          选择文件
        </el-button>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、Word、Excel、TXT 等格式，不超过 10MB
          </div>
        </template>
      </el-upload>
    </div>
    <!-- 图片上传控件 -->
    <div v-else-if="col.controlTypeCode === 'ControlType_ImageUpload'" class="image-upload-wrapper">
      <el-upload
        :disabled="col.isReadonly || dialogMode === 'view'"
        :show-file-list="true"
        :on-remove="(file: any) => (detail ? uploads.handleDetailImageRemove : uploads.handleImageRemove)(col.field, file)"
        :on-change="(file: any) => (detail ? uploads.handleDetailImageChange : uploads.handleImageChange)(col.field, file)"
        :file-list="(detail ? uploads.getDetailImageFileList : uploads.getImageFileList)(col.field)"
        :auto-upload="false"
        list-type="picture-card"
        accept="image/*"
        class="image-upload-control"
      >
        <el-icon><Plus /></el-icon>
        <template #tip>
          <div class="el-upload__tip">
            支持 JPG、PNG、GIF、WEBP 格式，不超过 5MB
          </div>
        </template>
      </el-upload>
    </div>
    <!-- 默认文本框 -->
    <el-input
      v-else-if="detail"
      v-model="editForm[col.field]"
      :placeholder="t('message.inputPlaceholder', { field: label(col) })"
      :disabled="dialogMode === 'view'"
    />
    <FieldRemark :text="col.remark" />
  </el-form-item>
</template>

<script setup lang="ts">
import FieldRemark from '@/modules/system/components/FieldRemark.vue'
import { computed } from 'vue'
import { sysText } from '@/locales/systemText'
import { useI18n } from 'vue-i18n'
import type { usePageUploads } from '../composables/usePageUploads'
import ColorFieldInput from './ColorFieldInput.vue'
import TreeSelectInput from './TreeSelectInput.vue'

const props = defineProps<{
  columns: any[]
  editForm: Record<string, any>
  dialogMode: 'add' | 'edit' | 'view'
  detailIndex?: number
  label: (col: any) => string
  options: (field: string, index?: number) => any[]
  uploads: ReturnType<typeof usePageUploads>
}>()
const detail = computed(() => props.detailIndex != null)
const { t } = useI18n()
</script>

<style scoped lang="scss">
.file-upload-wrapper,
.image-upload-wrapper {
  width: 100%;
}
</style>
