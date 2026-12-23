package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class MenuRevision {
    private MenuRevision() {}

    // 只比较发布内容，不依赖数据库时间戳精度。
    public static String of(SysMenu m) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (Object value : new Object[]{m.getId(), m.getPageName(), m.getMenuCode(), m.getTypeCode(), m.getIcon(),
                    m.getMenuPositionCode(), m.getParentId(), m.getSortNumber(), m.getUrl(), m.getLinkType(),
                    m.getSqlText(), m.getConfigJson(), m.getI18nJson(), m.getTableName(), m.getPageType(),
                    m.getStatus(), m.getRemark()}) {
                String s = value == null ? "-1:" : value.toString().length() + ":" + value;
                digest.update(s.getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
