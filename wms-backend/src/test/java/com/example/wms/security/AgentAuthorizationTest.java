package com.example.wms.security;

import com.example.wms.modules.agent.AgentController;
import com.example.wms.modules.agent.AgentService;
import com.example.wms.modules.agent.ModelAdminController;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.TestPropertySource(properties = {
        "agent.enabled=true",
        "agent.settings.dir=target/test-agent-settings/authorization",
        "agent.designer.providers=team=https://model.example/chat",
        "agent.designer.users=designer",
        "agent.designer.dictionary=demo_items=zone,qty"
})
@Import({AgentController.class, AgentService.class, ModelAdminController.class})
class AgentAuthorizationTest extends SecurityMvcSlice {
    @Test
    @WithMockUser
    void modelManagementRequiresAdmin() throws Exception {
        String url = "/api/agent/admin/designer";
        mockMvc.perform(get(url)).andExpect(status().isForbidden());
        for (var request : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[]{
                put(url), post(url + "/models"), post(url + "/test")}) {
            mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithMockUser(username = "nti", roles = "SUPERADMIN")
    void superAdminRoleRequiresAiModelMenuGrantForModelManagement() throws Exception {
        mockMvc.perform(get("/api/agent/admin/designer")).andExpect(status().isForbidden());
        org.mockito.Mockito.when(lowCodeAccessService.hasMenuGrant("ai-model")).thenReturn(true);
        mockMvc.perform(get("/api/agent/admin/designer")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("env")).andExpect(jsonPath("$.data.key").doesNotExist());
    }

    @Test
    @WithMockUser(username = "admin", roles = "USER")
    void builtInAdminCanAccessModelManagementWithoutMenuGrant() throws Exception {
        mockMvc.perform(get("/api/agent/admin/designer")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("env")).andExpect(jsonPath("$.data.key").doesNotExist());
    }

    @Test
    @WithMockUser(username = "designer", roles = "ADMIN")
    void designerCanSaveAndClearWithoutReadingSecret() throws Exception {
        org.mockito.Mockito.when(lowCodeAccessService.hasMenuGrant("menu")).thenReturn(true);
        mockMvc.perform(post("/api/agent/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"team","model":"test","key":"test-only"}
                                """)).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/agent/profile")).andExpect(jsonPath("$.data.provider").value("team"))
                .andExpect(jsonPath("$.data.key").doesNotExist());
        mockMvc.perform(get("/api/agent/fields?table=demo_items")).andExpect(jsonPath("$.data[1]").value("qty"));
        mockMvc.perform(get("/api/agent/capabilities")).andExpect(jsonPath("$.data.designer").value(true))
                .andExpect(jsonPath("$.data.copilot").value(false));
        mockMvc.perform(delete("/api/agent/profile")).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/agent/capabilities")).andExpect(jsonPath("$.data.designer").value(false));
    }

    @Test
    void anonymousCannotReadCapabilities() throws Exception {
        mockMvc.perform(get("/api/agent/capabilities")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void regularUserCannotDraft() throws Exception {
        mockMvc.perform(post("/api/agent/draft").contentType(MediaType.APPLICATION_JSON)
                .content("{\"prompt\":\"test\",\"context\":\"\"}")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void profileDictionaryAndPlanRequireMenuPermission() throws Exception {
        for (String path : new String[]{"profile", "tables", "fields?table=demo_items"}) {
            mockMvc.perform(get("/api/agent/" + path)).andExpect(status().isForbidden());
        }
        for (String path : new String[]{"profile", "plan"}) {
            mockMvc.perform(post("/api/agent/" + path).contentType(MediaType.APPLICATION_JSON)
                    .content("{}")).andExpect(status().isForbidden());
        }
        mockMvc.perform(delete("/api/agent/profile")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void disabledByDefault() throws Exception {
        mockMvc.perform(get("/api/agent/capabilities")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.designer").value(false))
                .andExpect(jsonPath("$.data.copilot").value(false));
    }
}
