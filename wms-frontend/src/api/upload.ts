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
