import { onUnmounted, ref, watch, type Ref } from 'vue'
import request from '@/utils/request'

type CacheEntry = {
  id: number
  refs: number
  promise: Promise<string> | null
  objectUrl: string | null
}

const cache = new Map<string, CacheEntry>()
let nextEntryId = 1
const mediaRevision = ref(0)
let uploadPrefix = '/uploads'
let maxIdle = 32

export function resetAuthedMediaForTests() {
  for (const entry of cache.values()) {
    if (entry.objectUrl) URL.revokeObjectURL(entry.objectUrl)
  }
  cache.clear()
  mediaRevision.value = 0
  uploadPrefix = '/uploads'
  maxIdle = 32
}

export function setUploadUrlPrefix(prefix: string | null | undefined) {
  if (!prefix || !prefix.trim()) {
    uploadPrefix = '/uploads'
    return
  }
  let value = prefix.trim().replace(/\\/g, '/')
  if (value.includes('..') || value.includes(':') || !value.startsWith('/')) {
    uploadPrefix = '/uploads'
    return
  }
  while (value.length > 1 && value.endsWith('/')) {
    value = value.slice(0, -1)
  }
  uploadPrefix = value
}

export function setMediaCacheLimit(limit: number) {
  maxIdle = Math.max(0, limit)
  evictIdle()
}

export function isProtectedUploadPath(path: string | null | undefined): boolean {
  if (!path) return false
  if (path.startsWith('blob:') || path.startsWith('data:')) return false
  const clean = path.split('?')[0].replace(/\\/g, '/')
  if (clean.includes('/file/content')) return true
  const prefix = uploadPrefix
  const bare = prefix.startsWith('/') ? prefix.slice(1) : prefix
  return clean === prefix
    || clean.startsWith(`${prefix}/`)
    || clean.includes(`${prefix}/`)
    || clean === bare
    || clean.startsWith(`${bare}/`)
}

export function uploadContentPath(path: string): string {
  const query = path.indexOf('?')
  if (query >= 0 && path.slice(0, query).includes('/file/content')) {
    return new URLSearchParams(path.slice(query + 1)).get('path') || ''
  }
  let clean = path.split('?')[0].replace(/\\/g, '/')
  const prefix = uploadPrefix
  const marker = `${prefix}/`
  const index = clean.indexOf(marker)
  if (index >= 0) return clean.substring(index + marker.length)
  const bare = `${prefix.startsWith('/') ? prefix.slice(1) : prefix}/`
  if (clean.startsWith(bare)) return clean.substring(bare.length)
  return clean.replace(/^\/+/, '')
}

async function fetchBlob(path: string): Promise<Blob> {
  const data: unknown = await request<Blob>({
    url: '/file/content',
    method: 'get',
    params: { path: uploadContentPath(path) },
    responseType: 'blob'
  })
  if (!(data instanceof Blob)) {
    throw new Error('文件内容不是二进制')
  }
  return data
}

function touch(path: string, entry: CacheEntry) {
  cache.delete(path)
  cache.set(path, entry)
}

function isIdle(entry: CacheEntry) {
  return entry.refs === 0 && !!entry.objectUrl && !entry.promise
}

function evictIdle() {
  let idle = 0
  for (const entry of cache.values()) {
    if (isIdle(entry)) idle += 1
  }
  for (const [path, entry] of [...cache.entries()]) {
    if (idle <= maxIdle) break
    if (!isIdle(entry)) continue
    URL.revokeObjectURL(entry.objectUrl as string)
    cache.delete(path)
    idle -= 1
    mediaRevision.value += 1
  }
}

export function peekAuthedObjectUrl(path: string | null | undefined): string {
  if (!path) return ''
  return cache.get(path)?.objectUrl || ''
}

export async function acquire(path: string): Promise<string> {
  if (!isProtectedUploadPath(path)) return path
  let entry = cache.get(path)
  if (!entry) {
    entry = { id: nextEntryId++, refs: 0, promise: null, objectUrl: null }
    cache.set(path, entry)
  }
  entry.refs += 1
  if (entry.objectUrl) {
    touch(path, entry)
    return entry.objectUrl
  }
  if (!entry.promise) {
    const current = entry
    current.promise = fetchBlob(path).then((blob) => {
      const url = URL.createObjectURL(blob)
      if (cache.get(path) !== current) {
        URL.revokeObjectURL(url)
        return ''
      }
      current.promise = null
      if (current.refs <= 0) {
        URL.revokeObjectURL(url)
        cache.delete(path)
        mediaRevision.value += 1
        return ''
      }
      current.objectUrl = url
      touch(path, current)
      evictIdle()
      mediaRevision.value += 1
      return url
    }).catch((error) => {
      if (cache.get(path) === current) {
        current.promise = null
        cache.delete(path)
      }
      throw error
    })
  }
  return entry.promise ?? Promise.reject(new Error('媒体加载失败'))
}

export function peekMediaRefs(path: string) {
  return cache.get(path)?.refs ?? 0
}

export function acquireLease(path: string): { promise: Promise<string>; release: () => void } {
  let released = false
  const promise = acquire(path)
  const entry = cache.get(path)
  const entryId = entry?.id
  return {
    promise,
    release() {
      if (released) return
      released = true
      if (!entry || entry.id !== entryId || cache.get(path) !== entry) return
      release(path)
    }
  }
}

type PreviewLease = { release: () => void }

export function rememberPreviewLease(state: {
  leases: Record<string, PreviewLease | undefined>
  source: Record<string, string>
  urls: Record<string, string>
}, key: string, storagePath: string) {
  state.leases[key]?.release()
  delete state.leases[key]
  state.urls[key] = ''
  state.source[key] = storagePath
  if (!storagePath || !isProtectedUploadPath(storagePath)) {
    state.urls[key] = storagePath || ''
    return
  }
  const lease = acquireLease(storagePath)
  state.leases[key] = lease
  void lease.promise.then((url) => {
    if (state.source[key] === storagePath && state.leases[key] === lease) {
      state.urls[key] = url
    } else {
      lease.release()
    }
  }).catch(() => {
    lease.release()
  })
}

export function dropPreviewLease(state: {
  leases: Record<string, PreviewLease | undefined>
  source: Record<string, string>
  urls: Record<string, string>
}, key: string) {
  state.leases[key]?.release()
  delete state.leases[key]
  delete state.source[key]
  delete state.urls[key]
}

export function release(path: string | null | undefined) {
  if (!path || !isProtectedUploadPath(path)) return
  const entry = cache.get(path)
  if (!entry) return
  entry.refs = Math.max(0, entry.refs - 1)
  if (entry.refs > 0 || entry.promise) return
  if (!entry.objectUrl) {
    cache.delete(path)
    return
  }
  evictIdle()
}

export async function downloadAuthed(path: string, filename?: string) {
  if (!path) return
  if (!isProtectedUploadPath(path)) {
    window.open(path, '_blank')
    return
  }
  const blob = await fetchBlob(path)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || path.split('/').pop() || 'download'
  link.click()
  URL.revokeObjectURL(url)
}

export function authedSrc(path: string | null | undefined): string {
  void mediaRevision.value
  if (!path) return ''
  if (!isProtectedUploadPath(path)) return path
  return cache.get(path)?.objectUrl || ''
}

export function useAuthedMediaScope() {
  const held = new Set<string>()

  function retain(paths: Array<string | null | undefined>) {
    const next = new Set<string>()
    for (const path of paths) {
      if (path && isProtectedUploadPath(path)) next.add(path)
    }
    for (const path of held) {
      if (!next.has(path)) {
        release(path)
        held.delete(path)
      }
    }
    for (const path of next) {
      if (held.has(path)) continue
      held.add(path)
      void acquire(path).catch(() => {
        held.delete(path)
      })
    }
  }

  function releaseAll() {
    for (const path of held) release(path)
    held.clear()
  }

  onUnmounted(releaseAll)
  return { retain, releaseAll }
}

export function useAuthedSrc(source: Ref<string | null | undefined>) {
  const display = ref('')
  let current = ''

  watch(source, async (value) => {
    const next = value ?? ''
    if (current && current !== next) {
      release(current)
      current = ''
    }
    if (!next) {
      display.value = ''
      return
    }
    if (!isProtectedUploadPath(next)) {
      display.value = next
      return
    }
    current = next
    try {
      const url = await acquire(next)
      if (current === next) display.value = url
    } catch {
      if (current === next) {
        display.value = ''
        current = ''
      }
    }
  }, { immediate: true })

  onUnmounted(() => {
    if (current) release(current)
    current = ''
  })

  return display
}
