package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.HelpDocResponse;
import com.example.wms.modules.system.dto.HelpDocSaveRequest;
import com.example.wms.modules.system.dto.HelpVersionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HelpDocServiceTest {

    private JdbcTemplate jdbc;
    private LowCodeAccessService access;
    private HelpDocService service;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("org.h2.Driver");
        ds.setUrl("jdbc:h2:mem:help_doc_" + System.nanoTime() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUsername("sa");
        ds.setPassword("");
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE fts_sys_help_version (
                  menu_id BIGINT, locale VARCHAR(8), version_no INT, action_type VARCHAR(16),
                  author VARCHAR(255), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, snapshot_json MEDIUMTEXT,
                  PRIMARY KEY(menu_id, locale, version_no))
                """);
        jdbc.execute("""
                CREATE TABLE fts_sys_help_content (
                  menu_id BIGINT, locale VARCHAR(8), translation TEXT, faq MEDIUMTEXT, images MEDIUMTEXT,
                  PRIMARY KEY(menu_id, locale))
                """);
        jdbc.execute("""
                CREATE TABLE fts_sys_menu (
                    id BIGINT PRIMARY KEY,
                    menu_code VARCHAR(32) DEFAULT 'demo_items', page_name VARCHAR(64) DEFAULT '项目',
                    page_type VARCHAR(32) DEFAULT 'simple',
                    status INT NOT NULL,
                    deleted INT NOT NULL DEFAULT 0
                )
                """);
        jdbc.execute("""
                CREATE TABLE fts_sys_help_doc (
                    menu_id BIGINT NOT NULL PRIMARY KEY,
                    intro VARCHAR(1000) NOT NULL DEFAULT '',
                    steps VARCHAR(8000) NOT NULL DEFAULT '',
                    cautions VARCHAR(3000) NOT NULL DEFAULT '',
                    `auto` TINYINT NOT NULL DEFAULT 1
                )
                """);
        jdbc.update("INSERT INTO fts_sys_menu(id, status, deleted) VALUES (11, 1, 0), (12, 0, 0), (13, 1, 1)");
        access = mock(LowCodeAccessService.class);
        service = new HelpDocService(jdbc, access);
        when(access.isAdmin()).thenReturn(true);
    }

    @Test
    void getReturnsEmptyDefaultsWhenNoRecord() {
        HelpDocResponse response = service.get(11L);
        assertEquals("", response.getIntro());
        assertEquals("", response.getSteps());
        assertEquals("", response.getCautions());
        assertTrue(response.getAuto());
    }

    @Test
    void saveThenGetRoundTrip() {
        service.save(saveRequest(11L, "介绍", "步骤", "注意", false));
        HelpDocResponse response = service.get(11L);
        assertEquals("介绍", response.getIntro());
        assertEquals("步骤", response.getSteps());
        assertEquals("注意", response.getCautions());
        assertFalse(response.getAuto());

        var change = saveRequest(11L, "新介绍", "新步骤", "新注意", true);
        change.setVersion(response.getVersion());
        service.save(change);
        HelpDocResponse updated = service.get(11L);
        assertEquals("新介绍", updated.getIntro());
        assertEquals("新步骤", updated.getSteps());
        assertEquals("新注意", updated.getCautions());
        assertTrue(updated.getAuto());
        verify(access, org.mockito.Mockito.atLeastOnce()).requireManagementMenu("menu");
    }

    @Test
    void saveTreatsNullTextAsEmptyAndNullAutoAsTrue() {
        HelpDocSaveRequest request = new HelpDocSaveRequest();
        request.setMenuId(11L);
        request.setVersion(0);
        service.save(request);
        HelpDocResponse response = service.get(11L);
        assertEquals("", response.getIntro());
        assertEquals("", response.getSteps());
        assertEquals("", response.getCautions());
        assertTrue(response.getAuto());
    }

    @Test
    void saveRejectsOverLimitText() {
        assertEquals("功能介绍最多 1000 字",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(11L, "a".repeat(1001), "", "", true)))
                        .getMessage());
        assertEquals("操作步骤最多 8000 字",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(11L, "", "b".repeat(8001), "", true)))
                        .getMessage());
        assertEquals("注意事项最多 3000 字",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(11L, "", "", "c".repeat(3001), true)))
                        .getMessage());
        assertTrue(jdbc.queryForList("SELECT menu_id FROM fts_sys_help_doc").isEmpty());
    }

    @Test
    void saveAllowsDisabledUndeletedMenuAndRejectsDeletedOrMissing() {
        service.save(saveRequest(12L, "停用菜单说明", "", "", true));
        assertEquals("停用菜单说明",
                jdbc.queryForObject("SELECT intro FROM fts_sys_help_doc WHERE menu_id=?", String.class, 12L));

        assertEquals("菜单不存在",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(13L, "x", "", "", true))).getMessage());
        assertEquals("菜单不存在",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(99L, "x", "", "", true))).getMessage());
    }

    @Test
    void getRejectsDisabledDeletedOrMissingMenu() {
        assertEquals("菜单不存在或未启用",
                assertThrows(BusinessException.class, () -> service.get(12L)).getMessage());
        assertEquals("菜单不存在或未启用",
                assertThrows(BusinessException.class, () -> service.get(13L)).getMessage());
        assertEquals("菜单不存在或未启用",
                assertThrows(BusinessException.class, () -> service.get(99L)).getMessage());
        assertEquals("菜单ID不能为空",
                assertThrows(BusinessException.class, () -> service.get(null)).getMessage());
    }

    @Test
    void getAllowsMenuGrantWithoutBusinessMenuPermission() {
        when(access.isAdmin()).thenReturn(false);
        when(access.hasMenuGrant("menu")).thenReturn(true);
        HelpDocResponse response = service.get(11L);
        assertTrue(response.getAuto());
        verify(access, never()).requireMenu(11L);
    }

    @Test
    void getRequiresBusinessMenuPermissionForRegularUser() {
        when(access.isAdmin()).thenReturn(false);
        when(access.hasMenuGrant("menu")).thenReturn(false);
        SysMenu menu = new SysMenu();
        menu.setId(11L);
        when(access.requireMenu(11L)).thenReturn(menu);

        HelpDocResponse response = service.get(11L);
        assertEquals("", response.getIntro());
        verify(access).requireMenu(11L);

        doThrow(new BusinessException("无权访问该菜单")).when(access).requireMenu(11L);
        assertEquals("无权访问该菜单",
                assertThrows(BusinessException.class, () -> service.get(11L)).getMessage());
    }

    @Test
    void saveRequiresMenuManagementGrant() {
        doThrow(new BusinessException("无对应的系统管理菜单权限")).when(access).requireManagementMenu("menu");
        assertEquals("无对应的系统管理菜单权限",
                assertThrows(BusinessException.class, () -> service.save(saveRequest(11L, "x", "", "", true))).getMessage());
        assertTrue(jdbc.queryForList("SELECT menu_id FROM fts_sys_help_doc").isEmpty());
    }

    @Test
    void localizedHelpFallsBackAndFiltersFaq() {
        var request = saveRequest(11L, "中文", "", "", false);
        request.setLocale("zh-CN");
        request.setFaq(java.util.List.of(new HelpDocResponse.Faq("问题", "处理", true)));
        service.save(request);
        assertEquals("中文", service.get(11L, "th-TH").getIntro());
        assertTrue(service.faq("th-TH").isEmpty());
        when(access.readableMenuIds()).thenReturn(java.util.Set.of(11L));
        assertEquals("问题", service.faq("th-TH").getFirst().faq().question());
        request.setLocale("en-US");
        request.setIntro("Guide");
        request.setFaq(java.util.List.of());
        service.save(request);
        assertEquals("Guide", service.get(11L, "en-US").getIntro());
        assertTrue(service.faq("en-US").isEmpty());
        assertEquals("中文", service.get(11L).getIntro());
        assertThrows(BusinessException.class, () -> service.get(11L, "invalid"));
    }

    @Test
    void validatesImagePayloadAndFaq() throws Exception {
        var request = saveRequest(11L, "截图", "", "", true);
        request.setImages(java.util.List.of(new HelpDocResponse.Image("", "data:image/png;base64,AAAA")));
        assertThrows(BusinessException.class, () -> service.save(request));
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, 1), "png", bytes);
        String url = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(bytes.toByteArray());
        request.setImages(java.util.List.of(new HelpDocResponse.Image("示例", url)));
        service.save(request);
        assertEquals(url, service.get(11L).getImages().getFirst().dataUrl());
        request.setFaq(java.util.List.of(new HelpDocResponse.Faq("", "回答", false)));
        assertThrows(BusinessException.class, () -> service.save(request));
    }

    @Test
    void baselineRestoreAndConcurrentSave() {
        jdbc.update("INSERT INTO fts_sys_help_doc(menu_id,intro) VALUES(11,'旧文档')");
        var query = new HelpVersionRequest(11L, "zh-CN", 0, null);
        var first = saveRequest(11L, "新版", "", "", true);
        service.save(first);
        assertEquals("旧文档", service.snapshot(query).getIntro());
        assertThrows(BusinessException.class, () -> service.save(first));
        first.setVersion(1);
        service.save(first);
        assertEquals(2, service.history(query).size());
        service.restore(new HelpVersionRequest(11L, "zh-CN", 1, 0));
        assertEquals("旧文档", service.get(11L).getIntro());
        assertEquals(2, service.get(11L).getVersion());
        assertEquals("RESTORE", service.history(query).getFirst().action());
        assertTrue(service.updates("en-US").isEmpty());
        when(access.readableMenuIds()).thenReturn(java.util.Set.of(11L));
        assertEquals(2, service.updates("en-US").getFirst().version());
        var en = saveRequest(11L, "English", "", "", true);
        en.setLocale("en-US");
        service.save(en);
        assertEquals(1, service.updates("en-US").getFirst().version());
        assertEquals(2, service.get(11L,"th-TH").getVersion());
    }

    @Test
    void importChecksCodeOverwriteAndVersion() {
        var doc = saveRequest(11L, "导入", "", "", true);
        doc.setLocale("zh-CN");
        doc.setMenuCode("wrong");
        doc.setImages(java.util.List.of());
        doc.setFaq(java.util.List.of());
        assertEquals(3, service.catalog().size());
        assertThrows(BusinessException.class, () -> service.importDoc(doc));
        doc.setMenuCode("demo_items");
        service.importDoc(doc);
        assertEquals(1, service.catalog().stream().filter(HelpDocResponse.Catalog::exists).count());
        doc.setIntro("替换");
        doc.setVersion(1);
        assertThrows(BusinessException.class, () -> service.importDoc(doc));
        doc.setOverwrite(true);
        service.importDoc(doc);
        assertThrows(BusinessException.class, () -> service.importDoc(doc));
        assertEquals("替换", service.get(11L).getIntro());
    }

    private static HelpDocSaveRequest saveRequest(Long menuId, String intro, String steps, String cautions, Boolean auto) {
        HelpDocSaveRequest request = new HelpDocSaveRequest();
        request.setVersion(0);
        request.setMenuId(menuId);
        request.setIntro(intro);
        request.setSteps(steps);
        request.setCautions(cautions);
        request.setAuto(auto);
        return request;
    }
}
