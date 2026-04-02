-- 修改通知表的menu_id字段类型为VARCHAR，支持Long类型ID的字符串存储
ALTER TABLE sys_notification MODIFY COLUMN menu_id VARCHAR(50) NULL COMMENT '菜单ID（当linkType=menu时使用）';
