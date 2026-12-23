import { describe, expect, it } from 'vitest'
import {
  HELP_FAQ_MAX,
  addHelpFaq,
  helpFaqList,
  patchHelpFaq,
  readableHelpFaq,
  removeHelpFaq
} from './articleFaq'
import { articleCopy, resolveArticleLocale } from './articleText'

describe('帮助问答', () => {
  it('缺省 faq 视为空列表，增删改保持不可变', () => {
    const source = [{ question: '如何查询', answer: '输入编码后查询', exception: false }]
    expect(helpFaqList({ intro: '', steps: '', cautions: '', auto: true })).toEqual([])
    const added = addHelpFaq(source, true)
    expect(added).toEqual([...source, { question: '', answer: '', exception: true }])
    expect(source).toHaveLength(1)
    const patched = patchHelpFaq(added!, 0, { question: '新问题'.repeat(80), exception: true })
    expect(patched[0].question).toHaveLength(200)
    expect(patched[0].exception).toBe(true)
    expect(added![0].question).toBe('如何查询')
    expect(removeHelpFaq(patched, 1)).toEqual([patched[0]])
  })

  it('达到 15 条后拒绝继续添加，阅读时按异常分类并去掉空白项', () => {
    const full = Array.from({ length: HELP_FAQ_MAX }, (_, index) => ({
      question: 'Q' + index,
      answer: 'A' + index,
      exception: false
    }))
    expect(addHelpFaq(full, false)).toBeNull()
    expect(readableHelpFaq([
      { question: '  普通  ', answer: ' 说明 ', exception: false },
      { question: '', answer: '', exception: true },
      { question: '失败', answer: '重试', exception: true }
    ])).toEqual({
      faq: [{ question: '普通', answer: '说明', exception: false }],
      exceptions: [{ question: '失败', answer: '重试', exception: true }]
    })
  })
})

describe('帮助文案', () => {
  it('按中英泰语言返回本地词典', () => {
    expect(resolveArticleLocale('zh-CN')).toBe('zh-CN')
    expect(resolveArticleLocale('th-TH')).toBe('th-TH')
    expect(resolveArticleLocale('en-US')).toBe('en-US')
    expect(articleCopy('zh-CN').faq).toBe('常见问题')
    expect(articleCopy('en-US').images).toBe('Screenshots')
    expect(articleCopy('th-TH').exception).toBe('การจัดการข้อยกเว้น')
  })
})
