-- ========================================
-- 定时任务管理菜单配置（修正版）
-- ========================================
-- 说明：apiParams 转义格式已修正
--       需要将 [菜单ID] 替换为实际的雪花ID
-- ========================================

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
    `sql_text`,
    `config_json`,
    `i18n_json`,
    `table_name`,
    `page_type`,
    `status`,
    `deleted`,
    `create_by`,
    `create_time`,
    `update_by`,
    `update_time`,
    `remark`
) VALUES (
    [菜单ID],
    '定时任务',
    'Clock',
    'MenuType_Menu',
    'MenuPosition_Sidebar',
    400,
    18,
    '',
    'internal',
    '',
    '{
  "columnList": [
    {
      "field": "id",
      "width": "80",
      "controlTypeCode": "ControlType_Number",
      "isHidden": true,
      "isReadonly": true,
      "isRequired": false,
      "showInAdd": false,
      "showInEdit": false,
      "columnName": "ID",
      "isPrimaryKey": true
    },
    {
      "field": "taskName",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": true,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务名称"
    },
    {
      "field": "taskCode",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": true,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务编码"
    },
    {
      "field": "taskGroup",
      "width": "120",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:DEFAULT=默认分组,CLEANUP=清理任务,SYNC=同步任务,REPORT=报表任务",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": true,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务分组"
    },
    {
      "field": "cronExpression",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "Cron表达式",
      "tooltip": "秒 分 时 日 月 周，如: 0 0 2 * * ?"
    },
    {
      "field": "beanName",
      "width": "180",
      "controlTypeCode": "ControlType_String",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "Bean名称",
      "tooltip": "Spring容器中的Bean名称，如: exportTaskCleanupTask"
    },
    {
      "field": "methodName",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "方法名称"
    },
    {
      "field": "description",
      "width": "200",
      "controlTypeCode": "ControlType_TextArea",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务描述"
    },
    {
      "field": "status",
      "width": "100",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:0=停止,1=运行中,2=暂停",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": true,
      "isRequired": false,
      "showInAdd": false,
      "showInEdit": false,
      "columnName": "状态"
    },
    {
      "field": "createTime",
      "width": "160",
      "controlTypeCode": "ControlType_DateTime",
      "isHidden": false,
      "isReadonly": true,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": false,
      "showInEdit": false,
      "columnName": "创建时间"
    }
  ],
  "buttonList": [
    {
      "buttonCode": "btn_add",
      "buttonName": "新增",
      "icon": "Plus",
      "typeCode": "ButtonType_AddButton",
      "menuPositionCode": "MenuPosition_ButtonBar",
      "sortNumber": 1,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/create",
      "apiMethod": "POST",
      "apiParams": ""
    },
    {
      "buttonCode": "btn_edit",
      "buttonName": "编辑",
      "icon": "Edit",
      "typeCode": "ButtonType_EditButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 2,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/update",
      "apiMethod": "PUT",
      "apiParams": ""
    },
    {
      "buttonCode": "btn_delete",
      "buttonName": "删除",
      "icon": "Delete",
      "typeCode": "ButtonType_DeleteButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 3,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/delete",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    },
    {
      "buttonCode": "btn_start",
      "buttonName": "启动",
      "icon": "VideoPlay",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 4,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/start",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    },
    {
      "buttonCode": "btn_stop",
      "buttonName": "停止",
      "icon": "VideoPause",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 5,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/stop",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    },
    {
      "buttonCode": "btn_pause",
      "buttonName": "暂停",
      "icon": "Clock",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 6,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/pause",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    },
    {
      "buttonCode": "btn_resume",
      "buttonName": "恢复",
      "icon": "RefreshRight",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 7,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/resume",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    },
    {
      "buttonCode": "btn_execute_now",
      "buttonName": "立即执行",
      "icon": "CaretRight",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 8,
      "url": "",
      "sqlText": "",
      "apiUrl": "/api/sys/scheduled-task/execute-now",
      "apiMethod": "POST",
      "apiParams": "{\"taskId\": \"#{id}\"}"
    }
  ],
  "listApiUrl": "/api/sys/scheduled-task/list",
  "listApiMethod": "GET"
}',
    '{
  "menuName": {
    "zh-CN": "定时任务",
    "en-US": "Scheduled Tasks"
  },
  "columns": {
    "id": {"label": {"zh-CN": "ID"}},
    "taskName": {"label": {"zh-CN": "任务名称"}},
    "taskCode": {"label": {"zh-CN": "任务编码"}},
    "taskGroup": {"label": {"zh-CN": "任务分组"}},
    "cronExpression": {"label": {"zh-CN": "Cron表达式"}},
    "beanName": {"label": {"zh-CN": "Bean名称"}},
    "methodName": {"label": {"zh-CN": "方法名称"}},
    "description": {"label": {"zh-CN": "任务描述"}},
    "status": {"label": {"zh-CN": "状态"}},
    "createTime": {"label": {"zh-CN": "创建时间"}}
  },
  "buttons": {
    "btn_add": {"label": {"zh-CN": "新增"}},
    "btn_edit": {"label": {"zh-CN": "编辑"}},
    "btn_delete": {"label": {"zh-CN": "删除"}},
    "btn_start": {"label": {"zh-CN": "启动"}},
    "btn_stop": {"label": {"zh-CN": "停止"}},
    "btn_pause": {"label": {"zh-CN": "暂停"}},
    "btn_resume": {"label": {"zh-CN": "恢复"}},
    "btn_execute_now": {"label": {"zh-CN": "立即执行"}}
  }
}',
    'sys_scheduled_task',
    'simple',
    1,
    0,
    'admin',
    NOW(),
    NULL,
    NULL,
    '定时任务管理'
);

-- ========================================
-- 转义说明
-- ========================================
-- 在 SQL JSON 字符串中，内部 JSON 对象的双引号需要转义为 \"
-- 例如：{"taskId": "#{id}"}  =>  {\"taskId\": \"#{id}\"}
--
-- 常见错误格式：
--   ❌ {\\\"taskId\\": \\"#{id}\\\"}  (过度转义)
--   ✅ {\"taskId\": \"#{id}\"}       (正确)
-- ========================================
