package com.example.wms.common;

/**
 * 框架自有表的物理名。
 * <p>
 * 前缀固定为 {@code fts_sys_}，把本框架导入已有库时与对方系统的 {@code sys_*} 隔开。
 * 实体注解、手写 SQL 和 {@code db} 脚本都用这里的名字。
 * 菜单里配置的业务 SQL 不要经过这里改写，对方的 {@code sys_menu} 仍然可以查询。
 */
public final class WmsTables {

    private WmsTables() {
    }

    public static final String PREFIX = "fts_sys_";

    public static final String API_LOG = PREFIX + "api_log";
    public static final String BUTTON = PREFIX + "button";
    public static final String CONFIG = PREFIX + "config";
    public static final String DASHBOARD_CONFIG = PREFIX + "dashboard_config";
    public static final String DATA_SOURCE = PREFIX + "data_source";
    public static final String DICT_ITEM = PREFIX + "dict_item";
    public static final String DICT_TYPE = PREFIX + "dict_type";
    public static final String EXPORT_TASK = PREFIX + "export_task";
    public static final String LANGUAGE = PREFIX + "language";
    public static final String MENU = PREFIX + "menu";
    public static final String MENU_ARCHIVE = PREFIX + "menu_archive";
    public static final String NOTIFICATION = PREFIX + "notification";
    public static final String OPER_LOG = PREFIX + "oper_log";
    public static final String RESOURCE = PREFIX + "resource";
    public static final String ROLE = PREFIX + "role";
    public static final String ROLE_BUTTON = PREFIX + "role_button";
    public static final String ROLE_MENU = PREFIX + "role_menu";
    public static final String SCHEDULED_TASK = PREFIX + "scheduled_task";
    public static final String SCHEDULED_TASK_LOG = PREFIX + "scheduled_task_log";
    public static final String USER = PREFIX + "user";
    public static final String USER_ROLE = PREFIX + "user_role";
}
