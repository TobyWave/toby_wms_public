type UploadListItem = { uid?: unknown }

export function removeImageField(
  lists: Record<string, UploadListItem[] | undefined>,
  key: string,
  file: { uid?: unknown },
  dropPreview: (key: string) => void,
  clearField: () => void
) {
  lists[key] = (lists[key] || []).filter(item => item.uid !== file.uid)
  dropPreview(key)
  clearField()
}

export function removeFileField(
  lists: Record<string, UploadListItem[] | undefined>,
  key: string,
  file: { uid?: unknown },
  clearField: () => void
) {
  lists[key] = (lists[key] || []).filter(item => item.uid !== file.uid)
  clearField()
}
