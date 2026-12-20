package com.example.wms.security;

import com.example.wms.modules.dashboard.mapper.DashboardConfigMapper;
import com.example.wms.modules.dashboard.mapper.DataSourceMapper;
import com.example.wms.modules.system.mapper.ApiLogMapper;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.mapper.DictItemMapper;
import com.example.wms.modules.system.mapper.DictTypeMapper;
import com.example.wms.modules.system.mapper.LanguageMapper;
import com.example.wms.modules.system.mapper.MenuArchiveMapper;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.mapper.NotificationMapper;
import com.example.wms.modules.system.mapper.OperLogMapper;
import com.example.wms.modules.system.mapper.RoleButtonMapper;
import com.example.wms.modules.system.mapper.RoleMapper;
import com.example.wms.modules.system.mapper.RoleMenuMapper;
import com.example.wms.modules.system.mapper.ScheduledTaskLogMapper;
import com.example.wms.modules.system.mapper.ScheduledTaskMapper;
import com.example.wms.modules.system.mapper.SysConfigMapper;
import com.example.wms.modules.system.mapper.UserMapper;
import com.example.wms.modules.system.mapper.UserRoleMapper;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * {@code WmsApplication} 上的 {@code @MapperScan} 会被 WebMvc 切片带进来。
 * 这些 Mapper 没有 SqlSessionFactory，用 Mock 替换后上下文才能启动。
 */
public abstract class MapperScanMocks {

    @MockBean
    protected RoleMapper roleMapper;
    @MockBean
    protected UserRoleMapper userRoleMapper;
    @MockBean
    protected UserMapper userMapper;
    @MockBean
    protected SysConfigMapper sysConfigMapper;
    @MockBean
    protected ScheduledTaskMapper scheduledTaskMapper;
    @MockBean
    protected ScheduledTaskLogMapper scheduledTaskLogMapper;
    @MockBean
    protected RoleMenuMapper roleMenuMapper;
    @MockBean
    protected RoleButtonMapper roleButtonMapper;
    @MockBean
    protected OperLogMapper operLogMapper;
    @MockBean
    protected NotificationMapper notificationMapper;
    @MockBean
    protected MenuMapper menuMapper;
    @MockBean
    protected MenuArchiveMapper menuArchiveMapper;
    @MockBean
    protected LanguageMapper languageMapper;
    @MockBean
    protected DictTypeMapper dictTypeMapper;
    @MockBean
    protected DictItemMapper dictItemMapper;
    @MockBean
    protected ButtonMapper buttonMapper;
    @MockBean
    protected ApiLogMapper apiLogMapper;
    @MockBean
    protected DashboardConfigMapper dashboardConfigMapper;
    @MockBean
    protected DataSourceMapper dataSourceMapper;
}
