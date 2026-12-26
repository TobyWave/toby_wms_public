package com.example.wms.service;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.config.SecurityConfig;
import com.example.wms.controller.FileUploadController;
import com.example.wms.exception.BusinessException;
import com.example.wms.exception.GlobalExceptionHandler;
import com.example.wms.security.JwtAuthenticationEntryPoint;
import com.example.wms.security.JwtAuthenticationFilter;
import com.example.wms.security.JwtUtils;
import com.example.wms.security.MapperScanMocks;
import com.example.wms.security.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {FileUploadController.class, com.example.wms.controller.SystemResourceController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        JwtUtils.class,
        GlobalExceptionHandler.class,
        FileUploadService.class,
        SystemResourceService.class,
        FileUploadSecurityTest.Database.class,
        FileUploadConfig.class
})
@TestPropertySource(properties = {
        "jwt.secret=0123456789abcdef0123456789abcdef",
        "jwt.expiration=3600000"
})
@AutoConfigureMockMvc
class FileUploadSecurityTest extends MapperScanMocks {

    @org.springframework.boot.test.context.TestConfiguration
    static class Database {
        @org.springframework.context.annotation.Bean
        org.springframework.jdbc.core.JdbcTemplate jdbcTemplate() {
            var db = new org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder()
                    .generateUniqueName(true).setType(org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType.H2)
                    .build();
            var jdbc = new org.springframework.jdbc.core.JdbcTemplate(db);
            jdbc.execute("CREATE TABLE fts_sys_config(config_key VARCHAR PRIMARY KEY, config_value VARCHAR, deleted INT DEFAULT 0, status INT DEFAULT 1)");
            jdbc.execute("CREATE TABLE fts_sys_resource(resource_url VARCHAR PRIMARY KEY, resource_key VARCHAR, content_type VARCHAR, file_data BLOB, create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            return jdbc;
        }
    }

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Autowired
    private SystemResourceService resources;

    private static final byte[] PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
    };
    private static final byte[] PDF = "%PDF-1.4\n".getBytes();
    private static final byte[] ICO = new byte[]{0x00, 0x00, 0x01, 0x00, 0x01, 0x00};

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FileUploadService fileUploadService;

    @Autowired
    private FileUploadConfig fileUploadConfig;

    @MockBean(name = "lowCodeAccessService")
    private com.example.wms.modules.system.service.LowCodeAccessService access;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void useTempDir() {
        fileUploadConfig.setUploadDir(tempDir.toString());
    }

    @Test
    void blockedExtensionsAreRejected() {
        for (String extension : new String[]{"html", "htm", "svg", "js", "jsp"}) {
            MockMultipartFile file = new MockMultipartFile("file", "a." + extension, "text/plain", "<html></html>".getBytes());
            assertThrows(BusinessException.class, () -> fileUploadService.uploadFile(file, "documents"));
        }
    }

    @Test
    void pngExtensionWithMarkupIsRejected() {
        MockMultipartFile html = new MockMultipartFile("file", "a.png", "image/png", "<html></html>".getBytes());
        MockMultipartFile svg = new MockMultipartFile("file", "b.png", "image/svg+xml", "<svg></svg>".getBytes());
        assertThrows(BusinessException.class, () -> fileUploadService.uploadImage(html));
        assertThrows(BusinessException.class, () -> fileUploadService.uploadImage(svg));
    }

    @Test
    void validPngIsStoredAndTargetCanBeDeleted() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "ok.png", "text/html", PNG);
        String url = fileUploadService.uploadImage(file);
        assertTrue(url.contains("/images/"));
        Path stored = Files.list(tempDir.resolve("images")).findFirst().orElseThrow();
        assertTrue(Files.deleteIfExists(stored));
    }

    @Test
    void traversalIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "../a.pdf", "application/pdf", PDF);
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFile(file, "documents"));
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFile(
                new MockMultipartFile("file", "a.pdf", "application/pdf", PDF), "../secret"));
        assertThrows(IllegalArgumentException.class, () -> fileUploadService.resolveDownload("../secret"));
    }

    @Test
    void downloadWithoutTokenIs401() throws Exception {
        mockMvc.perform(get("/api/file/content").param("path", "documents/a.pdf"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void downloadOutsideRootIs400AndResponsesCarryNosniff() throws Exception {
        mockMvc.perform(get("/api/file/content").param("path", "../secret"))
                .andExpect(status().isBadRequest());

        Files.createDirectories(tempDir.resolve("images"));
        Files.write(tempDir.resolve("images").resolve("ok.png"), PNG);
        mockMvc.perform(get("/api/file/content").param("path", "images/ok.png"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("image/png")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")));

        Files.createDirectories(tempDir.resolve("documents"));
        Files.write(tempDir.resolve("documents").resolve("a.pdf"), PDF);
        mockMvc.perform(get("/api/file/content").param("path", "documents/a.pdf"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void invoicePdfUploadsAndReadsBack() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", PDF);
        String url = fileUploadService.uploadFile(file, "invoices");
        assertTrue(url.contains("/invoices/"));
        mockMvc.perform(get("/api/file/content").param("path", url))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("application/pdf")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void historicalFaviconPathIsReadable() throws Exception {
        Files.createDirectories(tempDir.resolve("favicon"));
        Files.write(tempDir.resolve("favicon").resolve("site.ico"), ICO);
        mockMvc.perform(get("/api/file/content").param("path", "/uploads/favicon/site.ico"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("image/x-icon")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void siblingPrefixAndParentTraversalAreRejected() throws Exception {
        Path sibling = tempDir.resolveSibling("uploads2");
        Files.createDirectories(sibling);
        Files.write(sibling.resolve("secret.pdf"), PDF);
        assertThrows(IllegalArgumentException.class, () -> fileUploadService.resolveDownload("../uploads2/secret.pdf"));
        assertThrows(IllegalArgumentException.class, () -> fileUploadService.resolveDownload("/uploads2/secret.pdf"));
        mockMvc.perform(get("/api/file/content").param("path", "../uploads2/secret.pdf"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/file/content").param("path", "/uploads2/secret.pdf"))
                .andExpect(status().isBadRequest());
        Files.deleteIfExists(sibling.resolve("secret.pdf"));
        Files.deleteIfExists(sibling);
    }

    @Test
    void disguisedIconContentIsRejectedAndValidIcoPngPass() {
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFavicon(
                new MockMultipartFile("file", "a.ico", "image/x-icon", "<html></html>".getBytes())));
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFavicon(
                new MockMultipartFile("file", "b.png", "image/png", "<svg></svg>".getBytes())));
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFavicon(
                new MockMultipartFile("file", "c.png", "image/png", "javascript:alert(1)".getBytes())));
        assertThrows(BusinessException.class, () -> fileUploadService.uploadFile(
                new MockMultipartFile("file", "a.ico", "image/x-icon", ICO), "documents"));
        String pngUrl = fileUploadService.uploadFavicon(new MockMultipartFile("file", "ok.png", "image/png", PNG));
        String icoUrl = fileUploadService.uploadFavicon(new MockMultipartFile("file", "ok.ico", "image/x-icon", ICO));
        assertTrue(pngUrl.contains("/favicon/"));
        assertTrue(icoUrl.contains("/favicon/"));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void faviconUploadRequiresAdmin() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "ok.png", "image/png", PNG);
        mockMvc.perform(multipart("/api/file/upload/file").file(file).param("category", "favicon"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void nonAdminFaviconVariantsAreRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "ok.png", "image/png", PNG);
        for (String category : new String[]{"favicon ", "Favicon", "FAVICON"}) {
            int status = mockMvc.perform(multipart("/api/file/upload/file").file(file).param("category", category))
                    .andReturn().getResponse().getStatus();
            assertTrue(status == 403 || status == 400, category + " -> " + status);
        }
        assertThrows(BusinessException.class, () -> fileUploadService.requireCategory("favicon "));
        assertEquals("favicon", fileUploadService.requireCategory("Favicon"));
        assertEquals("favicon", fileUploadService.requireCategory("FAVICON"));
    }

    @Test
    @WithMockUser(username = "nti", authorities = "ROLE_SUPERADMIN")
    void superAdminRoleRequiresConfigMenuGrantToUploadFavicon() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "site.ico", "image/x-icon", ICO);
        mockMvc.perform(multipart("/api/file/upload/file").file(file).param("category", "favicon"))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.when(access.hasMenuGrant("config")).thenReturn(true);
        mockMvc.perform(multipart("/api/file/upload/file").file(file).param("category", "favicon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.containsString("/favicon/")));
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_USER")
    void adminFaviconVariantsShareTheMagicBranch() throws Exception {
        MockMultipartFile png = new MockMultipartFile("file", "ok.png", "image/png", PNG);
        MockMultipartFile html = new MockMultipartFile("file", "bad.png", "image/png", "<html></html>".getBytes());
        for (String category : new String[]{"favicon", "Favicon", "FAVICON"}) {
            mockMvc.perform(multipart("/api/file/upload/file").file(png).param("category", category))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.containsString("/favicon/")));
            mockMvc.perform(multipart("/api/file/upload/file").file(html).param("category", category))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500));
        }
        mockMvc.perform(multipart("/api/file/upload/file").file(png).param("category", "favicon "))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void adminFaviconIcoIsInline() throws Exception {
        String url = fileUploadService.uploadFavicon(new MockMultipartFile("file", "ok.ico", "image/x-icon", ICO));
        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("image/x-icon")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")));
    }

    @Test
    void migratesLogoOnceAndServesWithoutDiskOrLogin() throws Exception {
        Path logo = Files.createDirectories(tempDir.resolve("system")).resolve("logo_old.png");
        Files.write(logo, PNG);
        jdbc.update("INSERT INTO fts_sys_config(config_key,config_value) VALUES ('system.logo','/uploads/system/logo_old.png'),('system.favicon','/uploads/favicon/missing.ico')");
        var migration = new SystemResourceMigration(jdbc, fileUploadConfig, fileUploadService, resources);
        migration.run(null);
        Files.delete(logo);
        migration.run(null);
        String url = jdbc.queryForObject("SELECT config_value FROM fts_sys_config WHERE config_key='system.logo'", String.class);
        assertTrue(url.startsWith("/api/sys/resource/logo/"));
        assertEquals("/uploads/favicon/missing.ico", jdbc.queryForObject("SELECT config_value FROM fts_sys_config WHERE config_key='system.favicon'", String.class));
        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(PNG));
    }
}
