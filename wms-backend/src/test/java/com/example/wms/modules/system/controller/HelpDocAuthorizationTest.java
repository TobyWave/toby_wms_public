package com.example.wms.modules.system.controller;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.config.SecurityConfig;
import com.example.wms.exception.GlobalExceptionHandler;
import com.example.wms.modules.system.dto.HelpDocResponse;
import com.example.wms.modules.system.service.HelpDocService;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.example.wms.security.JwtAuthenticationEntryPoint;
import com.example.wms.security.JwtAuthenticationFilter;
import com.example.wms.security.JwtUtils;
import com.example.wms.security.MapperScanMocks;
import com.example.wms.security.UserDetailsServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HelpDocController.class)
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
class HelpDocAuthorizationTest extends MapperScanMocks {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HelpDocService helpDocService;

    @MockBean(name = "lowCodeAccessService")
    private LowCodeAccessService lowCodeAccessService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @MockBean
    private JdbcTemplate jdbcTemplate;

    @Test
    void anonymousHelpEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/sys/help/updates")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/sys/help/faq")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/sys/help/get").contentType(MediaType.APPLICATION_JSON).content("{\"menuId\":11}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(post("/api/sys/help/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuId\":11,\"intro\":\"\",\"steps\":\"\",\"cautions\":\"\",\"auto\":true}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        verifyNoInteractions(helpDocService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void historyAndTransferRequireManagement() throws Exception {
        mockMvc.perform(get("/api/sys/help/catalog")).andExpect(status().isForbidden());
        for (String endpoint : java.util.List.of("history", "snapshot", "restore", "import")) {
            mockMvc.perform(post("/api/sys/help/" + endpoint).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"menuId\":11,\"locale\":\"zh-CN\",\"version\":1}"))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(helpDocService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void readsLocalizedQuestionsAndPreservesLongMenuIds() throws Exception {
        var faq = new HelpDocResponse.Faq("Where?", "Check location", true);
        when(helpDocService.faq("en-US")).thenReturn(java.util.List.of(
                new HelpDocResponse.Entry("9007199254740993", faq)));
        mockMvc.perform(get("/api/sys/help/faq").param("locale", "en-US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].menuId").value("9007199254740993"))
                .andExpect(jsonPath("$.data[0].faq.exception").value(true));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void regularUserCanReadHelpButCannotSave() throws Exception {
        when(helpDocService.get(11L)).thenReturn(new HelpDocResponse("", "", "", true));
        mockMvc.perform(post("/api/sys/help/get").contentType(MediaType.APPLICATION_JSON).content("{\"menuId\":11}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.intro").value(""))
                .andExpect(jsonPath("$.data.auto").value(true));
        verify(helpDocService).get(11L);

        mockMvc.perform(post("/api/sys/help/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuId\":11,\"intro\":\"x\",\"steps\":\"\",\"cautions\":\"\",\"auto\":true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        verify(helpDocService, never()).save(any());
    }

    @Test
    @WithMockUser(username = "nti", authorities = "ROLE_USER")
    void menuGrantCanSaveHelp() throws Exception {
        when(lowCodeAccessService.hasMenuGrant("menu")).thenReturn(true);
        mockMvc.perform(post("/api/sys/help/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuId\":11,\"intro\":\"介绍\",\"steps\":\"步骤\",\"cautions\":\"注意\",\"auto\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(helpDocService).save(any());
    }

    @Test
    @WithMockUser(username = "nti", authorities = {"ROLE_ADMIN", "ROLE_SUPERADMIN"})
    void adminRolesWithoutMenuGrantCannotSaveHelp() throws Exception {
        mockMvc.perform(post("/api/sys/help/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuId\":11,\"intro\":\"介绍\",\"steps\":\"步骤\",\"cautions\":\"注意\",\"auto\":true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        verify(helpDocService, never()).save(any());
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_USER")
    void builtInAdminCanReadAndSaveHelp() throws Exception {
        when(helpDocService.get(11L)).thenReturn(new HelpDocResponse("介绍", "步骤", "注意", false));
        mockMvc.perform(post("/api/sys/help/get").contentType(MediaType.APPLICATION_JSON).content("{\"menuId\":11}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.intro").value("介绍"))
                .andExpect(jsonPath("$.data.steps").value("步骤"))
                .andExpect(jsonPath("$.data.cautions").value("注意"))
                .andExpect(jsonPath("$.data.auto").value(false));
        mockMvc.perform(post("/api/sys/help/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuId\":11,\"intro\":\"介绍\",\"steps\":\"步骤\",\"cautions\":\"注意\",\"auto\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(helpDocService).save(any());
    }
}
