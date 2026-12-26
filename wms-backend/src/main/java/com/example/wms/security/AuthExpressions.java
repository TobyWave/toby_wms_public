package com.example.wms.security;

/**
 * 仅内置 admin 账号免菜单授权校验，其余所有角色均按对应系统菜单权限放行。
 */
public final class AuthExpressions {

    public static final String ADMIN = "isAuthenticated() and authentication.name == 'admin'";

    public static final String MENU = ADMIN + " or @lowCodeAccessService.hasMenuGrant('menu')";
    public static final String ROLE = ADMIN + " or @lowCodeAccessService.hasMenuGrant('role')";
    public static final String USER = ADMIN + " or @lowCodeAccessService.hasMenuGrant('user')";
    public static final String DICT = ADMIN + " or @lowCodeAccessService.hasMenuGrant('dict')";
    public static final String CONFIG = ADMIN + " or @lowCodeAccessService.hasMenuGrant('config')";
    public static final String SCHEDULED_TASK = ADMIN + " or @lowCodeAccessService.hasMenuGrant('scheduled-task')";
    public static final String NOTIFICATIONS = ADMIN + " or @lowCodeAccessService.hasMenuGrant('notifications')";
    public static final String OPER_LOG = ADMIN + " or @lowCodeAccessService.hasMenuGrant('oper-log')";
    public static final String API_LOG = ADMIN + " or @lowCodeAccessService.hasMenuGrant('api-log')";
    public static final String HOMEPAGE_CONFIG = ADMIN + " or @lowCodeAccessService.hasMenuGrant('homepage-config')";
    public static final String AI_MODEL = ADMIN + " or @lowCodeAccessService.hasMenuGrant('ai-model')";

    private AuthExpressions() {
    }
}
