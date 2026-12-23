package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.HelpDocResponse;
import com.example.wms.modules.system.dto.HelpDocSaveRequest;
import com.example.wms.modules.system.dto.HelpVersionRequest;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import static com.example.wms.modules.system.service.HelpContent.*;

/**
 * 按稳定菜单 ID 读写帮助文档。查询走 JdbcTemplate 参数绑定。
 */
@Service
public class HelpDocService {

    static final int INTRO_LIMIT = 1000;
    static final int STEPS_LIMIT = 8000;
    static final int CAUTIONS_LIMIT = 3000;

    private final JdbcTemplate jdbc;
    private final LowCodeAccessService access;
    private final HelpVersions versions;

    public HelpDocService(JdbcTemplate jdbc, LowCodeAccessService access) {
        this.jdbc = jdbc;
        this.access = access;
        this.versions = new HelpVersions(jdbc);
    }

    @Transactional(readOnly = true)
    public HelpDocResponse get(Long menuId) {
        return get(menuId, "zh-CN");
    }

    @Transactional(readOnly = true)
    public HelpDocResponse get(Long menuId, String locale) {
        requireReadableMenu(menuId);
        String lang = language(locale);
        HelpDocResponse result = read(menuId, lang);
        result.setVersion(versions.current(menuId, result.getLocale()));
        return result;
    }

    private HelpDocResponse read(Long menuId, String lang) {
        List<HelpDocResponse> localized = jdbc.query("""
                SELECT locale, translation, faq, images FROM fts_sys_help_content
                WHERE menu_id=? AND locale IN (?, 'zh-CN') ORDER BY (locale=?) DESC LIMIT 1
                """, (rs, i) -> {
            String body = rs.getString("translation");
            HelpDocResponse doc = body == null ? defaults() : decode(body, HelpDocResponse.class);
            doc.setLocale(rs.getString("locale"));
            doc.setFaq(List.of(decode(rs.getString("faq"), HelpDocResponse.Faq[].class)));
            doc.setImages(List.of(decode(rs.getString("images"), HelpDocResponse.Image[].class)));
            return doc;
        }, menuId, lang, lang);
        HelpDocResponse doc = localized.isEmpty() ? defaults() : localized.getFirst();
        if (!"zh-CN".equals(doc.getLocale())) return doc;
        HelpDocResponse base = chinese(menuId);
        base.setFaq(doc.getFaq());
        base.setImages(doc.getImages());
        return base;
    }

    public List<HelpDocResponse.Entry> faq(String locale) {
        String lang = language(locale);
        var allowed = access.readableMenuIds();
        List<HelpDocResponse.Entry> result = new ArrayList<>();
        if (allowed.isEmpty()) return result;
        jdbc.query("""
                SELECT h.menu_id, h.faq FROM fts_sys_help_content h
                JOIN fts_sys_menu m ON m.id=h.menu_id AND m.deleted=0 AND m.status=1
                WHERE h.locale=? OR (h.locale='zh-CN' AND NOT EXISTS
                  (SELECT 1 FROM fts_sys_help_content t WHERE t.menu_id=h.menu_id AND t.locale=?))
                ORDER BY h.menu_id
                """, rs -> {
            long id = rs.getLong("menu_id");
            if (!allowed.contains(id)) return;
            for (var item : decode(rs.getString("faq"), HelpDocResponse.Faq[].class)) {
                result.add(new HelpDocResponse.Entry(String.valueOf(id), item));
            }
        }, lang, lang);
        return result;
    }

    private HelpDocResponse chinese(Long menuId) {
        List<HelpDocResponse> rows = jdbc.query(
                "SELECT intro, steps, cautions, `auto` FROM fts_sys_help_doc WHERE menu_id=?",
                (rs, i) -> new HelpDocResponse(
                        emptyIfNull(rs.getString("intro")),
                        emptyIfNull(rs.getString("steps")),
                        emptyIfNull(rs.getString("cautions")),
                        rs.getBoolean("auto")),
                menuId);
        if (rows.isEmpty()) {
            return defaults();
        }
        return rows.getFirst();
    }

    public List<HelpDocResponse.Catalog> catalog() {
        access.requireManagementMenu("menu");
        return versions.catalog();
    }

    public List<HelpDocResponse.Update> updates(String locale) {
        var changes = versions.updates(language(locale));
        if (changes.isEmpty()) return List.of();
        var ids = access.readableMenuIds();
        return changes.stream().filter(row -> ids.contains(Long.valueOf(row.menuId()))).toList();
    }

    public List<HelpDocResponse.Revision> history(HelpVersionRequest request) {
        access.requireManagementMenu("menu");
        requireExistingMenu(request.menuId());
        return versions.history(request.menuId(), language(request.locale()));
    }

    public HelpDocResponse snapshot(HelpVersionRequest request) {
        access.requireManagementMenu("menu");
        requireExistingMenu(request.menuId());
        return versions.snapshot(request.menuId(), language(request.locale()), request.version());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void restore(HelpVersionRequest request) {
        access.requireManagementMenu("menu");
        var doc = versions.snapshot(request.menuId(), language(request.locale()), request.targetVersion());
        var save = new HelpDocSaveRequest();
        save.setMenuId(request.menuId());
        save.setLocale(request.locale());
        save.setVersion(request.version());
        save.setIntro(doc.getIntro());
        save.setSteps(doc.getSteps());
        save.setAuto(doc.getAuto());
        save.setCautions(doc.getCautions());
        save.setFaq(doc.getFaq());
        save.setImages(doc.getImages());
        publish(save, "RESTORE");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void importDoc(HelpDocSaveRequest request) {
        access.requireManagementMenu("menu");
        if (request.getLocale() == null || request.getMenuCode() == null || request.getMenuCode().isBlank()
                || request.getIntro() == null || request.getSteps() == null || request.getCautions() == null
                || request.getAuto() == null || request.getFaq() == null || request.getImages() == null) {
            throw new BusinessException("导入文档不完整");
        }
        publish(request, "IMPORT");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void save(HelpDocSaveRequest request) {
        access.requireManagementMenu("menu");
        publish(request, "SAVE");
    }

    private void publish(HelpDocSaveRequest request, String action) {
        if (request == null || request.getMenuId() == null) {
            throw new BusinessException("菜单ID不能为空");
        }
        long id = request.getMenuId();
        // 按菜单串行发布。锁定后重新检查编码和版本，防止预览后配置已变。
        var menus = jdbc.query("""
                SELECT menu_code,status,page_type FROM fts_sys_menu WHERE id=? AND deleted=0 FOR UPDATE
                """, (rs, i) -> rs.getInt("status") == 1 && !"directory".equals(rs.getString("page_type"))
                        && rs.getString("menu_code") != null && rs.getString("menu_code").equals(request.getMenuCode()), id);
        if (menus.isEmpty()) throw new BusinessException("菜单不存在");
        if ("IMPORT".equals(action) && !menus.getFirst()) {
            throw new BusinessException("目标菜单已变化，请重新预览");
        }
        String intro = text(request.getIntro(), INTRO_LIMIT, "功能介绍最多 1000 字");
        String steps = text(request.getSteps(), STEPS_LIMIT, "操作步骤最多 8000 字");
        String cautions = text(request.getCautions(), CAUTIONS_LIMIT, "注意事项最多 3000 字");
        boolean auto = request.getAuto() == null || request.getAuto();
        String lang = language(request.getLocale());
        int version = versions.current(id, lang);
        if (!Integer.valueOf(version).equals(request.getVersion())) {
            throw new BusinessException("操作说明版本已变化，请重新加载后再试");
        }
        boolean exists = versions.exists(id, lang);
        if (exists && "IMPORT".equals(action) && !Boolean.TRUE.equals(request.getOverwrite())) {
            throw new BusinessException("已有文档，未确认覆盖");
        }
        HelpDocResponse old = exists ? read(id, lang) : defaults();
        HelpDocResponse next = new HelpDocResponse(intro, steps, cautions, auto);
        next.setLocale(lang);
        next.setFaq(request.getFaq() == null ? old.getFaq() : request.getFaq());
        next.setImages(request.getImages() == null ? old.getImages() : request.getImages());
        validate(next.getFaq(), next.getImages());
        if (exists && old.equals(next)) return;
        if (exists && version == 0) versions.append(id, old, "BASELINE");
        next.setVersion(version + 1);
        versions.append(id, next, action);
        writeCurrent(id, next);
    }

    private void writeCurrent(long id, HelpDocResponse next) {
        String lang = next.getLocale();
        boolean chinese = "zh-CN".equals(lang);
        String intro = next.getIntro(), steps = next.getSteps(), cautions = next.getCautions();
        boolean auto = next.getAuto();
        String body = chinese ? null : encode(new HelpDocResponse(intro, steps, cautions, auto));
        String questions = encode(next.getFaq());
        String pictures = encode(next.getImages());
        jdbc.update("""
                INSERT INTO fts_sys_help_content(menu_id, locale, translation, faq, images) VALUES(?,?,?,?,?)
                ON DUPLICATE KEY UPDATE translation=?, faq=?, images=?
                """, id, lang, body, questions, pictures, body, questions, pictures);
        if (!chinese) return;
        jdbc.update("""
                INSERT INTO fts_sys_help_doc(menu_id, intro, steps, cautions, `auto`) VALUES(?,?,?,?,?)
                ON DUPLICATE KEY UPDATE intro=?, steps=?, cautions=?, `auto`=?
                """, id, intro, steps, cautions, auto, intro, steps, cautions, auto);
    }

    private void requireReadableMenu(Long menuId) {
        if (!Integer.valueOf(1).equals(menuStatus(menuId))) {
            throw new BusinessException("菜单不存在或未启用");
        }
        if (!access.isAdmin() && !access.hasMenuGrant("menu")) {
            access.requireMenu(menuId);
        }
    }

    private void requireExistingMenu(Long menuId) {
        if (menuStatus(menuId) == null) {
            throw new BusinessException("菜单不存在");
        }
    }

    private Integer menuStatus(Long menuId) {
        if (menuId == null) {
            throw new BusinessException("菜单ID不能为空");
        }
        List<Integer> rows = jdbc.queryForList(
                "SELECT status FROM fts_sys_menu WHERE id=? AND deleted=0", Integer.class, menuId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    private static String text(String value, int limit, String message) {
        String text = emptyIfNull(value);
        if (text.length() > limit) {
            throw new BusinessException(message);
        }
        return text;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    static HelpDocResponse defaults() {
        return new HelpDocResponse("", "", "", true);
    }
}
