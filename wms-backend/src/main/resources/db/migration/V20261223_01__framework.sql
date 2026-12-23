-- 帮助文档按稳定菜单 ID 独立保存。MySQL 8，可重复执行。
CREATE TABLE IF NOT EXISTS fts_sys_help_doc (
    menu_id BIGINT NOT NULL,
    intro VARCHAR(1000) NOT NULL DEFAULT '',
    steps VARCHAR(8000) NOT NULL DEFAULT '',
    cautions VARCHAR(3000) NOT NULL DEFAULT '',
    `auto` TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 中文正文继续由一期表维护，扩展表按语言保存图文、问答及非中文正文。
CREATE TABLE IF NOT EXISTS fts_sys_help_content (
    menu_id BIGINT NOT NULL,
    locale VARCHAR(8) NOT NULL,
    translation TEXT NULL,
    faq MEDIUMTEXT NOT NULL,
    images MEDIUMTEXT NOT NULL,
    PRIMARY KEY (menu_id, locale)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 先执行帮助一期和二期。存量正文第一次修改时才归档为版本 0。
CREATE TABLE IF NOT EXISTS fts_sys_help_version (
    menu_id BIGINT NOT NULL,
    locale VARCHAR(8) NOT NULL,
    version_no INT NOT NULL,
    action_type VARCHAR(16) NOT NULL,
    author VARCHAR(255) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    snapshot_json MEDIUMTEXT NOT NULL,
    PRIMARY KEY (menu_id, locale, version_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,config_json,status,deleted)
SELECT 12,'ai-model','AI 模型管理','Cpu','MenuType_Menu','MenuPosition_Sidebar',12,'/system/ai-model','{}',1,0
WHERE NOT EXISTS (SELECT 1 FROM fts_sys_menu WHERE id=12 OR menu_code='ai-model');
INSERT INTO fts_sys_role_menu (id,role_id,menu_id,status,deleted)
SELECT 12,1,12,1,0 WHERE EXISTS (SELECT 1 FROM fts_sys_menu WHERE id=12 AND menu_code='ai-model')
AND NOT EXISTS (SELECT 1 FROM fts_sys_role_menu WHERE id=12 OR (role_id=1 AND menu_id=12));

-- 仅升级原始操作日志菜单，保留自定义配置。
UPDATE fts_sys_menu SET sql_text='SELECT id,module,operation_name,operation_target,oper_username,oper_time,status FROM fts_sys_oper_log WHERE deleted = 0 AND (COALESCE(#{log_keyword}, '''') = '''' OR LOCATE(#{log_keyword}, CONCAT_WS(CHAR(10), module, operation_name, operation_target, before_data, after_data, business_type, oper_param, json_result, error_msg, oper_ip, oper_username, method, oper_url)) > 0)',config_json='{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "log_keyword", "columnName": "关键词", "isHidden": true, "isReadonly": true, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "module", "columnName": "module", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_name", "columnName": "operation_name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_target", "columnName": "operation_target", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_username", "columnName": "oper_username", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_time", "columnName": "oper_time", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}' WHERE menu_code='oper-log' AND sql_text='SELECT id,module,operation_name,operation_target,oper_username,oper_time,status FROM fts_sys_oper_log WHERE deleted = 0' AND config_json='{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "module", "columnName": "module", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_name", "columnName": "operation_name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_target", "columnName": "operation_target", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_username", "columnName": "oper_username", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_time", "columnName": "oper_time", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}';
