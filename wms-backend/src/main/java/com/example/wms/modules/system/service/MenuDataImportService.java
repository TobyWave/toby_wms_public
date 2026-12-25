package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DataImportResponse;
import com.example.wms.modules.system.dto.DictItemResponse;
import com.example.wms.modules.system.dto.DynamicDmlCommand;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.utils.SqlSafetyValidator;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.update.Update;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 低代码业务表通用 Excel 批量导入服务：
 * - 模板生成（含填写说明页与字典可选值）
 * - 服务端逐行预校验（全表收集错误行，不遇首错中断）
 * - 单事务参数化批量落库（严格复用权限、列校验与 SQL AST 白名单）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MenuDataImportService {

    public static final String IMPORT_BUTTON_TYPE = "ButtonType_ImportButton";
    public static final int MAX_IMPORT_ROWS = 2000;
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final int MAX_PREVIEW_VALID_ROWS = 200;

    private static final Set<String> EXCLUDED_CONTROLS = Set.of(
            "ControlType_Password",
            "ControlType_FileUpload",
            "ControlType_ImageUpload"
    );

    private final LowCodeAccessService lowCodeAccessService;
    private final DynamicDmlExecutor dynamicDmlExecutor;
    private final DictService dictService;
    private final MenuService menuService;
    private final ObjectMapper objectMapper;

    public record TemplateDownload(String fileName, byte[] content) {}

    public TemplateDownload buildTemplate(Long menuId, String buttonCode, String parentButtonCode,
                                          Integer detailTableIndex, Map<String, Object> parentData) {
        AuthorizedImport ctx = authorize(menuId, buttonCode, parentButtonCode, detailTableIndex);
        Map<String, OptionCatalog> catalogs = loadOptionCatalogs(menuId, buttonCode, parentButtonCode,
                detailTableIndex, ctx.columns(), parentData);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle requiredHeaderStyle = createRequiredHeaderStyle(workbook);

            Sheet dataSheet = workbook.createSheet("导入数据");
            Row headerRow = dataSheet.createRow(0);
            for (int i = 0; i < ctx.columns().size(); i++) {
                ColumnConfigDO col = ctx.columns().get(i);
                boolean required = isRequired(col);
                String label = columnDisplayName(col);
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(required ? "* " + label : label);
                cell.setCellStyle(required ? requiredHeaderStyle : headerStyle);
                dataSheet.setColumnWidth(i, Math.max(16, Math.min(36, label.length() * 2 + 6)) * 256);
            }
            dataSheet.createFreezePane(0, 1);

            Sheet guideSheet = workbook.createSheet("填写说明");
            Row guideHeader = guideSheet.createRow(0);
            String[] titles = {"列名", "字段名", "是否必填", "数据类型", "可选值 / 说明"};
            for (int i = 0; i < titles.length; i++) {
                Cell cell = guideHeader.createCell(i);
                cell.setCellValue(titles[i]);
                cell.setCellStyle(headerStyle);
            }
            int rowIdx = 1;
            for (ColumnConfigDO col : ctx.columns()) {
                Row row = guideSheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(columnDisplayName(col));
                row.createCell(1).setCellValue(col.getField());
                row.createCell(2).setCellValue(isRequired(col) ? "是" : "否");
                row.createCell(3).setCellValue(controlTypeLabel(col.getControlTypeCode()));
                row.createCell(4).setCellValue(describeColumnGuide(col, catalogs.get(col.getField())));
            }
            guideSheet.setColumnWidth(0, 20 * 256);
            guideSheet.setColumnWidth(1, 20 * 256);
            guideSheet.setColumnWidth(2, 10 * 256);
            guideSheet.setColumnWidth(3, 14 * 256);
            guideSheet.setColumnWidth(4, 48 * 256);

            workbook.write(out);
            String baseName = StringUtils.hasText(ctx.menu().getPageName()) ? ctx.menu().getPageName() : "数据导入";
            return new TemplateDownload(baseName + "_导入模板.xlsx", out.toByteArray());
        } catch (IOException ex) {
            throw new BusinessException("生成导入模板失败: " + ex.getMessage());
        }
    }

    public DataImportResponse preview(Long menuId, String buttonCode, String parentButtonCode,
                                      Integer detailTableIndex, Map<String, Object> parentData,
                                      MultipartFile file) {
        AuthorizedImport ctx = authorize(menuId, buttonCode, parentButtonCode, detailTableIndex);
        byte[] bytes = readAndCheckExcel(file);
        Map<String, OptionCatalog> catalogs = loadOptionCatalogs(menuId, buttonCode, parentButtonCode,
                detailTableIndex, ctx.columns(), parentData);
        ParsedSheet parsed = parseAndValidate(bytes, ctx.columns(), catalogs);
        return toResponse(ctx.columns(), parsed, 0, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public DataImportResponse execute(Long menuId, String buttonCode, String parentButtonCode,
                                      Integer detailTableIndex, Map<String, Object> parentData,
                                      boolean skipInvalid, MultipartFile file, String username, String remoteIp) {
        AuthorizedImport ctx = authorize(menuId, buttonCode, parentButtonCode, detailTableIndex);
        List<String> statements = resolveAndValidateImportSql(ctx.button());
        byte[] bytes = readAndCheckExcel(file);
        Map<String, OptionCatalog> catalogs = loadOptionCatalogs(menuId, buttonCode, parentButtonCode,
                detailTableIndex, ctx.columns(), parentData);
        ParsedSheet parsed = parseAndValidate(bytes, ctx.columns(), catalogs);

        if (parsed.rows().isEmpty()) {
            throw new BusinessException("Excel 中没有可导入的数据行");
        }
        if (!skipInvalid && parsed.errorRows() > 0) {
            return toResponse(ctx.columns(), parsed, 0, false);
        }

        List<DetailTableConfigDO.DataMappingDO> mappings = null;
        if (detailTableIndex != null) {
            DetailTableConfigDO detail = lowCodeAccessService.detailTableForScope(
                    ctx.config(), parentButtonCode, detailTableIndex);
            mappings = detail.getDataMapping();
        }

        int imported = 0;
        for (ParsedRow row : parsed.rows()) {
            if (!row.valid()) continue;
            DynamicDmlCommand command = new DynamicDmlCommand();
            command.setMenuId(ctx.menu().getId());
            command.setStatements(statements);
            command.setAction("add");
            command.setColumns(ctx.columns());
            command.setCurrentUser(username);
            command.setDataMappings(mappings);
            command.setParentData(parentData);

            Map<String, Object> params = new LinkedHashMap<>(row.mappedValues());
            params.put("_currentUsername", username);
            if (StringUtils.hasText(remoteIp)) {
                params.put("_currentIp", remoteIp);
            }
            command.setParams(params);
            try {
                dynamicDmlExecutor.execute(command);
                imported++;
            } catch (RuntimeException ex) {
                String reason = rootCauseMessage(ex);
                throw new BusinessException("第 " + row.rowNumber() + " 行写入失败：" + reason);
            }
        }
        return toResponse(ctx.columns(), parsed, imported, false);
    }

    private AuthorizedImport authorize(Long menuId, String buttonCode, String parentButtonCode, Integer detailTableIndex) {
        SysMenu menu = lowCodeAccessService.requireMenu(menuId);
        MenuConfigDO config = lowCodeAccessService.readConfig(menu);
        ButtonConfigDO button = lowCodeAccessService.requireButton(menu, buttonCode, parentButtonCode, detailTableIndex);
        if (!IMPORT_BUTTON_TYPE.equals(button.getTypeCode())) {
            throw new BusinessException("当前按钮不是通用导入按钮");
        }
        List<ColumnConfigDO> columns = resolveImportColumns(config, button, parentButtonCode, detailTableIndex);
        if (columns.isEmpty()) {
            throw new BusinessException("未找到可导入的字段配置");
        }
        return new AuthorizedImport(menu, config, button, columns);
    }

    List<ColumnConfigDO> resolveImportColumns(MenuConfigDO config, ButtonConfigDO button,
                                              String parentButtonCode, Integer detailTableIndex) {
        List<ColumnConfigDO> source = null;
        if (StringUtils.hasText(button.getFormFields())) {
            try {
                List<ColumnConfigDO> formCols = objectMapper.readValue(
                        button.getFormFields(), new TypeReference<List<ColumnConfigDO>>() {});
                if (formCols != null && !formCols.isEmpty()) {
                    source = formCols;
                }
            } catch (Exception ex) {
                log.warn("解析导入按钮 formFields 失败，回退至表列配置", ex);
            }
        }
        if (source == null) {
            source = lowCodeAccessService.columnsForScope(config, parentButtonCode, detailTableIndex);
        }
        if (source == null) return List.of();
        List<ColumnConfigDO> result = new ArrayList<>();
        for (ColumnConfigDO col : source) {
            if (col == null || !StringUtils.hasText(col.getField())) continue;
            if (Boolean.TRUE.equals(col.getIsHidden())
                    || Boolean.TRUE.equals(col.getIsReadonly())
                    || Boolean.TRUE.equals(col.getIsPrimaryKey())
                    || EXCLUDED_CONTROLS.contains(col.getControlTypeCode())) {
                continue;
            }
            result.add(col);
        }
        return result;
    }

    List<String> resolveAndValidateImportSql(ButtonConfigDO button) {
        String sql = lowCodeAccessService.resolveSql(button);
        List<String> statements = SqlSafetyValidator.splitStatements(sql);
        SqlSafetyValidator.assertButtonScript(statements);
        for (String statement : statements) {
            try {
                String normalized = statement.replaceAll("#\\{([A-Za-z_][A-Za-z0-9_]*)}", ":$1");
                Statement parsed = CCJSqlParserUtil.parse(normalized);
                if (!(parsed instanceof Insert) && !(parsed instanceof Update)) {
                    throw new BusinessException("导入按钮仅允许配置 INSERT 或 UPDATE 语句");
                }
            } catch (BusinessException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new BusinessException("导入按钮 SQL 语法校验失败");
            }
        }
        return statements;
    }

    private byte[] readAndCheckExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传 Excel 文件");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BusinessException("导入文件不能超过 5MB");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BusinessException("仅支持 .xlsx 格式的 Excel 文件");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 4 || bytes[0] != 0x50 || bytes[1] != 0x4B) {
                throw new BusinessException("文件内容不是有效的 .xlsx 工作簿");
            }
            return bytes;
        } catch (IOException ex) {
            throw new BusinessException("读取上传文件失败");
        }
    }

    ParsedSheet parseAndValidate(byte[] bytes, List<ColumnConfigDO> columns, Map<String, OptionCatalog> catalogs) {
        DataFormatter formatter = new DataFormatter(Locale.CHINA);
        try (InputStream in = new ByteArrayInputStream(bytes);
             Workbook workbook = WorkbookFactory.create(in)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException("Excel 中缺少工作表");
            }
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new BusinessException("Excel 缺少表头行（第 1 行）");
            }

            Map<Integer, ColumnConfigDO> colIndexMap = matchHeaders(headerRow, columns, formatter);
            if (colIndexMap.isEmpty()) {
                throw new BusinessException("未匹配到任何可导入列，请先下载最新模板");
            }
            List<String> missingRequired = new ArrayList<>();
            for (ColumnConfigDO col : columns) {
                if (isRequired(col) && colIndexMap.values().stream().noneMatch(c -> c.getField().equals(col.getField()))) {
                    missingRequired.add(columnDisplayName(col));
                }
            }
            if (!missingRequired.isEmpty()) {
                throw new BusinessException("Excel 缺少必填列：" + String.join("、", missingRequired));
            }

            List<ParsedRow> parsedRows = new ArrayList<>();
            int validRows = 0;
            int errorRows = 0;
            boolean truncated = false;
            int lastRow = sheet.getLastRowNum();

            for (int r = 1; r <= lastRow; r++) {
                Row excelRow = sheet.getRow(r);
                if (excelRow == null) continue;

                Map<String, String> rawValues = new LinkedHashMap<>();
                boolean hasAnyCell = false;
                for (ColumnConfigDO col : columns) {
                    rawValues.put(col.getField(), "");
                }
                for (Map.Entry<Integer, ColumnConfigDO> entry : colIndexMap.entrySet()) {
                    Cell cell = excelRow.getCell(entry.getKey());
                    String text = readCellText(cell, formatter);
                    if (!text.isEmpty()) hasAnyCell = true;
                    rawValues.put(entry.getValue().getField(), text);
                }
                if (!hasAnyCell) continue;

                if (parsedRows.size() >= MAX_IMPORT_ROWS) {
                    truncated = true;
                    break;
                }

                Map<String, Object> mapped = new LinkedHashMap<>();
                List<String> errors = new ArrayList<>();
                for (ColumnConfigDO col : columns) {
                    String raw = rawValues.getOrDefault(col.getField(), "");
                    ConvertResult converted = convertValue(col, raw, catalogs.get(col.getField()));
                    if (converted.error() != null) {
                        errors.add(converted.error());
                        mapped.put(col.getField(), raw);
                    } else {
                        mapped.put(col.getField(), converted.value());
                    }
                    try {
                        ColumnValidation.check(List.of(col), mapped);
                    } catch (BusinessException ex) {
                        if (!errors.contains(ex.getMessage())) {
                            errors.add(ex.getMessage());
                        }
                    }
                }
                boolean valid = errors.isEmpty();
                if (valid) validRows++;
                else errorRows++;
                parsedRows.add(new ParsedRow(r + 1, valid, errors, rawValues, mapped));
            }
            return new ParsedSheet(parsedRows, validRows, errorRows, truncated);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("解析 Excel 失败，请确认文件格式正确");
        }
    }

    private Map<Integer, ColumnConfigDO> matchHeaders(Row headerRow, List<ColumnConfigDO> columns, DataFormatter formatter) {
        Map<String, ColumnConfigDO> byLabel = new HashMap<>();
        Map<String, ColumnConfigDO> byField = new HashMap<>();
        for (ColumnConfigDO col : columns) {
            byLabel.put(normalizeHeader(columnDisplayName(col)), col);
            byField.put(normalizeHeader(col.getField()), col);
        }
        Map<Integer, ColumnConfigDO> matched = new LinkedHashMap<>();
        Set<String> seenFields = new HashSet<>();
        short lastCell = headerRow.getLastCellNum();
        for (int i = 0; i < lastCell; i++) {
            String header = normalizeHeader(readCellText(headerRow.getCell(i), formatter));
            if (header.isEmpty()) continue;
            ColumnConfigDO col = byLabel.get(header);
            if (col == null) col = byField.get(header);
            if (col != null && seenFields.add(col.getField())) {
                matched.put(i, col);
            }
        }
        return matched;
    }

    private ConvertResult convertValue(ColumnConfigDO col, String raw, OptionCatalog catalog) {
        String name = columnDisplayName(col);
        if (!StringUtils.hasText(raw)) {
            return new ConvertResult("", null);
        }
        String type = col.getControlTypeCode();
        if ("ControlType_Number".equals(type)) {
            try {
                new java.math.BigDecimal(raw);
                return new ConvertResult(raw, null);
            } catch (NumberFormatException ex) {
                return new ConvertResult(null, name + "必须是有效数字");
            }
        }
        if ("ControlType_Boolean".equals(type)) {
            String lower = raw.toLowerCase(Locale.ROOT);
            if (Set.of("1", "true", "是", "启用", "y", "yes").contains(lower)) {
                return new ConvertResult(1, null);
            }
            if (Set.of("0", "false", "否", "禁用", "n", "no").contains(lower)) {
                return new ConvertResult(0, null);
            }
            return new ConvertResult(null, name + "请填写 是/否 或 启用/禁用");
        }
        if ("ControlType_Date".equals(type)) {
            String normalized = normalizeDate(raw, false);
            if (normalized == null) return new ConvertResult(null, name + "日期格式应为 YYYY-MM-DD");
            return new ConvertResult(normalized, null);
        }
        if ("ControlType_DateTime".equals(type)) {
            String normalized = normalizeDate(raw, true);
            if (normalized == null) return new ConvertResult(null, name + "日期时间格式应为 YYYY-MM-DD HH:mm:ss");
            return new ConvertResult(normalized, null);
        }
        if (catalog != null && !catalog.isEmpty()) {
            if ("ControlType_MultiSelect".equals(type) || "ControlType_MultiTreeSelect".equals(type)) {
                String[] parts = raw.split("[,，、;；]+");
                List<String> resolved = new ArrayList<>();
                for (String part : parts) {
                    String token = part.trim();
                    if (token.isEmpty()) continue;
                    String mapped = catalog.resolve(token);
                    if (mapped == null) {
                        return new ConvertResult(null, name + "包含无效选项：" + token);
                    }
                    resolved.add(mapped);
                }
                return new ConvertResult(String.join(",", resolved), null);
            }
            if ("ControlType_Select".equals(type) || "ControlType_TreeSelect".equals(type)) {
                String mapped = catalog.resolve(raw);
                if (mapped == null) {
                    return new ConvertResult(null, name + "不在可选值范围内：" + raw);
                }
                return new ConvertResult(mapped, null);
            }
        }
        return new ConvertResult(raw, null);
    }

    private String normalizeDate(String raw, boolean withTime) {
        String text = raw.trim().replace('/', '-');
        try {
            if (withTime) {
                if (text.length() == 10) {
                    LocalDate date = LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
                    return date.atStartOfDay().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                }
                if (text.length() == 16) text = text + ":00";
                LocalDateTime dt = LocalDateTime.parse(text.replace('T', ' '), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            if (text.length() >= 10) {
                LocalDate date = LocalDate.parse(text.substring(0, 10), DateTimeFormatter.ISO_LOCAL_DATE);
                return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private Map<String, OptionCatalog> loadOptionCatalogs(Long menuId, String buttonCode, String parentButtonCode,
                                                          Integer detailTableIndex, List<ColumnConfigDO> columns,
                                                          Map<String, Object> parentData) {
        Map<String, OptionCatalog> result = new HashMap<>();
        for (ColumnConfigDO col : columns) {
            if (!StringUtils.hasText(col.getDataSource())) continue;
            String ds = col.getDataSource().trim();
            OptionCatalog catalog = new OptionCatalog();
            if (ds.regionMatches(true, 0, "DIC:", 0, 4)) {
                String code = ds.substring(4).trim();
                try {
                    List<DictItemResponse> items = dictService.getDictItemsByTypeCode(code);
                    if (items != null) {
                        for (DictItemResponse item : items) {
                            if (item == null || (item.getStatus() != null && item.getStatus() == 0)) continue;
                            catalog.add(item.getItemValue(), item.getItemName());
                        }
                    }
                } catch (Exception ex) {
                    log.debug("读取导入字典失败: code={}", code, ex);
                }
            } else if (LowCodeAccessService.extractSqlDataSource(ds) != null) {
                try {
                    Map<String, Object> body = new HashMap<>();
                    body.put("menuId", menuId);
                    body.put("columnField", col.getField());
                    body.put("buttonCode", buttonCode);
                    if (parentButtonCode != null) body.put("parentButtonCode", parentButtonCode);
                    if (detailTableIndex != null) body.put("detailTableIndex", detailTableIndex);
                    if (parentData != null) body.put("parentData", parentData);
                    List<Map<String, Object>> rows = menuService.queryDataSource(body);
                    if (rows != null) {
                        for (Map<String, Object> item : rows) {
                            if (item == null) continue;
                            Object val = item.getOrDefault("id", item.get("value"));
                            Object lbl = item.getOrDefault("text", item.getOrDefault("label", val));
                            if (val != null) {
                                catalog.add(String.valueOf(val), lbl == null ? String.valueOf(val) : String.valueOf(lbl));
                            }
                        }
                    }
                } catch (Exception ex) {
                    log.debug("读取导入SQL数据源失败: field={}", col.getField(), ex);
                }
            }
            if (!catalog.isEmpty()) {
                result.put(col.getField(), catalog);
            }
        }
        return result;
    }

    private DataImportResponse toResponse(List<ColumnConfigDO> columns, ParsedSheet parsed, int importedCount, boolean previewMode) {
        DataImportResponse response = new DataImportResponse();
        response.setTotalRows(parsed.rows().size());
        response.setValidRows(parsed.validRows());
        response.setErrorRows(parsed.errorRows());
        response.setImportedCount(importedCount);
        response.setTruncated(parsed.truncated());

        for (ColumnConfigDO col : columns) {
            DataImportResponse.ImportColumnMeta meta = new DataImportResponse.ImportColumnMeta();
            meta.setField(col.getField());
            meta.setLabel(columnDisplayName(col));
            meta.setRequired(isRequired(col));
            meta.setControlTypeCode(col.getControlTypeCode());
            response.getColumns().add(meta);
        }

        int validAdded = 0;
        for (ParsedRow row : parsed.rows()) {
            if (previewMode) {
                if (row.valid() && validAdded >= MAX_PREVIEW_VALID_ROWS) continue;
                if (row.valid()) validAdded++;
            } else if (row.valid()) {
                continue;
            }
            DataImportResponse.ImportRowResult item = new DataImportResponse.ImportRowResult();
            item.setRowNumber(row.rowNumber());
            item.setValid(row.valid());
            item.setErrors(row.errors());
            item.setValues(row.rawValues());
            response.getRows().add(item);
        }
        return response;
    }

    private String readCellText(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            LocalDateTime dt = cell.getLocalDateTimeCellValue();
            if (dt.getHour() == 0 && dt.getMinute() == 0 && dt.getSecond() == 0) {
                return dt.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            }
            return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return formatter.formatCellValue(cell).trim();
    }

    private static String normalizeHeader(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim();
        while (cleaned.startsWith("*") || cleaned.startsWith("＊")) {
            cleaned = cleaned.substring(1).trim();
        }
        return cleaned.toLowerCase(Locale.ROOT);
    }

    private static String columnDisplayName(ColumnConfigDO col) {
        return StringUtils.hasText(col.getColumnName()) ? col.getColumnName().trim() : col.getField();
    }

    private static boolean isRequired(ColumnConfigDO col) {
        if (col.getRules() != null) {
            for (var rule : col.getRules()) {
                if (rule != null && "required".equalsIgnoreCase(rule.getType())) return true;
            }
        }
        if (col.getValidationRules() instanceof Map<?, ?> map) {
            Object req = map.get("required");
            if (Boolean.TRUE.equals(req) || "true".equalsIgnoreCase(String.valueOf(req))) return true;
        } else if (col.getValidationRules() instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> r && "required".equalsIgnoreCase(String.valueOf(r.get("type")))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String controlTypeLabel(String type) {
        if (type == null) return "文本";
        return switch (type) {
            case "ControlType_Number" -> "数字";
            case "ControlType_Boolean" -> "布尔(是/否)";
            case "ControlType_Date" -> "日期";
            case "ControlType_DateTime" -> "日期时间";
            case "ControlType_Select", "ControlType_TreeSelect" -> "单选";
            case "ControlType_MultiSelect", "ControlType_MultiTreeSelect" -> "多选";
            default -> "文本";
        };
    }

    private static String describeColumnGuide(ColumnConfigDO col, OptionCatalog catalog) {
        if ("ControlType_Boolean".equals(col.getControlTypeCode())) {
            return Boolean.TRUE.equals(col.getUseEnabledLabels()) ? "填写 启用 / 禁用（或 1 / 0）" : "填写 是 / 否（或 1 / 0）";
        }
        if ("ControlType_Date".equals(col.getControlTypeCode())) return "格式：YYYY-MM-DD";
        if ("ControlType_DateTime".equals(col.getControlTypeCode())) return "格式：YYYY-MM-DD HH:mm:ss";
        if (catalog != null && !catalog.isEmpty()) {
            String prefix = ("ControlType_MultiSelect".equals(col.getControlTypeCode())
                    || "ControlType_MultiTreeSelect".equals(col.getControlTypeCode()))
                    ? "多选用逗号分隔，可选值：" : "可选值：";
            return prefix + catalog.previewOptions(12);
        }
        return "";
    }

    private static CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static CellStyle createRequiredHeaderStyle(Workbook workbook) {
        CellStyle style = createHeaderStyle(workbook);
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.DARK_RED.getIndex());
        style.setFont(font);
        return style;
    }

    private static String rootCauseMessage(Throwable ex) {
        Throwable cursor = ex;
        while (cursor.getCause() != null && cursor.getCause() != cursor) {
            cursor = cursor.getCause();
        }
        String msg = cursor.getMessage();
        return StringUtils.hasText(msg) ? msg : "数据格式或数据库约束不满足";
    }

    private record AuthorizedImport(SysMenu menu, MenuConfigDO config, ButtonConfigDO button, List<ColumnConfigDO> columns) {}
    private record ConvertResult(Object value, String error) {}
    private record ParsedRow(int rowNumber, boolean valid, List<String> errors, Map<String, String> rawValues, Map<String, Object> mappedValues) {}
    private record ParsedSheet(List<ParsedRow> rows, int validRows, int errorRows, boolean truncated) {}

    static final class OptionCatalog {
        private final Map<String, String> lookup = new LinkedHashMap<>();
        private final List<String> labels = new ArrayList<>();

        void add(String value, String label) {
            if (!StringUtils.hasText(value)) return;
            String v = value.trim();
            String l = StringUtils.hasText(label) ? label.trim() : v;
            lookup.putIfAbsent(v.toLowerCase(Locale.ROOT), v);
            lookup.putIfAbsent(l.toLowerCase(Locale.ROOT), v);
            labels.add(l.equals(v) ? v : l + "(" + v + ")");
        }

        boolean isEmpty() {
            return lookup.isEmpty();
        }

        String resolve(String input) {
            if (!StringUtils.hasText(input)) return null;
            return lookup.get(input.trim().toLowerCase(Locale.ROOT));
        }

        String previewOptions(int limit) {
            if (labels.size() <= limit) return String.join("、", labels);
            return String.join("、", labels.subList(0, limit)) + " 等共 " + labels.size() + " 项";
        }
    }
}
