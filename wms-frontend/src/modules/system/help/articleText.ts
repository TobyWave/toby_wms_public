import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

export type ArticleLocale = 'zh-CN' | 'en-US' | 'th-TH'

export interface ArticleCopy {
  hint: string
  intro: string
  introPlaceholder: string
  steps: string
  stepsPlaceholder: string
  cautions: string
  cautionsPlaceholder: string
  auto: string
  autoTip: string
  autoNote: string
  empty: string
  faq: string
  faqHint: string
  exception: string
  addFaq: string
  addException: string
  question: string
  questionPlaceholder: string
  answer: string
  answerPlaceholder: string
  classifyFaq: string
  classifyException: string
  remove: string
  faqLimit: string
  images: string
  imageHint: string
  addImage: string
  caption: string
  captionPlaceholder: string
  preview: string
  imageLimit: string
  imageType: string
  imageSize: string
  imageDim: string
  imageInvalid: string
  imageReading: string
}

const zhCN: ArticleCopy = {
  hint: '请勿填写密码、密钥、卡号、指纹等敏感数据。截图中如有此类信息，请先遮盖再上传。',
  intro: '介绍',
  introPlaceholder: '简要说明本页用途',
  steps: '操作步骤',
  stepsPlaceholder: '按行填写操作步骤',
  cautions: '注意事项',
  cautionsPlaceholder: '填写操作时需要留意的事项',
  auto: '自动说明',
  autoTip: '开启后展示根据当前页面配置生成的说明。',
  autoNote: '以下内容根据当前页面配置生成。',
  empty: '暂无帮助说明',
  faq: '常见问题',
  faqHint: '最多 15 条。问题不超过 200 字，回答不超过 2000 字。可标记为异常处理。',
  exception: '异常处理',
  addFaq: '添加常见问题',
  addException: '添加异常处理',
  question: '问题',
  questionPlaceholder: '填写读者可能提出的问题',
  answer: '回答',
  answerPlaceholder: '填写处理说明或排查步骤',
  classifyFaq: '常见问题',
  classifyException: '异常处理',
  remove: '删除',
  faqLimit: '最多添加 15 条问答',
  images: '操作截图',
  imageHint: '最多 4 张。仅支持 PNG/JPEG，每张不超过 1 MiB，宽高不超过 4096 像素，说明不超过 200 字。',
  addImage: '选择截图',
  caption: '说明',
  captionPlaceholder: '说明这张截图对应的操作',
  preview: '预览',
  imageLimit: '最多添加 4 张截图',
  imageType: '截图仅支持 PNG 或 JPEG',
  imageSize: '每张截图不能超过 1 MiB',
  imageDim: '截图宽高不能超过 4096 像素',
  imageInvalid: '无法读取该截图，请更换 PNG 或 JPEG 文件',
  imageReading: '正在读取截图…'
}

const enUS: ArticleCopy = {
  hint: 'Do not enter passwords, keys, card numbers, fingerprints, or other sensitive data. Cover such details in screenshots before adding them.',
  intro: 'Overview',
  introPlaceholder: 'Briefly describe what this page is for',
  steps: 'Steps',
  stepsPlaceholder: 'Enter one step per line',
  cautions: 'Cautions',
  cautionsPlaceholder: 'Note anything operators should watch for',
  auto: 'Auto notes',
  autoTip: 'When on, notes generated from the current page configuration are shown.',
  autoNote: 'The following notes are generated from the current page configuration.',
  empty: 'No help content yet',
  faq: 'FAQ',
  faqHint: 'Up to 15 items. Questions are limited to 200 characters and answers to 2000. Mark an item as exception handling when needed.',
  exception: 'Exception handling',
  addFaq: 'Add FAQ',
  addException: 'Add exception',
  question: 'Question',
  questionPlaceholder: 'Enter a question readers may ask',
  answer: 'Answer',
  answerPlaceholder: 'Enter the handling notes or troubleshooting steps',
  classifyFaq: 'FAQ',
  classifyException: 'Exception',
  remove: 'Remove',
  faqLimit: 'You can add at most 15 Q&A items',
  images: 'Screenshots',
  imageHint: 'Up to 4 images. PNG/JPEG only, each at most 1 MiB, width and height at most 4096 pixels, caption at most 200 characters.',
  addImage: 'Choose screenshot',
  caption: 'Caption',
  captionPlaceholder: 'Describe the action shown in this screenshot',
  preview: 'Preview',
  imageLimit: 'You can add at most 4 screenshots',
  imageType: 'Screenshots must be PNG or JPEG',
  imageSize: 'Each screenshot must be 1 MiB or smaller',
  imageDim: 'Screenshot width and height must be 4096 pixels or less',
  imageInvalid: 'This screenshot could not be read. Choose another PNG or JPEG file.',
  imageReading: 'Reading screenshot…'
}

const thTH: ArticleCopy = {
  hint: 'ห้ามกรอกรหัสผ่าน กุญแจ หมายเลขบัตร ลายนิ้วมือ หรือข้อมูลอ่อนไหวอื่น หากภาพหน้าจอมีข้อมูลเหล่านี้ ให้ปิดบังก่อนอัปโหลด',
  intro: 'คำแนะนำ',
  introPlaceholder: 'อธิบายสั้น ๆ ว่าหน้านี้ใช้ทำอะไร',
  steps: 'ขั้นตอนการทำงาน',
  stepsPlaceholder: 'กรอกขั้นตอนทีละบรรทัด',
  cautions: 'ข้อควรระวัง',
  cautionsPlaceholder: 'ระบุสิ่งที่ต้องระวังขณะปฏิบัติงาน',
  auto: 'คำอธิบายอัตโนมัติ',
  autoTip: 'เมื่อเปิด จะแสดงคำอธิบายที่สร้างจากการตั้งค่าหน้าปัจจุบัน',
  autoNote: 'เนื้อหาต่อไปนี้สร้างจากการตั้งค่าหน้าปัจจุบัน',
  empty: 'ยังไม่มีคำอธิบายความช่วยเหลือ',
  faq: 'คำถามที่พบบ่อย',
  faqHint: 'ได้สูงสุด 15 ข้อ คำถามไม่เกิน 200 ตัวอักษร คำตอบไม่เกิน 2000 ตัวอักษร และทำเครื่องหมายเป็นการจัดการข้อยกเว้นได้',
  exception: 'การจัดการข้อยกเว้น',
  addFaq: 'เพิ่มคำถามที่พบบ่อย',
  addException: 'เพิ่มการจัดการข้อยกเว้น',
  question: 'คำถาม',
  questionPlaceholder: 'กรอกคำถามที่ผู้อ่านอาจถาม',
  answer: 'คำตอบ',
  answerPlaceholder: 'กรอกวิธีจัดการหรือขั้นตอนตรวจสอบ',
  classifyFaq: 'คำถามที่พบบ่อย',
  classifyException: 'ข้อยกเว้น',
  remove: 'ลบ',
  faqLimit: 'เพิ่มคำถามได้สูงสุด 15 ข้อ',
  images: 'ภาพหน้าจอการทำงาน',
  imageHint: 'ได้สูงสุด 4 ภาพ รองรับเฉพาะ PNG/JPEG แต่ละภาพไม่เกิน 1 MiB กว้างและสูงไม่เกิน 4096 พิกเซล คำอธิบายไม่เกิน 200 ตัวอักษร',
  addImage: 'เลือกภาพหน้าจอ',
  caption: 'คำอธิบาย',
  captionPlaceholder: 'อธิบายการทำงานในภาพนี้',
  preview: 'ดูตัวอย่าง',
  imageLimit: 'เพิ่มภาพหน้าจอได้สูงสุด 4 ภาพ',
  imageType: 'ภาพหน้าจอต้องเป็น PNG หรือ JPEG',
  imageSize: 'แต่ละภาพต้องมีขนาดไม่เกิน 1 MiB',
  imageDim: 'ความกว้างและความสูงของภาพต้องไม่เกิน 4096 พิกเซล',
  imageInvalid: 'อ่านภาพนี้ไม่ได้ กรุณาเลือกไฟล์ PNG หรือ JPEG อื่น',
  imageReading: 'กำลังอ่านภาพหน้าจอ…'
}

const dictionaries: Record<ArticleLocale, ArticleCopy> = {
  'zh-CN': zhCN,
  'en-US': enUS,
  'th-TH': thTH
}

export function resolveArticleLocale(locale: string): ArticleLocale {
  if (locale === 'zh-CN' || locale.startsWith('zh')) return 'zh-CN'
  if (locale === 'th-TH' || locale.startsWith('th')) return 'th-TH'
  return 'en-US'
}

export function articleCopy(locale: string): ArticleCopy {
  return dictionaries[resolveArticleLocale(locale)]
}

export function useArticleCopy() {
  const { locale } = useI18n()
  return computed(() => articleCopy(String(locale.value)))
}
