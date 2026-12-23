export type HistoryLocale = 'zh-CN' | 'en-US' | 'th-TH'

export interface HistoryCopy {
  open: string
  title: string
  empty: string
  retry: string
  version: string
  author: string
  time: string
  action: string
  view: string
  current: string
  history: string
  compare: string
  same: string
  changed: string
  added: string
  removed: string
  restore: string
  confirm: string
  cancel: string
  restored: string
  pick: string
  intro: string
  steps: string
  cautions: string
  auto: string
  autoOn: string
  autoOff: string
  images: string
  imageChanged: string
  captionChanged: string
  faq: string
  exception: string
  currentVersion: string
}

const zhCN: HistoryCopy = {
  open: '历史版本',
  title: '操作说明历史',
  empty: '暂无历史版本',
  retry: '加载失败，重试',
  version: '版本',
  author: '操作人',
  time: '时间',
  action: '操作',
  view: '查看',
  current: '当前稿',
  history: '历史稿',
  compare: '与当前差异',
  same: '与当前稿一致',
  changed: '已变更',
  added: '恢复后将补回',
  removed: '恢复后将去掉',
  restore: '恢复此版本',
  confirm: '恢复后会生成新版本，当前未保存的修改也会被覆盖。确定恢复该历史版本？',
  cancel: '取消',
  restored: '已恢复历史版本',
  pick: '选择左侧版本查看正文、截图和问答',
  intro: '介绍',
  steps: '操作步骤',
  cautions: '注意事项',
  auto: '自动说明',
  autoOn: '开启',
  autoOff: '关闭',
  images: '操作截图',
  imageChanged: '截图内容不同',
  captionChanged: '图注不同',
  faq: '常见问题',
  exception: '异常处理',
  currentVersion: '当前版本'
}

const enUS: HistoryCopy = {
  open: 'History',
  title: 'Guide history',
  empty: 'No history yet',
  retry: 'Retry loading',
  version: 'Version',
  author: 'Author',
  time: 'Time',
  action: 'Action',
  view: 'View',
  current: 'Current',
  history: 'History',
  compare: 'Differs from current',
  same: 'Same as the current draft',
  changed: 'Changed',
  added: 'Restoring will bring this back',
  removed: 'Restoring will remove this',
  restore: 'Restore this version',
  confirm: 'Restore creates a new version and replaces unsaved edits. Restore this history version?',
  cancel: 'Cancel',
  restored: 'History version restored',
  pick: 'Select a version to view text, screenshots and FAQ',
  intro: 'Overview',
  steps: 'Steps',
  cautions: 'Cautions',
  auto: 'Auto notes',
  autoOn: 'On',
  autoOff: 'Off',
  images: 'Screenshots',
  imageChanged: 'Screenshot differs',
  captionChanged: 'Caption differs',
  faq: 'FAQ',
  exception: 'Troubleshooting',
  currentVersion: 'Current version'
}

const thTH: HistoryCopy = {
  open: 'ประวัติเวอร์ชัน',
  title: 'ประวัติคู่มือ',
  empty: 'ยังไม่มีประวัติ',
  retry: 'โหลดอีกครั้ง',
  version: 'เวอร์ชัน',
  author: 'ผู้ดำเนินการ',
  time: 'เวลา',
  action: 'การทำงาน',
  view: 'ดู',
  current: 'ฉบับปัจจุบัน',
  history: 'ฉบับประวัติ',
  compare: 'ความต่างจากฉบับปัจจุบัน',
  same: 'ตรงกับฉบับปัจจุบัน',
  changed: 'มีการเปลี่ยนแปลง',
  added: 'กู้คืนแล้วจะนำกลับมา',
  removed: 'กู้คืนแล้วจะนำออก',
  restore: 'กู้คืนเวอร์ชันนี้',
  confirm: 'การกู้คืนจะสร้างเวอร์ชันใหม่ และทับการแก้ไขที่ยังไม่บันทึก ต้องการกู้คืนเวอร์ชันนี้หรือไม่',
  cancel: 'ยกเลิก',
  restored: 'กู้คืนเวอร์ชันแล้ว',
  pick: 'เลือกเวอร์ชันด้านซ้ายเพื่อดูเนื้อหา ภาพ และคำถาม',
  intro: 'คำแนะนำ',
  steps: 'ขั้นตอนการทำงาน',
  cautions: 'ข้อควรระวัง',
  auto: 'คำอธิบายอัตโนมัติ',
  autoOn: 'เปิด',
  autoOff: 'ปิด',
  images: 'ภาพหน้าจอการทำงาน',
  imageChanged: 'ภาพหน้าจอต่างกัน',
  captionChanged: 'คำอธิบายภาพต่างกัน',
  faq: 'คำถามที่พบบ่อย',
  exception: 'การแก้ปัญหา',
  currentVersion: 'เวอร์ชันปัจจุบัน'
}

const dictionaries: Record<HistoryLocale, HistoryCopy> = {
  'zh-CN': zhCN,
  'en-US': enUS,
  'th-TH': thTH
}

export function resolveHistoryLocale(locale: string): HistoryLocale {
  if (locale === 'en-US' || locale.startsWith('en')) return 'en-US'
  if (locale === 'th-TH' || locale.startsWith('th')) return 'th-TH'
  return 'zh-CN'
}

export function historyText(locale: string): HistoryCopy {
  return dictionaries[resolveHistoryLocale(locale)]
}

export function historyActionLabel(action: string, locale: string) {
  const lang = resolveHistoryLocale(locale)
  const labels: Record<string, Record<HistoryLocale, string>> = {
    BASELINE: { 'zh-CN': '基线', 'en-US': 'Baseline', 'th-TH': 'จุดเริ่มต้น' },
    SAVE: { 'zh-CN': '保存', 'en-US': 'Save', 'th-TH': 'บันทึก' },
    IMPORT: { 'zh-CN': '导入', 'en-US': 'Import', 'th-TH': 'นำเข้า' },
    RESTORE: { 'zh-CN': '恢复', 'en-US': 'Restore', 'th-TH': 'กู้คืน' }
  }
  return labels[action]?.[lang] ?? action
}
