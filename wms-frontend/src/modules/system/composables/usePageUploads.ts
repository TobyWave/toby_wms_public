import { showFailure } from '@/utils/requestError'
import { reactive, onScopeDispose } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadGeneralFile, uploadGeneralImage } from '@/api/upload'
import { authedSrc, downloadAuthed, dropPreviewLease, isProtectedUploadPath, rememberPreviewLease } from '@/utils/authedMedia'
import { removeFileField, removeImageField } from '@/views/system/uploadListRemove'

export function usePageUploads(editForm: Record<string, any>, detailEditForm: Record<string, any>) {
  const uploadFileLists = reactive<Record<string, any[]>>({})
  let resetVersion = 0

  // 从URL提取文件名
  const getFileNameFromUrl = (url: string) => {
    if (!url) return ''
    const parts = url.split('/')
    return parts[parts.length - 1]
  }

  // 获取字段对应的文件列表
  const getFileList = (field: string) => {
    return uploadFileLists[field] || []
  }

  // 获取字段对应的图片文件列表
  const imagePreviewUrl: Record<string, string> = reactive({})
  const imagePreviewSource: Record<string, string> = reactive({})
  const imagePreviewLease: Record<string, { release: () => void } | undefined> = {}

  function previewLeaseState() {
    return { leases: imagePreviewLease, source: imagePreviewSource, urls: imagePreviewUrl }
  }

  function rememberImagePreview(key: string, storagePath: string) {
    rememberPreviewLease(previewLeaseState(), key, storagePath)
  }

  function dropImagePreview(key: string) {
    dropPreviewLease(previewLeaseState(), key)
  }

  function previewEntries(key: string, storagePath: string) {
    if (imagePreviewSource[key] !== storagePath) rememberImagePreview(key, storagePath)
    return [{ name: getFileNameFromUrl(storagePath), url: imagePreviewUrl[key] || '' }]
  }

  const getImageFileList = (field: string) => {
    if (editForm[field]) {
      return previewEntries(field, String(editForm[field]))
    }
    return uploadFileLists[field] || []
  }

  // 从表文件列表
  const getDetailFileList = (field: string) => {
    const list = uploadFileLists[`detail_${field}`] || []
    if (detailEditForm[field] && !list.find(f => f.url === detailEditForm[field])) {
      return [{ name: getFileNameFromUrl(detailEditForm[field]), url: authedSrc(detailEditForm[field]) }]
    }
    return list
  }

  // 从表图片文件列表
  const getDetailImageFileList = (field: string) => {
    const key = `detail_${field}`
    if (detailEditForm[field]) {
      return previewEntries(key, String(detailEditForm[field]))
    }
    return uploadFileLists[key] || []
  }

  // 文件验证
  const validateFile = (file: any, type: 'file' | 'image') => {
    if (type === 'image') {
      const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
      if (!allowedTypes.includes(file.raw?.type)) {
        return { valid: false, message: '只支持 JPG、PNG、GIF、WEBP 格式的图片' }
      }
      const maxSize = 5 * 1024 * 1024
      if (file.raw?.size > maxSize) {
        return { valid: false, message: '图片大小不能超过 5MB' }
      }
    } else {
      // 通用文件验证
      const maxSize = 10 * 1024 * 1024
      if (file.raw?.size > maxSize) {
        return { valid: false, message: '文件大小不能超过 10MB' }
      }
    }
    return { valid: true }
  }

  function handlers(form: Record<string, any>, detail: boolean) {
    const listKey = (field: string) => detail ? `detail_${field}` : field

    const change = (type: 'file' | 'image') => async (field: string, file: { raw?: File }) => {
      if (!file.raw) return
      const validation = validateFile(file, type)
      if (!validation.valid) {
        ElMessage.error(validation.message)
        return
      }

      const key = listKey(field)
      const label = type === 'image' ? '图片' : '文件'
      const version = resetVersion
      try {
        const response = type === 'image'
          ? await uploadGeneralImage(file.raw)
          : await uploadGeneralFile(file.raw, 'documents')
        // 切换记录或离开页面后，旧上传不能再写入表单或创建预览。
        if (version !== resetVersion) return
        form[field] = response.url
        uploadFileLists[key] = [{ name: response.filename, url: response.url }]
        if (type === 'image') rememberImagePreview(key, response.url)
        ElMessage.success(label + '上传成功')
      } catch (error: any) {
        if (version === resetVersion) showFailure(error, label + '上传失败')
      }
    }

    function removeFile(field: string, file: { uid?: unknown }) {
      removeFileField(uploadFileLists, listKey(field), file, () => { form[field] = '' })
    }

    function removeImage(field: string, file: { uid?: unknown }) {
      removeImageField(uploadFileLists, listKey(field), file, dropImagePreview, () => { form[field] = '' })
    }

    return { changeFile: change('file'), changeImage: change('image'), removeFile, removeImage }
  }

  const main = handlers(editForm, false)
  const detail = handlers(detailEditForm, true)

  // 清空上传文件列表
  const resetUploadFileLists = () => {
    resetVersion++
    Object.keys(imagePreviewSource).forEach(key => dropImagePreview(key))
    Object.keys(uploadFileLists).forEach(key => {
      delete uploadFileLists[key]
    })
  }

  // 文件下载
  const downloadFile = async (url: string) => {
    if (!url) return
    if (isProtectedUploadPath(url)) {
      await downloadAuthed(url, getFileNameFromUrl(url))
      return
    }
    window.open(url, '_blank')
  }

  onScopeDispose(resetUploadFileLists)

  return {
    uploadFileLists, getFileNameFromUrl, getFileList, getImageFileList, getDetailFileList, getDetailImageFileList,
    handleFileChange: main.changeFile,
    handleImageChange: main.changeImage,
    handleFileRemove: main.removeFile,
    handleImageRemove: main.removeImage,
    handleDetailFileChange: detail.changeFile,
    handleDetailImageChange: detail.changeImage,
    handleDetailFileRemove: detail.removeFile,
    handleDetailImageRemove: detail.removeImage,
    resetUploadFileLists, downloadFile
  }
}
