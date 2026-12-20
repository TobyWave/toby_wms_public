package com.example.wms.modules.system.dto;

import lombok.Data;

/**
 * 菜单导出数据
 */
@Data
public class MenuExportData {

    /**
     * 版本号
     */
    private String version = "1.0.0";

    /**
     * 导出时间
     */
    private String exportTime;

    /**
     * 导出人
     */
    private String exportedBy;

    /**
     * 菜单配置
     */
    private MenuConfigExport menu;

    /**
     * 菜单配置导出
     */
    @Data
    public static class MenuConfigExport {
        /**
         * 页面名称
         */
        private String pageName;
        private String menuCode;

        /**
         * 图标
         */
        private String icon;

        /**
         * 类型编码
         */
        private String typeCode;

        /**
         * 菜单位置编码
         */
        private String menuPositionCode;

        /**
         * 排序号
         */
        private Integer sortNumber;

        /**
         * 路由路径
         */
        private String url;

        /**
         * 链接类型
         */
        private String linkType;

        /**
         * SQL语句
         */
        private String sqlText;

        /**
         * 表名
         */
        private String tableName;

        /**
         * 页面类型
         */
        private String pageType;

        /**
         * 配置JSON
         */
        private String configJson;

        /**
         * 多语言配置JSON
         */
        private String i18nJson;
    }
}
