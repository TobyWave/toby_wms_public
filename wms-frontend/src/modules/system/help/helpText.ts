export function helpLanguage(locale: string) {
  return locale === 'en-US' || locale === 'th-TH' ? locale : 'zh-CN'
}

export function helpText(locale: string) {
  const lang = helpLanguage(locale)
  const t = (zh: string, en: string, th: string) => lang === 'en-US' ? en : lang === 'th-TH' ? th : zh
  return {
    center: t('帮助中心', 'Help center', 'ศูนย์ช่วยเหลือ'),
    updates: t('仅看更新', 'Updated only', 'เฉพาะที่อัปเดต'),
    updated: t('已更新', 'Updated', 'อัปเดตแล้ว'),
    version: t('版本', 'Version', 'รุ่น'),
    upgrade: t('请先升级帮助中心后端', 'Update the help service first', 'โปรดอัปเดตบริการช่วยเหลือก่อน'),
    page: t('当前页操作说明', 'Page guide', 'คู่มือหน้านี้'),
    back: t('返回帮助目录', 'Back to contents', 'กลับสู่สารบัญ'),
    retry: t('加载失败，重试', 'Retry loading', 'โหลดอีกครั้ง'),
    search: t('搜索菜单、编码或拼音首字母', 'Search menus or codes', 'ค้นหาเมนูหรือรหัส'),
    quick: t('快速入门', 'Quick start', 'เริ่มต้นใช้งาน'),
    tips: [
      t('按 Ctrl + K 搜索并打开业务菜单。', 'Press Ctrl + K to find a menu.', 'กด Ctrl + K เพื่อค้นหาเมนู'),
      t('填写查询条件后点击查询，重置可清除筛选。', 'Enter filters and search. Reset clears filters.', 'กรอกเงื่อนไขแล้วค้นหา กดรีเซ็ตเพื่อล้างตัวกรอง'),
      t('选中主表的一行查看关联明细。切换主行后请重新选择明细。', 'Select a row to see details. Reselect details when switching rows.', 'เลือกแถวเพื่อดูรายละเอียด เมื่อเปลี่ยนแถวให้เลือกรายละเอียดใหม่'),
      t('点击页签右侧书本图标查看当前页说明。', 'Use the book icon next to tabs for page help.', 'กดไอคอนหนังสือข้างแท็บเพื่อดูคู่มือ')
    ],
    empty: t('暂无匹配内容', 'No results', 'ไม่พบข้อมูล'),
    tour: t('新手引导', 'Take a tour', 'แนะนำการใช้งาน'),
    print: t('打印本页 / PDF', 'Print page / PDF', 'พิมพ์หน้านี้ / PDF'),
    manual: t('打印授权手册 / PDF', 'Print my manual / PDF', 'พิมพ์คู่มือตามสิทธิ์ / PDF'),
    stop: t('停止生成', 'Stop', 'หยุด'),
    failed: t('手册生成失败，请重试', 'Could not prepare the manual. Try again.', 'สร้างคู่มือไม่สำเร็จ โปรดลองอีกครั้ง'),
    large: t('截图过多，请分章节打印', 'Too many images. Print chapters separately.', 'รูปภาพมากเกินไป กรุณาพิมพ์แยกบท'),
    directory: t('菜单目录', 'Menus', 'เมนู'),
    faq: t('常见问题', 'FAQ', 'คำถามที่พบบ่อย'),
    exception: t('异常处理', 'Troubleshooting', 'การแก้ปัญหา'),
    symptom: t('搜索问题、处理方法或菜单', 'Search questions, solutions or menus', 'ค้นหาคำถาม วิธีแก้ไข หรือเมนู'),
    fallback: t('当前语言暂无翻译，显示中文原文。', 'Translation unavailable. Showing Chinese.', 'ยังไม่มีคำแปล แสดงภาษาจีน'),
    edit: t('操作说明', 'Page guide', 'คู่มือการใช้งาน'),
    note: t('各语言独立保存，内容对有菜单权限的用户可见。', 'Save each language separately. All menu readers can see this content.', 'บันทึกแยกตามภาษา ผู้มีสิทธิ์เข้าถึงเมนูจะเห็นเนื้อหานี้'),
    save: t('保存说明', 'Save guide', 'บันทึกคู่มือ'),
    saved: t('操作说明已保存', 'Guide saved', 'บันทึกแล้ว'),
    cancel: t('取消', 'Cancel', 'ยกเลิก'),
    preview: t('预览正文', 'Preview text', 'ดูตัวอย่าง'),
    resume: t('继续编辑', 'Continue editing', 'แก้ไขต่อ'),
    headers: [t('查询条件','Filters','เงื่อนไขค้นหา'), t('高级查询','Advanced filters','ค้นหาขั้นสูง'),
      t('表格字段','Columns','คอลัมน์'), t('工具栏操作','Toolbar','แถบเครื่องมือ'),
      t('行内操作','Row actions','การทำงานในแถว'), t('右键操作','Context menu','เมนูคลิกขวา'), t('从表','Details','รายละเอียด')]
  }
}
