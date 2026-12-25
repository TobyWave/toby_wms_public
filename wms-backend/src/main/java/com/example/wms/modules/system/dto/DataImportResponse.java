package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用 Excel 批量导入预校验与执行结果。
 */
@Data
public class DataImportResponse {

    private int totalRows;
    private int validRows;
    private int errorRows;
    private int importedCount;
    private boolean truncated;
    private List<ImportColumnMeta> columns = new ArrayList<>();
    private List<ImportRowResult> rows = new ArrayList<>();

    @Data
    public static class ImportColumnMeta {
        private String field;
        private String label;
        private boolean required;
        private String controlTypeCode;
    }

    @Data
    public static class ImportRowResult {
        private int rowNumber;
        private boolean valid;
        private List<String> errors = new ArrayList<>();
        private Map<String, String> values = new LinkedHashMap<>();
    }
}
