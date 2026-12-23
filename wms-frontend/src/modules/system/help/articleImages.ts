import type { HelpDoc } from './helpTypes'

export type HelpImageItem = NonNullable<HelpDoc['images']>[number]
export type HelpImageMime = 'image/png' | 'image/jpeg'
export type HelpImageError = 'type' | 'size' | 'dim' | 'invalid'

export const HELP_IMAGE_MAX = 4
export const HELP_CAPTION_MAX = 200
export const HELP_IMAGE_BYTES = 1_048_576
export const HELP_IMAGE_DIM = 4096
export const HELP_IMAGE_URL_MAX = 1_398_130

const PNG_PREFIX = 'data:image/png;base64,'
const JPEG_PREFIX = 'data:image/jpeg;base64,'

export function helpImageList(doc: HelpDoc): HelpImageItem[] {
  return Array.isArray(doc.images) ? doc.images : []
}

export function clipCaption(value: string): string {
  return value.length > HELP_CAPTION_MAX ? value.slice(0, HELP_CAPTION_MAX) : value
}

export function addHelpImage(list: HelpImageItem[], image: HelpImageItem): HelpImageItem[] | null {
  if (list.length >= HELP_IMAGE_MAX) return null
  if (!isSafeHelpImageUrl(image.dataUrl)) return null
  return [...list, { caption: clipCaption(image.caption), dataUrl: image.dataUrl }]
}

export function removeHelpImage(list: HelpImageItem[], index: number): HelpImageItem[] {
  if (index < 0 || index >= list.length) return list.slice()
  return list.filter((_, itemIndex) => itemIndex !== index)
}

export function patchHelpImage(
  list: HelpImageItem[],
  index: number,
  patch: Partial<HelpImageItem>
): HelpImageItem[] {
  if (index < 0 || index >= list.length) return list.slice()
  return list.map((item, itemIndex) => {
    if (itemIndex !== index) return { caption: item.caption, dataUrl: item.dataUrl }
    const dataUrl = patch.dataUrl ?? item.dataUrl
    return {
      caption: clipCaption(patch.caption ?? item.caption),
      dataUrl: isSafeHelpImageUrl(dataUrl) ? dataUrl : item.dataUrl
    }
  })
}

export function readableHelpImages(list: HelpImageItem[]): HelpImageItem[] {
  return list
    .filter(item => isSafeHelpImageUrl(item.dataUrl))
    .map(item => ({ caption: item.caption.trim(), dataUrl: item.dataUrl }))
}

export function isSafeHelpImageUrl(url: string): boolean {
  if (!url || url.length > HELP_IMAGE_URL_MAX) return false
  const mime = mimeFromDataUrl(url)
  if (!mime) return false
  const bytes = decodeBase64(url.slice(url.indexOf(',') + 1))
  if (!bytes) return false
  return inspectHelpImageBytes(bytes, mime) === null
}

export function inspectHelpImageBytes(bytes: Uint8Array, mime: HelpImageMime): HelpImageError | null {
  if (bytes.byteLength > HELP_IMAGE_BYTES) return 'size'
  const kind = sniffMime(bytes)
  if (!kind || kind !== mime) return 'type'
  const size = kind === 'image/png' ? pngSize(bytes) : jpegSize(bytes)
  if (!size || size.width < 1 || size.height < 1) return 'invalid'
  if (size.width > HELP_IMAGE_DIM || size.height > HELP_IMAGE_DIM) return 'dim'
  return null
}

export async function readHelpImageFile(file: File): Promise<
  { ok: true; dataUrl: string } | { ok: false; error: HelpImageError }
> {
  if (file.size > HELP_IMAGE_BYTES) return { ok: false, error: 'size' }
  const declared = declaredMime(file.type)
  if (file.type && !declared) return { ok: false, error: 'type' }
  const bytes = new Uint8Array(await file.arrayBuffer())
  const mime = sniffMime(bytes)
  if (!mime || (declared && declared !== mime)) return { ok: false, error: 'type' }
  const problem = inspectHelpImageBytes(bytes, mime)
  if (problem) return { ok: false, error: problem }
  return { ok: true, dataUrl: bytesToDataUrl(bytes, mime) }
}

function declaredMime(type: string): HelpImageMime | null {
  if (type === 'image/png') return 'image/png'
  if (type === 'image/jpeg') return 'image/jpeg'
  return null
}

function mimeFromDataUrl(url: string): HelpImageMime | null {
  if (url.startsWith(PNG_PREFIX)) return 'image/png'
  if (url.startsWith(JPEG_PREFIX)) return 'image/jpeg'
  return null
}

function sniffMime(bytes: Uint8Array): HelpImageMime | null {
  if (bytes.length >= 8 &&
    bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47 &&
    bytes[4] === 0x0d && bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a) {
    return 'image/png'
  }
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return 'image/jpeg'
  }
  return null
}

function pngSize(bytes: Uint8Array): { width: number; height: number } | null {
  if (bytes.length < 24) return null
  if (bytes[12] !== 0x49 || bytes[13] !== 0x48 || bytes[14] !== 0x44 || bytes[15] !== 0x52) return null
  return { width: readUint32(bytes, 16), height: readUint32(bytes, 20) }
}

function jpegSize(bytes: Uint8Array): { width: number; height: number } | null {
  let offset = 2
  while (offset + 8 < bytes.length) {
    if (bytes[offset] !== 0xff) return null
    const marker = bytes[offset + 1]
    if (marker === 0xd8 || marker === 0xd9) {
      offset += 2
      continue
    }
    if (marker === 0x01 || (marker >= 0xd0 && marker <= 0xd7)) {
      offset += 2
      continue
    }
    const length = (bytes[offset + 2] << 8) | bytes[offset + 3]
    if (length < 2 || offset + 2 + length > bytes.length) return null
    if (isSofMarker(marker)) {
      return {
        height: (bytes[offset + 5] << 8) | bytes[offset + 6],
        width: (bytes[offset + 7] << 8) | bytes[offset + 8]
      }
    }
    offset += 2 + length
  }
  return null
}

function isSofMarker(marker: number): boolean {
  return marker >= 0xc0 && marker <= 0xcf && marker !== 0xc4 && marker !== 0xc8 && marker !== 0xcc
}

function readUint32(bytes: Uint8Array, offset: number): number {
  return ((bytes[offset] << 24) | (bytes[offset + 1] << 16) | (bytes[offset + 2] << 8) | bytes[offset + 3]) >>> 0
}

function decodeBase64(value: string): Uint8Array | null {
  try {
    const binary = atob(value)
    const bytes = new Uint8Array(binary.length)
    for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i)
    return bytes
  } catch {
    return null
  }
}

function bytesToDataUrl(bytes: Uint8Array, mime: HelpImageMime): string {
  let binary = ''
  const chunk = 0x8000
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunk))
  }
  return `data:${mime};base64,${btoa(binary)}`
}
