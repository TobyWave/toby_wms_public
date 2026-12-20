package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.config.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.ColumnMapRowMapper;
import org.springframework.jdbc.core.PreparedStatementCallback;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
final class MenuWorkbookWriter {
    private final NamedParameterJdbcTemplate jdbc;

    void write(SysMenu menu, MenuConfigDO config, com.fasterxml.jackson.databind.JsonNode i18nRoot,
               List<DetailTableConfigDO> detailTablesToExport, String primaryKeyField,
               String finalMasterSql, Map<String, Object> exportParams, OutputStream output,
               java.util.function.IntConsumer progress) throws IOException {
        // 使用 SXSSFWorkbook 进行流式写入
        var workbook = new org.apache.poi.xssf.streaming.SXSSFWorkbook();
        try {
            var master = createMasterSheet(workbook, menu, config, i18nRoot);
            var details = createDetailSheets(workbook, detailTablesToExport, i18nRoot);
            // MySQL 流式结果集独占当前连接。联导和后台进度在无事务的写入阶段另取连接。
            jdbc.execute(finalMasterSql, exportParams, (PreparedStatementCallback<Void>) statement -> {
                if ("MySQL".equals(statement.getConnection().getMetaData().getDatabaseProductName())) {
                    statement.setFetchSize(Integer.MIN_VALUE);
                }
                var mapper = new ColumnMapRowMapper();
                var batch = new ArrayList<Map<String, Object>>(ExportDetailQuery.BATCH_SIZE);
                int count = 0;
                try (var rows = statement.executeQuery()) {
                    while (rows.next()) {
                        var row = mapper.mapRow(rows, count++);
                        master.append(row);
                        if (!details.isEmpty()) {
                            batch.add(row);
                            if (batch.size() == ExportDetailQuery.BATCH_SIZE) {
                                appendDetails(details, batch, primaryKeyField);
                            }
                        }
                        if (count % 1000 == 0) progress.accept(count);
                    }
                }
                if (!batch.isEmpty()) appendDetails(details, batch, primaryKeyField);
                if (count == 0 || count % 1000 != 0) progress.accept(count);
                return null;
            });

            // 写入响应输出流
            workbook.write(output);
            output.flush();
        } finally {
            try (workbook) {
                if (!workbook.dispose()) {
                    log.warn("导出临时文件未完全清理: menuId={}", menu.getId());
                }
            }
        }
    }

    private void appendDetails(List<DetailSheet> details, List<Map<String, Object>> batch, String primaryKey) {
        for (var detail : details) {
            detail.query().forEachRow(batch, primaryKey, (key, row) -> detail.target().append(row));
        }
        batch.clear();
    }

    /** 导出主表数据 */
    private ExportSheet createMasterSheet(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook, SysMenu menu,
                                          MenuConfigDO config, com.fasterxml.jackson.databind.JsonNode i18nRoot) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet(menu.getPageName());

        // 创建表头样式
        org.apache.poi.ss.usermodel.CellStyle headerStyle = createHeaderStyle(workbook);

        // 创建列配置
        List<ColumnConfigDO> columns = config != null && config.getColumnList() != null ? config.getColumnList() : new java.util.ArrayList<>();

        // 写入表头（使用本地化列名）
        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
        for (int i = 0; i < columns.size(); i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            ColumnConfigDO column = columns.get(i);

            cell.setCellValue(MenuExportPlanner.columnLabel(column, i18nRoot, null));
            cell.setCellStyle(headerStyle);
        }

        return new ExportSheet(sheet, columns);
    }

    private final class ExportSheet {
        private final org.apache.poi.ss.usermodel.Sheet sheet;
        private final List<ColumnConfigDO> columns;
        private int nextRow = 1;
        private org.apache.poi.ss.usermodel.Sheet overflow;
        private int nextPart = 1;

        ExportSheet(org.apache.poi.ss.usermodel.Sheet sheet, List<ColumnConfigDO> columns) {
            this.sheet = sheet;
            this.columns = columns;
            for (int i = 0; i < columns.size(); i++) {
                String field = columns.get(i).getField();
                int length = field == null ? 10 : field.length();
                sheet.setColumnWidth(i, Math.max(15, Math.min(50, length * 2)) * 256);
            }
        }

        void append(Map<String, Object> row) {
            if (nextRow >= 1_048_576) throw new com.example.wms.exception.BusinessException("超过 Excel 工作表行数限制");
            var dataRow = sheet.createRow(nextRow++);
            for (int i = 0; i < columns.size(); i++) {
                var cell = dataRow.createCell(i);
                Object value = row.get(columns.get(i).getField());
                if (value instanceof String text && text.length() > 32767) {
                    cell.setCellValue(saveLongText(cell.getAddress().formatAsString(), text));
                } else {
                    setCellValue(cell, value);
                }
            }
        }

        // Excel 单元格最多容纳 32767 个 UTF-16 单元。保留全文，避免截断操作日志。
        private String saveLongText(String address, String text) {
            if (overflow == null) {
                var book = sheet.getWorkbook();
                String name = "长文本";
                for (int i = 2; book.getSheet(name) != null; i++) name = "长文本" + i;
                overflow = book.createSheet(name);
                overflow.setColumnWidth(3, 100 * 256);
                var header = overflow.createRow(0);
                var labels = List.of("工作表", "单元格", "分段序号", "内容");
                for (int i = 0; i < labels.size(); i++) header.createCell(i).setCellValue(labels.get(i));
            }
            int first = nextPart;
            for (int start = 0; start < text.length(); ) {
                if (nextPart >= 1_048_576) throw new com.example.wms.exception.BusinessException("长文本超过工作表行数限制");
                int end = Math.min(start + 32767, text.length());
                if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
                var part = overflow.createRow(nextPart++);
                part.createCell(0).setCellValue(sheet.getSheetName());
                part.createCell(1).setCellValue(address);
                part.createCell(2).setCellValue(nextPart - first);
                part.createCell(3).setCellValue(text.substring(start, end));
                start = end;
            }
            return "全文见「" + overflow.getSheetName() + "」第 " + (first + 1) + " 至 " + nextPart + " 行";
        }
    }

    private record DetailSheet(ExportSheet target, ExportDetailQuery query) {}

    private List<DetailSheet> createDetailSheets(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook,
                                                 List<DetailTableConfigDO> detailTables,
                                                 com.fasterxml.jackson.databind.JsonNode i18nRoot) {
        List<DetailSheet> sheets = new ArrayList<>();
        for (int detailTableIndex = 0; detailTableIndex < detailTables.size(); detailTableIndex++) {
            DetailTableConfigDO detailTable = detailTables.get(detailTableIndex);
            if (detailTable == null) {
                continue;
            }
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet(
                detailTable.getTableLabel() != null ? detailTable.getTableLabel() : detailTable.getTableName());

            List<ColumnConfigDO> columns = detailTable.getColumnList() != null ? detailTable.getColumnList() : new java.util.ArrayList<>();

            // 写入表头
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            org.apache.poi.ss.usermodel.CellStyle headerStyle = createHeaderStyle(workbook);
            for (int i = 0; i < columns.size(); i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                ColumnConfigDO column = columns.get(i);

                cell.setCellValue(MenuExportPlanner.columnLabel(column, i18nRoot, detailTableIndex));
                cell.setCellStyle(headerStyle);
            }

            sheets.add(new DetailSheet(new ExportSheet(sheet, columns), ExportDetailQuery.prepare(jdbc, detailTable)));
        }
        return sheets;
    }

    /**
     * 创建表头样式
     */
    private org.apache.poi.ss.usermodel.CellStyle createHeaderStyle(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook) {
        org.apache.poi.ss.usermodel.CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
        return style;
    }

    /**
     * 设置单元格值
     */
    private void setCellValue(org.apache.poi.ss.usermodel.Cell cell, Object value) {
        if (value == null) {
            cell.setCellValue("");
        } else if ((value instanceof Long || value instanceof java.math.BigInteger)
                && value.toString().replace("-", "").length() > 15) {
            cell.setCellValue(value.toString());
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellValue(String.valueOf(value));
        }
    }
}
