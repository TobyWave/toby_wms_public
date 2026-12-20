package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 菜单导入响应
 */
@Data
public class MenuImportResponse {

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 页面名称
     */
    private String pageName;

    /**
     * 警告信息
     */
    private List<String> warnings;

    /**
     * 配置差异预览
     */
    private Map<String, ConfigDiff> diffs;

    /**
     * 配置差异
     */
    @Data
    public static class ConfigDiff {
        /**
         * 字段名称
         */
        private String field;

        /**
         * 旧值
         */
        private String oldValue;

        /**
         * 新值
         */
        private String newValue;
    }
}
