package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.HelpDocResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

final class HelpVersions {
    private final JdbcTemplate jdbc;

    HelpVersions(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    int current(long id, String lang) {
        return jdbc.queryForObject("""
                SELECT COALESCE(MAX(version_no), 0) FROM fts_sys_help_version
                WHERE menu_id=? AND locale=?
                """, Integer.class, id, lang);
    }

    boolean exists(long id, String lang) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM fts_sys_help_content WHERE menu_id=? AND locale=?)
                    OR (?='zh-CN' AND EXISTS(SELECT 1 FROM fts_sys_help_doc WHERE menu_id=?))
                """, Boolean.class, id, lang, lang, id));
    }

    void append(long id, HelpDocResponse doc, String action) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String author = "BASELINE".equals(action) ? "—" : auth == null ? "system" : auth.getName();
        jdbc.update("""
                INSERT INTO fts_sys_help_version(menu_id,locale,version_no,action_type,author,snapshot_json)
                VALUES(?,?,?,?,?,?)
                """, id, doc.getLocale(), doc.getVersion(), action, author, HelpContent.encode(doc));
    }

    List<HelpDocResponse.Revision> history(long id, String lang) {
        return jdbc.query("""
                SELECT version_no, author, created_at, action_type FROM fts_sys_help_version
                WHERE menu_id=? AND locale=? ORDER BY version_no DESC
                """, (rs, i) -> new HelpDocResponse.Revision(rs.getInt(1), rs.getString(2),
                rs.getString(3), rs.getString(4)), id, lang);
    }

    HelpDocResponse snapshot(long id, String lang, Integer version) {
        if (version == null) throw new BusinessException("请选择版本");
        var rows = jdbc.queryForList("""
                SELECT snapshot_json FROM fts_sys_help_version
                WHERE menu_id=? AND locale=? AND version_no=?
                """, String.class, id, lang, version);
        if (rows.isEmpty()) throw new BusinessException("历史版本不存在");
        return HelpContent.decode(rows.getFirst(), HelpDocResponse.class);
    }

    List<HelpDocResponse.Catalog> catalog() {
        return jdbc.query("""
                SELECT m.id, m.menu_code, m.page_name, l.lang, COALESCE(v.latest,0),
                       (c.menu_id IS NOT NULL OR d.menu_id IS NOT NULL)
                FROM fts_sys_menu m
                CROSS JOIN (SELECT 'zh-CN' lang UNION ALL SELECT 'en-US' UNION ALL SELECT 'th-TH') l
                LEFT JOIN fts_sys_help_content c ON c.menu_id=m.id AND c.locale=l.lang
                LEFT JOIN fts_sys_help_doc d ON d.menu_id=m.id AND l.lang='zh-CN'
                LEFT JOIN (SELECT menu_id,locale,MAX(version_no) latest FROM fts_sys_help_version
                           GROUP BY menu_id,locale) v ON v.menu_id=m.id AND v.locale=l.lang
                WHERE m.deleted=0 AND m.status=1 AND m.page_type<>'directory'
                  AND m.menu_code IS NOT NULL AND m.menu_code<>''
                ORDER BY m.menu_code,l.lang
                """, (rs, i) -> new HelpDocResponse.Catalog(rs.getString(1), rs.getString(2),
                rs.getString(3), rs.getString(4), rs.getInt(5), rs.getBoolean(6)));
    }

    List<HelpDocResponse.Update> updates(String lang) {
        return jdbc.query("""
                SELECT v.menu_id, v.locale, MAX(v.version_no)
                FROM fts_sys_help_version v
                JOIN fts_sys_menu m ON m.id=v.menu_id AND m.deleted=0 AND m.status=1
                WHERE v.version_no>0 AND (v.locale=? OR (v.locale='zh-CN' AND NOT EXISTS
                  (SELECT 1 FROM fts_sys_help_content c WHERE c.menu_id=v.menu_id AND c.locale=?)))
                GROUP BY v.menu_id,v.locale
                """, (rs, i) -> new HelpDocResponse.Update(rs.getString(1),rs.getString(2),rs.getInt(3)), lang, lang);
    }
}
