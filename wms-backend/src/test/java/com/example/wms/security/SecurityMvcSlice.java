package com.example.wms.security;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.config.SecurityConfig;
import com.example.wms.exception.GlobalExceptionHandler;
import com.example.wms.modules.auth.controller.AuthController;
import com.example.wms.modules.auth.service.AuthService;
import com.example.wms.modules.system.controller.DictController;
import com.example.wms.modules.system.controller.MenuController;
import com.example.wms.modules.system.controller.NotificationController;
import com.example.wms.modules.system.controller.OperLogController;
import com.example.wms.modules.system.controller.RoleController;
import com.example.wms.modules.system.controller.ScheduledTaskController;
import com.example.wms.modules.system.controller.SysConfigController;
import com.example.wms.modules.system.controller.UserController;
import com.example.wms.modules.system.service.DictService;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.example.wms.modules.system.service.MenuService;
import com.example.wms.modules.system.service.MenuTreeReorderService;
import com.example.wms.modules.system.service.NotificationService;
import com.example.wms.modules.system.service.OperLogService;
import com.example.wms.modules.system.service.RoleService;
import com.example.wms.modules.system.service.ScheduledTaskService;
import com.example.wms.modules.system.service.SysConfigService;
import com.example.wms.modules.system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        UserController.class,
        RoleController.class,
        ScheduledTaskController.class,
        OperLogController.class,
        SysConfigController.class,
        MenuController.class,
        DictController.class,
        AuthController.class,
        com.example.wms.modules.dashboard.controller.BiSourceController.class,
        NotificationController.class
})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        JwtUtils.class,
        GlobalExceptionHandler.class,
        FileUploadConfig.class
})
@TestPropertySource(properties = {
        "jwt.secret=0123456789abcdef0123456789abcdef",
        "jwt.expiration=3600000"
})
@AutoConfigureMockMvc
abstract class SecurityMvcSlice extends MapperScanMocks {

    @Autowired
    protected MockMvc mockMvc;

    @MockBean
    protected UserDetailsServiceImpl userDetailsService;

    @MockBean
    protected UserService userService;

    @MockBean
    protected RoleService roleService;

    @MockBean
    protected MenuService menuService;

    @MockBean
    protected MenuTreeReorderService menuTreeReorderService;

    @MockBean(name = "lowCodeAccessService")
    protected LowCodeAccessService lowCodeAccessService;

    @MockBean
    protected JdbcTemplate jdbcTemplate;

    @MockBean
    protected ScheduledTaskService scheduledTaskService;

    @MockBean
    protected OperLogService operLogService;

    @MockBean
    protected SysConfigService sysConfigService;

    @MockBean
    protected DictService dictService;

    @MockBean
    protected AuthService authService;


    @MockBean
    protected com.example.wms.modules.dashboard.service.impl.BiSourceService biSources;

    @MockBean
    protected NotificationService notificationService;
}
