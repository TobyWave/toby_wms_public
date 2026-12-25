-- 保留已有选择，旧版本及未迁移环境默认关闭右下角弹窗提示
INSERT INTO fts_sys_config
    (id, config_key, config_value, config_type, config_name, config_group, description, is_public, sort_number, status, deleted)
SELECT UUID_SHORT(), 'system.notification.popup_enabled', '0', 'boolean', '右下角弹窗提示', 'system',
       '开启后收到新的未读通知时在页面右下角弹窗提示', 1, 10, 1, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM fts_sys_config WHERE config_key = 'system.notification.popup_enabled');
