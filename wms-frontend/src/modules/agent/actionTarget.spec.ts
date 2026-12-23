import { expect, it, vi } from 'vitest'
import request from '@/utils/request'
import { actionTarget } from './actionTarget'

vi.mock('@/utils/request', () => ({ default: { post: vi.fn() } }))

function setup() {
  let id = '9223372036854775800'
  const page = { selection: () => id, refresh: vi.fn(async () => {}) }
  const target = actionTarget('42', page, [{ name: '待复核', code: 'review' }], () => true)
  const post = vi.mocked(request.post).mockReset()
  post.mockResolvedValueOnce({ lines: ['标记'], ticket: 'once', expiresAt: String(Date.now() + 120000) } as any)
  return { page, target, post, change: () => { id = '1' } }
}

it('不上传整行，确认仅发送一次性凭据，成功刷新', async () => {
  const { page, target, post } = setup()
  const preview = await target.preview('review')
  expect(post).toHaveBeenCalledOnce()
  expect(post).toHaveBeenCalledWith('/agent/actions/preview', { menuId: '42', code: 'review', id: page.selection() })
  await preview.confirm()
  expect(post).toHaveBeenLastCalledWith('/agent/actions/confirm', { ticket: 'once' })
  expect(page.refresh).toHaveBeenCalledOnce()
  await expect(preview.confirm()).rejects.toThrow()
  expect(post).toHaveBeenCalledTimes(2)
})

it('无权动作、换行均不执行', async () => {
  const { target, post, change } = setup()
  await expect(target.preview('delete')).rejects.toThrow()
  const preview = await target.preview('review')
  change()
  await expect(preview.confirm()).rejects.toThrow()
  expect(post).toHaveBeenCalledOnce()
})

it('网络中断不重试，不显示成功', async () => {
  const { page, target, post } = setup()
  const preview = await target.preview('review')
  post.mockRejectedValueOnce(new Error('offline'))
  await expect(preview.confirm()).rejects.toThrow()
  await expect(preview.confirm()).rejects.toThrow()
  expect(page.refresh).not.toHaveBeenCalled()
  expect(post).toHaveBeenCalledTimes(2)
})
