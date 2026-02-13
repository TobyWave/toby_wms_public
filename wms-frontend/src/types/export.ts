export interface ExportTaskWSMessage {
  messageType: 'task_created' | 'task_completed' | 'task_failed'
  task: ExportTaskResponse
  pendingCount?: number
  message?: string
}

export interface ExportTaskResponse {
  id: number
  taskName: string
  menuId: number
  menuName?: string
  exportMode: string
  totalCount: number
  exportedCount: number
  status: string
  statusDesc: string
  filePath?: string
  errorMessage?: string
  createdBy?: string
  createdTime?: string
  startTime?: string
  endTime?: string
  progress: number
  downloadUrl?: string
}
