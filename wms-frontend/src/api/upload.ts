import request from '@/utils/request'

export interface UploadResponse {
  url: string
  filename: string
  size: number
}

/**
 * 上传单个文件
 */
export function uploadFile(file: File, onProgress?: (percent: number) => void): Promise<UploadResponse> {
  const formData = new FormData()
  formData.append('file', file)

  return request({
    url: '/file/avatar',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    onUploadProgress: (progressEvent) => {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}

/**
 * 上传头像
 */
export function uploadAvatar(file: File, onProgress?: (percent: number) => void): Promise<string> {
  return uploadFile(file, onProgress).then(res => res.url)
}

/**
 * 通用文件上传
 * @param file 上传的文件
 * @param category 文件分类（documents/images/general等）
 * @param onProgress 上传进度回调
 */
export function uploadGeneralFile(
  file: File,
  category: string = 'general',
  onProgress?: (percent: number) => void
): Promise<UploadResponse> {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('category', category)

  return request({
    url: '/file/upload/file',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    onUploadProgress: (progressEvent) => {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}

/**
 * 通用图片上传
 * @param file 上传的图片文件
 * @param onProgress 上传进度回调
 */
export function uploadGeneralImage(
  file: File,
  onProgress?: (percent: number) => void
): Promise<UploadResponse> {
  const formData = new FormData()
  formData.append('file', file)

  return request({
    url: '/file/upload/image',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    onUploadProgress: (progressEvent) => {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}
