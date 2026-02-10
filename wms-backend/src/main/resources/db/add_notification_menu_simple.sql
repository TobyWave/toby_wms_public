-- 添加通知管理菜单
-- 注意：执行前请先确认这些 ID 是否已被占用，如有冲突请修改 ID

-- 1. 系统通知父菜单（模块级）
INSERT INTO `sys_menu`
  (`id`, `page_name`, `icon`, `type_code`, `menu_position_code`, `sort_number`, `parent_id`, `url`, `link_type`, `page_type`, `status`, `remark`, `create_time`, `update_time`)
VALUES
  (100, '系统通知', 'Bell', 'module', 'left', 40, 0, '/notifications', 'internal', 'directory', 1, '系统通知管理', NOW(), NOW());

-- 2. 通知列表菜单
INSERT INTO `sys_menu`
  (`id`, `page_name`, `icon`, `type_code`, `menu_position_code`, `sort_number`, `parent_id`, `url`, `link_type`, `page_type`, `status`, `remark`, `create_time`, `update_time`)
VALUES
  (101, '通知列表', 'Bell', 'page', 'left', 10, 100, '/notifications', 'internal', 'custom', 1, '查看所有通知', NOW(), NOW());

-- 3. 通知管理菜单（发送测试页面）
INSERT INTO `sys_menu`
  (`id`, `page_name`, `icon`, `type_code`, `menu_position_code`, `sort_number`, `parent_id`, `url`, `link_type`, `page_type`, `status`, `remark`, `create_time`, `update_time`)
VALUES
  (102, '通知管理', 'Promotion', 'page', 'left', 20, 100, '/notifications/manage', 'internal', 'custom', 1, '通知发送和测试页面', NOW(), NOW());

-- 查询验证
SELECT id, page_name, url, parent_id, page_type, status
FROM sys_menu
WHERE id IN (100, 101, 102)
ORDER BY id;
