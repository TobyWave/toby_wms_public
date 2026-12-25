import { createSSRApp, ref } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { buildWatermarkLines, getWatermarkUser, WATERMARK_POSITIONS } from './watermarkContent'

const configMap = ref<Record<string, string>>({})
const userState = ref({ username: '', nickname: '' })

vi.mock('@/store/modules/systemConfig', () => ({
  useSystemConfigStore: () => ({
    getConfig: (key: string) => configMap.value[key] || ''
  })
}))

vi.mock('@/store/modules/user', () => ({
  useUserStore: () => ({
    get username() {
      return userState.value.username
    },
    get nickname() {
      return userState.value.nickname
    }
  })
}))

vi.mock('@/utils/authedMedia', () => ({
  useAuthedSrc: (source: { value: string }) => source
}))

import Watermark from './Watermark.vue'

describe('watermark content', () => {
  beforeEach(() => {
    configMap.value = {}
    userState.value = { username: '', nickname: '' }
  })

  it('prefers username and falls back to nickname with trimming', () => {
    expect(getWatermarkUser({ username: ' 1 ', nickname: '张三' })).toBe('1')
    expect(getWatermarkUser({ username: '  ', nickname: ' 张三 ' })).toBe('张三')
    expect(getWatermarkUser({ username: '', nickname: '' })).toBe('')
    expect(buildWatermarkLines({ text: ' Toby ', username: '1' })).toEqual(['Toby', '1'])
    expect(buildWatermarkLines({ text: '   ', username: '1' })).toEqual(['1'])
  })

  it('renders staggered two-line text watermark with current user', async () => {
    configMap.value = {
      'system.watermark.enabled': '1',
      'system.watermark.text': 'Toby',
      'system.watermark.image': ''
    }
    userState.value = { username: '1', nickname: '用户一' }

    const html = await renderToString(createSSRApp(Watermark))
    expect(html.match(/class="watermark-text-item"/g)?.length).toBe(WATERMARK_POSITIONS.length)
    expect(html).toContain('Toby')
    expect(html).toMatch(/class="watermark-user"[^>]*>1<\/div>/)
  })

  it('renders current user below watermark image when image mode is active', async () => {
    configMap.value = {
      'system.watermark.enabled': '1',
      'system.watermark.text': 'Toby',
      'system.watermark.image': '/api/sys/resource/watermark/1'
    }
    userState.value = { username: '10086', nickname: '测试员' }

    const html = await renderToString(createSSRApp(Watermark))
    expect(html).toContain('class="watermark-image"')
    expect(html).toContain('/api/sys/resource/watermark/1')
    expect(html).toMatch(/class="watermark-user"[^>]*>10086<\/div>/)
  })

  it('renders nothing when watermark is disabled', async () => {
    configMap.value = {
      'system.watermark.enabled': '0',
      'system.watermark.text': 'Toby'
    }
    userState.value = { username: '1', nickname: '' }

    const html = await renderToString(createSSRApp(Watermark))
    expect(html).not.toContain('system-watermark')
  })
})
