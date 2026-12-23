import { describe, expect, it } from 'vitest'
import type { HelpDoc } from './helpTypes'
import { diffHelpDoc } from './historyDiff'

const base = (): HelpDoc => ({
  intro: '介绍',
  steps: '步骤',
  cautions: '注意',
  auto: true,
  images: [{ caption: '查询', dataUrl: 'data:image/png;base64,aaa' }],
  faq: [{ question: '如何查询', answer: '输入编码', exception: false }]
})

describe('帮助历史差异', () => {
  it('正文、自动说明、截图和图注、问答均相同时没有差异', () => {
    const current = base()
    const history = { ...base(), images: [...base().images!], faq: [...base().faq!] }
    const diff = diffHelpDoc(current, history)
    expect(diff.changed).toBe(false)
    expect(diff.intro.changed).toBe(false)
    expect(diff.images[0].status).toBe('same')
    expect(diff.faq[0].status).toBe('same')
  })

  it('标出相对当前稿新增、删除和改写的字段', () => {
    const current = base()
    const history: HelpDoc = {
      intro: '旧介绍',
      steps: '步骤',
      cautions: '',
      auto: false,
      images: [
        { caption: '旧图注', dataUrl: 'data:image/png;base64,bbb' },
        { caption: '历史多出', dataUrl: 'data:image/jpeg;base64,ccc' }
      ],
      faq: [
        { question: '如何查询', answer: '改过的回答', exception: true }
      ]
    }
    const diff = diffHelpDoc(current, history)
    expect(diff.changed).toBe(true)
    expect(diff.intro).toMatchObject({ current: '介绍', history: '旧介绍', changed: true })
    expect(diff.steps.changed).toBe(false)
    expect(diff.cautions).toMatchObject({ current: '注意', history: '', changed: true })
    expect(diff.auto).toEqual({ current: true, history: false, changed: true })
    expect(diff.images[0]).toMatchObject({
      status: 'changed',
      currentCaption: '查询',
      historyCaption: '旧图注',
      imageChanged: true,
      captionChanged: true
    })
    expect(diff.images[1]).toMatchObject({
      status: 'added',
      historyCaption: '历史多出'
    })
    expect(diff.faq[0]).toMatchObject({ status: 'changed' })
  })

  it('当前稿多出的截图和问答记为恢复后将去掉', () => {
    const current = base()
    const history: HelpDoc = { intro: '介绍', steps: '步骤', cautions: '注意', auto: true }
    const diff = diffHelpDoc(current, history)
    expect(diff.images[0].status).toBe('removed')
    expect(diff.faq[0].status).toBe('removed')
    expect(diff.changed).toBe(true)
  })
})
