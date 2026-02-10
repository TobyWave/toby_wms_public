-- 添加通知菜单
-- 系统通知管理父菜单
INSERT INTO `sys_menu` (
  `id`,
  `page_name`,
  `icon`,
  `type_code`,
  `menu_position_code`,
  `sort_number`,
  `parent_id`,
  `url`,
  `link_type`,
  `page_type`,
  `status`,
  `remark`
) VALUES (
  100001,
  '系统通知',
  'Bell',
  'module',
  'left',
  40,
  0,
  '/notifications',
  'internal',
  'directory',
  1,
  '系统通知模块'
);

-- 通知列表菜单
INSERT INTO `sys_menu` (
  `id`,
  `page_name`,
  `icon`,
  `type_code`,
  `menu_position_code`,
  `sort_number`,
  `parent_id`,
  `url`,
  `link_type`,
  `page_type`,
  `status`,
  `remark`
) VALUES (
  100002,
  '通知列表',
  'Bell',
  'page',
  'left',
  10,
  100001,
  '/notifications',
  'internal',
  'custom',
  1,
  '查看所有通知'
);

-- 通知管理菜单（测试页面）
INSERT INTO `sys_menu` (
  `id`,
  `page_name`,
  `icon`,
  `type_code`,
  `menu_position_code`,
  `sort_number`,
  `parent_id`,
  `url`,
  `link_type`,
  `page_type`,
  `status`,
  `remark`
) VALUES (
  100003,
  '通知管理',
  'Promotion',
  'page',
  'left',
  20,
  100001,
  '/notifications/manage',
  'internal',
  'custom',
  1,
  '通知发送和测试页面'
);
