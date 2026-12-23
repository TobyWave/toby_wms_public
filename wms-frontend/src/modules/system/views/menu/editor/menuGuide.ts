import type { InjectionKey } from 'vue'

export const hints = {
  translations: ["多语言配置", "先选目标语言，依次填写菜单名称、列名、占位符、验证消息、按钮文本和提示文本。从表按页签分别维护。保存后切换语言核对。"],
  method: ["按钮执行方式配置", "直接写入业务表选 SQL，调用已有业务接口选 API，执行数据库过程选存储过程。删除按钮仅支持 SQL。"],
  menu: ["新建菜单", "先选上级菜单，填页面名称和唯一英文编码，如 item。用图标区分入口，用排序号调整同级顺序，按导航需要选择顶部或侧边栏。"],
  pageType: ["页面类型", "只分组用菜单目录。单张列表选简单页面，订单和明细选主从表，左树筛选右表选树表关联，行内展开层级选树形表格。切换类型后展开下方说明。"],
  layout: ["布局与组合", "主从布局选择上下或左右，比例控制主表占用空间。独立表单和单据编辑每行可放 1 至 4 列。组合菜单按所选顺序展示已授权页面，不能再选组合页。"],
  starter: ["第一次配置条目列表", "选简单页面 → 填表名 item 和查询 → 根据 SQL 生成配置 → 在列配置勾选 itemid 为主键 → 添加新增按钮并配置表单和 SQL → 保存并发布。", "SELECT itemid, code, name, unitid FROM item"],
  table: ["数据库表名", "填按钮要写入的实际表名。联表查询时填主业务表，生成写入 SQL 后去掉仅用于显示的关联列。"],
  query: ["查询与生成列", "写一条 SELECT，返回主键、关联字段和显示列。重名列用 AS 区分。点「根据SQL生成配置」，再核对列名和主键。修改别名后同步检查映射、表单和导出列。", "SELECT i.itemid, i.code, i.name AS item_name FROM item i"],
  internal: ["内部路由", "动态页面地址由菜单编码生成，如 /page/item，路径可留空。只有打开已注册的固定组件时才填对应路由。修改编码前检查已有链接和权限引用。"],
  external: ["外部链接与内嵌页面", "跳转网站选外部链接，保留系统导航选内嵌页面。填写完整 HTTPS 地址。内嵌空白时检查目标站点是否允许 iframe。"],
  field: ["字段名、列名和备注", "字段名必须与 SELECT 返回名一致，如 item_name。列名填用户看到的「条目名称」，备注说明用途或可填值。设置列宽，拖动左侧手柄调整顺序。"],
  control: ["主键与控件", "选唯一且稳定的列作主键，编辑和删除靠它定位记录。主键可隐藏但仍需查询返回。文本用文本框，时间用日期时间，枚举用下拉框并配置数据源。"],
  search: ["查询与表格设置", "勾选查询后可选高级或模糊。高级把条件放进展开区，模糊适合按名称片段查找。可排序允许点击表头。表格设置中选默认排序列、方向、分页和每页条数，批量操作需开启列表多选。"],
  color: ["条件颜色", "点设置，选判断字段、运算符、固定值或比较字段，再选当前列或当前行。例如 qty 小于 0 时整行标红。优先规则放上方，单列颜色优先于整行。"],
  options: ["字典或 SQL", "固定选项选字典并预览字典项。业务表选 SQL，value 是提交值，label 是显示文字。例如单位显示名称，提交 unitid。", "SELECT unitid AS value, name AS label FROM unit"],
  treeSelect: ["树形下拉", "增加 parentValue 指向父节点 value，根节点用 NULL 或 0。只许选末级时关闭「允许选父节点」，按层级数量决定是否默认展开。"],
  mapping: ["从表名称与数据映射", "从表名称作为页签标题。先在两张表的查询中返回关联列，再添加映射。源字段选主表 id，目标字段选从表 order_id。多组条件同时满足才显示。", "orders.id → order_details.order_id"],
  linked: ["检查联动", "切换两条主记录，确认明细随之变化。为空时核对别名、值和类型。树表第一个从表取左树字段，后续从表取第一个从表的选中行。"],
  parent: ["父子关系模式", "值字段填唯一 id，显示字段填 name，父级字段填 parent_id。子节点的 parent_id 应等于父节点 id。检查重复值、自引用和循环。"],
  group: ["分组模式", "没有父子关系时按 status 等字段分组。用 JSON 把原值映射为组名。默认展开控制初始层级，节点颜色按显示字段的条件规则设置。", "{\"0\":\"Inactive\",\"1\":\"Active\"}"],
  nodes: ["节点与连线", "从首个从表选节点唯一标识和名称。排序字段控制顺序，后继节点 ID 指向下一节点的标识。"],
  coords: ["保存位置按钮", "绑定横纵坐标列，配置按节点主键更新这两列的 SQL 按钮并选中它。授权后拖动节点、保存并重新打开，检查位置是否保留。"],
  button: ["类型、编码与位置", "先选新增、编辑、删除、导出或自定义操作。编码用于识别按钮，名称显示给用户。批量操作放按钮栏，单条操作可放行操作或右键菜单。图标和颜色用于区分用途。"],
  inline: ["行内编辑与批量编辑", "新增或编辑勾选行内编辑后可直接在表格填写。批量编辑用于一次修改多行，先设置主键和可编辑字段，再用少量数据验证。"],
  selection: ["选择要求与显示表单", "不依赖记录选无需选择，处理当前记录选单选，批量操作选多选。需要补填原因等内容时开启显示表单，设置表单标题和提交按钮文本。关闭后直接执行。"],
  sql: ["从字段生成 SQL", "先填表名和表单字段，再生成并核对写入列。重新生成前复制手写 SQL。编辑和删除用主键限制范围。点「验证SQL」查看参数清单，点「使用帮助」查看多条语句示例。", "UPDATE item SET name = #{name} WHERE itemid = #{itemid}"],
  validate: ["如何看验证结果", "绿色表示基础检查通过，参数列表供核对。橙色请检查值从哪里来，红色先修正写法。检查不会访问数据库，请在测试库验证字段、权限和实际影响范围。"],
  form: ["从列配置复制", "复制后保留需要提交的字段。字段名对应参数，如 code 对应 #{code}。列名是输入标题，备注说明输入要求。只读用于展示不可修改的值，隐藏用于不展示的字段。"],
  prefill: ["选中行回填", "需要带入当前记录时勾选同名字段的回填，选择一条记录打开表单核对。下拉框还要配置字典或 SQL，检查实际提交的是选项值。"],
  rules: ["必填、长度与数值", "不能为空时勾选必填。编码限定字符数用最小和最大长度，位数确定用固定长度。数量范围使用数值最小值和最大值，例如单项数量最小为 1。"],
  regex: ["正则表达式", "用快速选择或填写表达式，并写明错误时如何改。例如只允许 6 位数字，提示「请输入 6 位数字」，分别测试 5 位、6 位和字母。", "^[0-9]{6}$"],
  endpoint: ["API 地址与请求方式", "需要调用现有业务逻辑时选 API。按接口约定填写路径和请求方式，从字段生成请求参数后逐项核对接口键名和数据类型。"],
  params: ["请求参数", "按 JSON 模板配置，左侧是接口参数名，右侧引用选中行字段。多选时 #{ids} 收集各行 id 为数组，不加引号。", "{\"ids\": #{ids}}"],
  procedure: ["名称与参数顺序", "填写已有过程名。纯输入可用简单模式按声明顺序填占位符，用逗号分隔。包含输出时用详细配置，逐个核对 IN、OUT、INOUT、数据类型、长度和输入值。", "#{code}, #{name}"],
  returns: ["返回类型与调用预览", "按过程定义选择结果集、OUT 参数或两者。通过调用预览检查数量和顺序，预览不会验证数据库中的过程签名。"],
  page: ["页面类型与弹窗布局", "已有组件选组件，已有页面选路径，临时搭建列表选配置页面。填标题，选择对话框或抽屉并设置宽高。按主表、从表顺序配置查询、列和按钮。"],
  pageMapping: ["字段映射与固定常量", "用数据映射筛选弹窗记录。用字段映射给弹窗按钮传参，例如取父页面 id，目标参数填 parent_id，按钮 SQL 写 #{parent_id}。固定值选择常量并填值。"],
  export: ["页面查询或自定义 SQL", "沿用列表时选页面查询，列表变更后重新同步。另写 SELECT 时保留主键和筛选字段，点「从 SQL 读取字段」，只勾选要导出的列，修改 Excel 表头和顺序后保存。"],
  publish: ["保存并发布与授权", "先确认各弹窗，再保存并发布菜单。在角色管理分别授权菜单和按钮，用目标账号核对入口、查询和操作。多语言配置在首次保存后维护，切换语言检查列名和按钮名称。"],
  importConfig: ["导入、版本与历史记录", "新建时可导入配置。覆盖前先导出备份，核对差异再确认。版本冲突时先保留当前修改，再加载最新版本。回滚前核对历史记录，菜单回滚不会撤销已写入的业务数据。"],
} as const

export type HintKey = keyof typeof hints

export const topics = {
  start: {
    title: '配置指南',
    steps: [
      hints.menu,
      hints.pageType,
      hints.layout,
      hints.starter
    ]
  },
  query: {
    title: '数据源配置',
    steps: [
      hints.table,
      hints.query
    ]
  },
  route: {
    title: '路由配置',
    steps: [
      hints.internal,
      hints.external
    ]
  },
  columns: {
    title: '列配置',
    steps: [
      hints.field,
      hints.control,
      hints.search,
      hints.color
    ]
  },
  options: {
    title: '下拉数据源',
    steps: [
      hints.options,
      hints.treeSelect
    ]
  },
  detail: {
    title: '从表信息',
    steps: [
      hints.mapping,
      hints.linked
    ]
  },
  tree: {
    title: '树配置',
    steps: [
      hints.parent,
      hints.group
    ]
  },
  flow: {
    title: '流程图配置',
    steps: [
      hints.nodes,
      hints.coords
    ]
  },
  buttons: {
    title: '按钮配置',
    steps: [
      hints.button,
      hints.method,
      hints.inline,
      hints.selection
    ]
  },
  sql: {
    title: '按钮 SQL',
    steps: [
      hints.sql,
      hints.validate
    ]
  },
  form: {
    title: '表单字段',
    steps: [
      hints.form,
      hints.prefill
    ]
  },
  rules: {
    title: '验证规则',
    steps: [
      hints.rules,
      hints.regex
    ]
  },
  api: {
    title: 'API 配置',
    steps: [
      hints.endpoint,
      hints.params
    ]
  },
  procedure: {
    title: '存储过程',
    steps: [
      hints.procedure,
      hints.returns
    ]
  },
  page: {
    title: '弹窗页面',
    steps: [
      hints.page,
      hints.pageMapping
    ]
  },
  export: {
    title: '导出配置',
    steps: [
      hints.export
    ]
  },
  publish: {
    title: '发布与维护',
    steps: [
      hints.publish,
      hints.translations,
      hints.importConfig
    ]
  }
}

export type GuideTopic = keyof typeof topics

export const guideKey: InjectionKey<(key: GuideTopic) => void> = Symbol('menuGuide')
