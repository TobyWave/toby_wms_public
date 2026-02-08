-- ========================================
-- 定时任务管理菜单配置
-- ========================================

-- 1. 插入定时任务管理菜单
-- 注意：ID 使用雪花算法生成，这里使用一个示例ID，实际使用时需要替换
INSERT INTO `sys_menu` VALUES (
    [使用雪花算法生成的ID],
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
      "isSearchable": false,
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
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": true,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务名称",
      "isPrimaryKey": false
    },
    {
      "field": "taskCode",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": true,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务编码",
      "isPrimaryKey": false
    },
    {
      "field": "taskGroup",
      "width": "120",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:DEFAULT=默认分组,CLEANUP=清理任务,SYNC=同步任务,REPORT=报表任务",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": true,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务分组",
      "isPrimaryKey": false
    },
    {
      "field": "cronExpression",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "Cron表达式",
      "isPrimaryKey": false,
      "tooltip": "秒 分 时 日 月 周，如: 0 0 2 * * ? 表示每天凌晨2点执行"
    },
    {
      "field": "beanName",
      "width": "180",
      "controlTypeCode": "ControlType_String",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "Bean名称",
      "isPrimaryKey": false,
      "tooltip": "Spring容器中的Bean名称，如: exportTaskCleanupTask"
    },
    {
      "field": "methodName",
      "width": "150",
      "controlTypeCode": "ControlType_String",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": true,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "方法名称",
      "isPrimaryKey": false
    },
    {
      "field": "methodParams",
      "width": "200",
      "controlTypeCode": "ControlType_TextArea",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "方法参数",
      "isPrimaryKey": false,
      "tooltip": "JSON格式的参数数组，如: [\"param1\", 123]"
    },
    {
      "field": "description",
      "width": "200",
      "controlTypeCode": "ControlType_TextArea",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "任务描述",
      "isPrimaryKey": false
    },
    {
      "field": "status",
      "width": "100",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:0=停止,1=运行中,2=暂停",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": true,
      "isRequired": false,
      "showInAdd": false,
      "showInEdit": false,
      "columnName": "状态",
      "isPrimaryKey": false
    },
    {
      "field": "concurrent",
      "width": "100",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:0=否,1=是",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "允许并发",
      "isPrimaryKey": false
    },
    {
      "field": "misfirePolicy",
      "width": "120",
      "controlTypeCode": "ControlType_Select",
      "dataSource": "static:SKIP=跳过,EXECUTE=立即执行",
      "isReadonly": false,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "错失执行策略",
      "isPrimaryKey": false
    },
    {
      "field": "timeout",
      "width": "100",
      "controlTypeCode": "ControlType_Number",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": true,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "超时时间(秒)",
      "isPrimaryKey": false
    },
    {
      "field": "retryTimes",
      "width": "100",
      "controlTypeCode": "ControlType_Number",
      "dataSource": "",
      "isReadonly": false,
      "isHidden": true,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": true,
      "showInEdit": true,
      "columnName": "重试次数",
      "isPrimaryKey": false
    },
    {
      "field": "createTime",
      "width": "160",
      "controlTypeCode": "ControlType_DateTime",
      "dataSource": "",
      "isReadonly": true,
      "isHidden": false,
      "isSearchable": false,
      "isRequired": false,
      "showInAdd": false,
      "showInEdit": false,
      "columnName": "创建时间",
      "isPrimaryKey": false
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
      "apiUrl": "/api/sys/scheduled-task/create",
      "apiMethod": "POST",
      "apiParams": "",
      "sqlText": "",
      "url": ""
    },
    {
      "buttonCode": "btn_edit",
      "buttonName": "编辑",
      "icon": "Edit",
      "typeCode": "ButtonType_EditButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 2,
      "apiUrl": "/api/sys/scheduled-task/update",
      "apiMethod": "PUT",
      "apiParams": "",
      "sqlText": "",
      "url": ""
    },
    {
      "buttonCode": "btn_delete",
      "buttonName": "删除",
      "icon": "Delete",
      "typeCode": "ButtonType_DeleteButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 3,
      "apiUrl": "/api/sys/scheduled-task/delete",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": ""
    },
    {
      "buttonCode": "btn_start",
      "buttonName": "启动",
      "icon": "VideoPlay",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 4,
      "apiUrl": "/api/sys/scheduled-task/start",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": "",
      "confirmMessage": "确认启动该任务吗？"
    },
    {
      "buttonCode": "btn_stop",
      "buttonName": "停止",
      "icon": "VideoPause",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 5,
      "apiUrl": "/api/sys/scheduled-task/stop",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": "",
      "confirmMessage": "确认停止该任务吗？"
    },
    {
      "buttonCode": "btn_pause",
      "buttonName": "暂停",
      "icon": "Clock",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 6,
      "apiUrl": "/api/sys/scheduled-task/pause",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": "",
      "confirmMessage": "确认暂停该任务吗？"
    },
    {
      "buttonCode": "btn_resume",
      "buttonName": "恢复",
      "icon": "RefreshRight",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 7,
      "apiUrl": "/api/sys/scheduled-task/resume",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": "",
      "confirmMessage": "确认恢复该任务吗？"
    },
    {
      "buttonCode": "btn_execute_now",
      "buttonName": "立即执行",
      "icon": "CaretRight",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 8,
      "apiUrl": "/api/sys/scheduled-task/execute-now",
      "apiMethod": "POST",
      "apiParams": "{\\"taskId\\": \\"#{id}\\"}",
      "sqlText": "",
      "url": "",
      "confirmMessage": "确认立即执行该任务吗？"
    },
    {
      "buttonCode": "btn_logs",
      "buttonName": "执行日志",
      "icon": "Document",
      "typeCode": "MenuType_OperationButton",
      "menuPositionCode": "MenuPosition_Row",
      "sortNumber": 9,
      "pageUrl": "/system/scheduled-task-logs?taskId=#{id}",
      "pageType": "route",
      "displayMode": "dialog",
      "dialogType": "ScheduledTaskLogsDialog",
      "sqlText": "",
      "url": "",
      "apiUrl": "",
      "apiMethod": "",
      "apiParams": ""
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
    "methodParams": {"label": {"zh-CN": "方法参数"}},
    "description": {"label": {"zh-CN": "任务描述"}},
    "status": {"label": {"zh-CN": "状态"}},
    "concurrent": {"label": {"zh-CN": "允许并发"}},
    "misfirePolicy": {"label": {"zh-CN": "错失执行策略"}},
    "timeout": {"label": {"zh-CN": "超时时间"}},
    "retryTimes": {"label": {"zh-CN": "重试次数"}},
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
    "btn_execute_now": {"label": {"zh-CN": "立即执行"}},
    "btn_logs": {"label": {"zh-CN": "执行日志"}}
  }
}',
    'sys_scheduled_task',
    'simple',
    1,
    1,
    'admin',
    NOW(),
    NULL,
    NULL,
    NULL
);

-- ========================================
-- 使用说明
-- ========================================
-- 1. 将上面的 [使用雪花算法生成的ID] 替换为实际的雪花ID
-- 2. 如果需要按钮权限表，可以根据菜单ID添加按钮记录到 sys_button 表
-- 3. Cron表达式格式：秒 分 时 日 月 周
--    - 0 0 2 * * ?  => 每天凌晨2点执行
--    - 0 0 */1 * * ? => 每小时执行一次
--    - 0 */5 * * * ? => 每5分钟执行一次
--    - 0 0 12 * * MON => 每周一中午12点执行
-- 4. Bean名称必须是Spring容器中已注册的Bean
-- 5. 常用Bean示例：
--    - exportTaskCleanupTask (导出任务清理)
--    - 自定义的@Component或@Service类名(首字母小写)
