import { describe, expect, it } from 'vitest'
import {
  HELP_IMAGE_MAX,
  addHelpImage,
  inspectHelpImageBytes,
  isSafeHelpImageUrl,
  patchHelpImage,
  readHelpImageFile,
  readableHelpImages,
  removeHelpImage
} from './articleImages'

const PNG_1X1 = Uint8Array.from(atob(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=='
), char => char.charCodeAt(0))

function pngDataUrl(bytes = PNG_1X1) {
  let binary = ''
  for (const value of bytes) binary += String.fromCharCode(value)
  return 'data:image/png;base64,' + btoa(binary)
}

function oversizedPng() {
  const bytes = PNG_1X1.slice()
  bytes[16] = 0
  bytes[17] = 0
  bytes[18] = 0x10
  bytes[19] = 0x01
  return bytes
}

const JPEG_1X1 = Uint8Array.from([
  0xff, 0xd8, 0xff, 0xc0, 0x00, 0x0b, 0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xff, 0xd9
])

describe('帮助截图', () => {
  it('只接受 PNG/JPEG dataUrl，拒绝脚本和超尺寸图', () => {
    expect(isSafeHelpImageUrl(pngDataUrl())).toBe(true)
    expect(isSafeHelpImageUrl('javascript:alert(1)')).toBe(false)
    expect(isSafeHelpImageUrl('data:text/html;base64,PHNjcmlwdD4=')).toBe(false)
    expect(inspectHelpImageBytes(oversizedPng(), 'image/png')).toBe('dim')
    expect(inspectHelpImageBytes(JPEG_1X1, 'image/jpeg')).toBeNull()
    expect(inspectHelpImageBytes(JPEG_1X1, 'image/png')).toBe('type')
    expect(readableHelpImages([
      { caption: ' 查询 ', dataUrl: pngDataUrl() },
      { caption: '坏图', dataUrl: 'data:image/svg+xml;base64,PHN2Zz4=' }
    ])).toEqual([{ caption: '查询', dataUrl: pngDataUrl() }])
  })

  it('增删改截图保持不可变，最多 4 张', () => {
    const first = { caption: '一步', dataUrl: pngDataUrl() }
    const added = addHelpImage([], first)
    expect(added).toEqual([first])
    const patched = patchHelpImage(added!, 0, { caption: '说明'.repeat(120) })
    expect(patched[0].caption).toHaveLength(200)
    expect(added![0].caption).toBe('一步')
    expect(removeHelpImage(patched, 0)).toEqual([])
    const full = Array.from({ length: HELP_IMAGE_MAX }, () => first)
    expect(addHelpImage(full, first)).toBeNull()
  })

  it('读取本地 PNG 文件得到原始 dataUrl，超限文件直接拒绝', async () => {
    const file = new File([PNG_1X1], 'shot.png', { type: 'image/png' })
    await expect(readHelpImageFile(file)).resolves.toEqual({ ok: true, dataUrl: pngDataUrl() })
    const big = new File([new Uint8Array(1_048_577)], 'big.png', { type: 'image/png' })
    await expect(readHelpImageFile(big)).resolves.toEqual({ ok: false, error: 'size' })
    const gif = new File([PNG_1X1], 'shot.gif', { type: 'image/gif' })
    await expect(readHelpImageFile(gif)).resolves.toEqual({ ok: false, error: 'type' })
  })
})
