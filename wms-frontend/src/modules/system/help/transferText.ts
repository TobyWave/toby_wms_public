import { helpLanguage } from './helpText'

export function transferText(locale: string) {
  const lang = helpLanguage(locale)
  const t = (zh: string, en: string, th: string) => lang === 'en-US' ? en : lang === 'th-TH' ? th : zh
  return {
    entry: t('导入导出说明', 'Import / export guides', 'นำเข้า / ส่งออกคู่มือ'),
    title: t('跨站点导入导出操作说明', 'Transfer page guides across sites', 'โอนคู่มือข้ามไซต์'),
    exportTab: t('导出', 'Export', 'ส่งออก'),
    importTab: t('导入', 'Import', 'นำเข้า'),
    hint: t(
      '按菜单编码匹配目标站点。导出包只包含编码、名称、语言和说明内容，不含菜单 ID、版本或用户信息。',
      'Match the target site by menu code. The package contains only codes, names, languages and guide content, without menu IDs, versions or user data.',
      'จับคู่ไซต์ปลายทางด้วยรหัสเมนู แพ็กเกจมีเฉพาะรหัส ชื่อ ภาษา และเนื้อหาคู่มือ โดยไม่มีรหัสเมนู เวอร์ชัน หรือข้อมูลผู้ใช้'
    ),
    retry: t('加载失败，重试', 'Retry loading', 'โหลดอีกครั้ง'),
    emptyExport: t('当前没有可导出的说明', 'No guides to export', 'ไม่มีคู่มือให้ส่งออก'),
    selectAll: t('全选已有说明', 'Select all existing guides', 'เลือกคู่มือที่มีทั้งหมด'),
    selected: t('已选', 'Selected', 'เลือกแล้ว'),
    filter: t('筛选名称或编码', 'Filter by name or code', 'กรองตามชื่อหรือรหัส'),
    name: t('菜单', 'Menu', 'เมนู'),
    code: t('编码', 'Code', 'รหัส'),
    locale: t('语言', 'Language', 'ภาษา'),
    exportAction: t('导出 JSON', 'Export JSON', 'ส่งออก JSON'),
    exporting: t('正在导出', 'Exporting', 'กำลังส่งออก'),
    exportNone: t('请先选择要导出的说明', 'Select guides to export first', 'เลือกคู่มือที่ต้องการส่งออกก่อน'),
    exportFailed: t('部分说明读取失败，未写入导出包', 'Some guides could not be read and were left out of the package', 'อ่านคู่มือบางรายการไม่สำเร็จ จึงไม่ได้ใส่ในแพ็กเกจ'),
    exportEmpty: t('没有成功读取的说明，未生成文件', 'No guides were read, so no file was created', 'อ่านคู่มือไม่สำเร็จ จึงไม่ได้สร้างไฟล์'),
    exportDone: t('导出完成', 'Export finished', 'ส่งออกเสร็จแล้ว'),
    chooseFile: t('选择 JSON 包', 'Choose JSON package', 'เลือกแพ็กเกจ JSON'),
    importHint: t(
      '导入按条提交，整批不是一次事务。默认不覆盖已有说明，勾选冲突项后才会覆盖。',
      'Each item is imported separately. The batch is not one transaction. Existing guides stay unchanged unless you select the conflicts.',
      'นำเข้าทีละรายการ ทั้งชุดไม่ใช่ธุรกรรมเดียว ค่าเริ่มต้นจะไม่เขียนทับคู่มือที่มีอยู่ จนกว่าจะเลือกรายการที่ซ้ำ'
    ),
    parseFailed: t('无法读取该文件', 'Could not read this file', 'อ่านไฟล์นี้ไม่ได้'),
    issues: t('校验未通过', 'Validation failed', 'ตรวจสอบไม่ผ่าน'),
    missing: t('缺失', 'Missing', 'ไม่พบ'),
    conflict: t('冲突', 'Conflict', 'ซ้ำ'),
    created: t('新增', 'New', 'ใหม่'),
    target: t('目标', 'Target', 'ปลายทาง'),
    status: t('状态', 'Status', 'สถานะ'),
    preview: t('预览', 'Preview', 'ดูตัวอย่าง'),
    previewTitle: t('预览正文与截图', 'Preview text and images', 'ดูตัวอย่างข้อความและภาพ'),
    importAction: t('导入所选', 'Import selected', 'นำเข้าที่เลือก'),
    importing: t('正在导入', 'Importing', 'กำลังนำเข้า'),
    importNone: t('请先勾选可导入的说明', 'Select importable guides first', 'เลือกรายการที่นำเข้าได้ก่อน'),
    confirmTitle: t('确认导入', 'Confirm import', 'ยืนยันการนำเข้า'),
    confirmBody: t(
      '将按条写入所选说明。已有内容仅在勾选冲突项时覆盖。失败项不会回滚已成功的条目。是否继续？',
      'Selected guides will be written one by one. Existing content is overwritten only for selected conflicts. Failed items do not roll back successful ones. Continue?',
      'ระบบจะเขียนคู่มือที่เลือกทีละรายการ เนื้อหาเดิมจะถูกเขียนทับเฉพาะรายการซ้ำที่เลือก รายการที่ล้มเหลวจะไม่ย้อนรายการที่สำเร็จ ดำเนินการต่อหรือไม่'
    ),
    confirm: t('确认导入', 'Confirm import', 'ยืนยันการนำเข้า'),
    cancel: t('取消', 'Cancel', 'ยกเลิก'),
    close: t('关闭', 'Close', 'ปิด'),
    progress: t('进度', 'Progress', 'ความคืบหน้า'),
    success: t('成功', 'Succeeded', 'สำเร็จ'),
    failed: t('失败', 'Failed', 'ล้มเหลว'),
    pending: t('等待', 'Waiting', 'รอ'),
    skipped: t('跳过', 'Skipped', 'ข้าม'),
    partial: t('部分说明已导入，失败项见下方列表。整批不是一次事务。', 'Some guides were imported. See the list below for failures. The batch is not one transaction.', 'นำเข้าคู่มือบางรายการแล้ว ดูรายการที่ล้มเหลวด้านล่าง ทั้งชุดไม่ใช่ธุรกรรมเดียว'),
    allOk: t('所选说明已导入', 'Selected guides were imported', 'นำเข้าคู่มือที่เลือกแล้ว'),
    allFailed: t('所选说明均未导入', 'None of the selected guides were imported', 'ไม่สามารถนำเข้าคู่มือที่เลือกได้'),
    noTarget: t('目标站点无此菜单', 'This menu is not on the target site', 'ไซต์ปลายทางไม่มีเมนูนี้'),
    issueJson: t('文件不是有效 JSON', 'The file is not valid JSON', 'ไฟล์ไม่ใช่ JSON ที่ถูกต้อง'),
    issueStructure: t('包结构无效，需要 items 数组', 'Invalid package structure. An items array is required.', 'โครงสร้างแพ็กเกจไม่ถูกต้อง ต้องมีอาร์เรย์ items'),
    issueEmpty: t('包内没有说明', 'The package has no guides', 'แพ็กเกจไม่มีคู่มือ'),
    issueCount: t('说明数量超过上限', 'Too many guides in the package', 'จำนวนคู่มือเกินกำหนด'),
    issueDuplicate: t('存在重复的编码和语言', 'Duplicate menu code and language', 'รหัสเมนูและภาษาซ้ำ'),
    issueLocale: t('语言不受支持', 'Unsupported language', 'ไม่รองรับภาษานี้'),
    issueField: t('字段缺失或类型错误', 'Missing field or wrong type', 'ฟิลด์หายหรือชนิดไม่ถูกต้อง'),
    issueFaq: t('问答数量、内容或长度不符合要求', 'FAQ count, content or length is invalid', 'จำนวน เนื้อหา หรือความยาวของคำถามไม่ถูกต้อง'),
    issueImage: t('截图数量、格式或尺寸不符合要求', 'Image count, format or size is invalid', 'จำนวน รูปแบบ หรือขนาดของภาพไม่ถูกต้อง'),
    issueLength: t('正文长度超过上限', 'Text exceeds the length limit', 'ข้อความยาวเกินกำหนด'),
    issueSize: t('文件超过 48 MiB，请分批导出', 'File exceeds 48 MiB. Export in batches.', 'ไฟล์เกิน 48 MiB โปรดแบ่งการส่งออก')
  }
}

export type TransferCopy = ReturnType<typeof transferText>
