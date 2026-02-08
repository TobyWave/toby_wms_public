package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 数据导出响应DTO
 */
@Data
public class DataExportResponse {

    /**
     * 主表名称
     */
    private String masterTableName;

    /**
     * 主表数据
     */
    private List<Map<String, Object>> masterData;

    /**
     * 主表列配置（用于生成表头）
     */
    private List<Map<String, Object>> masterColumns;

    /**
     * 从表数据列表（每个从表包含表名、数据和列配置）
     */
    private List<DetailTableData> detailTables;

    /**
     * 导出时间
     */
    private String exportTime;

    @Data
    public static class DetailTableData {
        /**
         * 从表名称
         */
        private String tableName;

        /**
         * 从表显示名称
         */
        private String displayName;

        /**
         * 从表数据（按主表记录分组，key为主表主键值，value为该记录的从表数据）
         */
        private Map<String, List<Map<String, Object>>> data;

        /**
         * 从表列配置（用于生成表头）
         */
        private List<Map<String, Object>> columns;
    }
}
