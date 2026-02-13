package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.config.ExportConfig;
import com.example.wms.entity.SysExportTask;
import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.ExportTaskMapper;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 异步导出服务
 */
@Slf4j
@Service
public class AsyncExportService {

    @Autowired
    private ExportTaskMapper exportTaskMapper;

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ExportConfig exportConfig;

    @Autowired
    private WebSocketService webSocketService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /**
     * 创建导出任务
     */
    @Transactional
    public Long createExportTask(CreateExportTaskRequest request, String username) {
        SysExportTask task = new SysExportTask();
        task.setTaskName(request.getTaskName());
        task.setMenuId(request.getMenuId());
        task.setExportMode(request.getExportMode());
        task.setIncludeDetail(request.getIncludeDetailTables() != null && request.getIncludeDetailTables() ? 1 : 0);
        task.setStatus("pending");
        task.setTotalCount(0);
        task.setExportedCount(0);
        task.setCreatedBy(username);
        task.setCreatedTime(LocalDateTime.now());

        exportTaskMapper.insert(task);

        // 获取当前用户ID，传递给异步方法
        Long userId = getCurrentUserId();
        log.info("Export task created: taskId={}, username={}, userId={}", task.getId(), username, userId);

        // 异步执行导出
        executeExportAsync(task.getId(), request, username, userId);

        return task.getId();
    }

    /**
     * 异步执行导出
     */
    @Async("exportExecutor")
    public void executeExportAsync(Long taskId, CreateExportTaskRequest request, String username, Long userId) {
        log.info("开始异步导出任务: taskId={}, taskName={}, userId={}", taskId, request.getTaskName(), userId);

        SysExportTask task = exportTaskMapper.selectById(taskId);
        if (task == null) {
            log.error("导出任务不存在: taskId={}", taskId);
            return;
        }

        try {
            // 更新任务状态为处理中
            task.setStatus("processing");
            task.setStartTime(LocalDateTime.now());
            exportTaskMapper.updateById(task);

            // 执行导出
            String filePath = executeExport(task, request);

            // 更新任务状态为完成
            task.setStatus("completed");
            task.setFilePath(filePath);
            task.setEndTime(LocalDateTime.now());
            exportTaskMapper.updateById(task);

            // 推送任务完成通知
            try {
                if (userId != null) {
                    log.info("Preparing to send export completion notification: userId={}, taskId={}", userId, task.getId());
                    log.info("webSocketService is null: {}", webSocketService == null);
                    ExportTaskResponse taskResponse = convertToResponse(task);
                    int pendingCount = getPendingCount(username);

                    // 推送任务完成消息（包含待下载数量）
                    ExportTaskWebSocketMessage wsMessage = new ExportTaskWebSocketMessage(
                            "task_completed",
                            taskResponse,
                            pendingCount,
                            "导出任务已完成"
                    );
                    log.info("About to call sendExportTaskToUser");
                    webSocketService.sendExportTaskToUser(userId, wsMessage);
                    log.info("Called sendExportTaskToUser, about to call sendExportPendingCountToUser");

                    // 单独推送待下载数量更新（通过专门通道）
                    webSocketService.sendExportPendingCountToUser(userId, pendingCount);
                    log.info("Called sendExportPendingCountToUser");

                    log.info("Export task completed notification sent: userId={}, taskId={}, pendingCount={}",
                        userId, task.getId(), pendingCount);
                } else {
                    log.warn("Cannot send export completion notification: userId is null");
                }
            } catch (Exception e) {
                log.error("Failed to send WebSocket notification for task completion", e);
            }

            log.info("异步导出任务完成: taskId={}, filePath={}", taskId, filePath);

        } catch (Exception e) {
            log.error("异步导出任务失败: taskId={}, error={}", taskId, e.getMessage(), e);
            task.setStatus("failed");
            task.setErrorMessage(e.getMessage());
            task.setEndTime(LocalDateTime.now());
            exportTaskMapper.updateById(task);

            // 推送任务失败通知
            try {
                if (userId != null) {
                    ExportTaskResponse taskResponse = convertToResponse(task);
                    ExportTaskWebSocketMessage wsMessage = new ExportTaskWebSocketMessage(
                            "task_failed",
                            taskResponse,
                            null,
                            "导出任务失败: " + e.getMessage()
                    );
                    webSocketService.sendExportTaskToUser(userId, wsMessage);
                }
            } catch (Exception ex) {
                log.error("Failed to send WebSocket notification for task failure", ex);
            }
        }
    }

    /**
     * 执行导出（使用流式写入）
     */
    private String executeExport(SysExportTask task, CreateExportTaskRequest request) throws Exception {
        // 获取菜单配置
        SysMenu menu = menuMapper.selectById(request.getMenuId());
        if (menu == null) {
            throw new RuntimeException("菜单不存在");
        }

        MenuConfigDO config = null;
        if (menu.getConfigJson() != null) {
            config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
        }

        // 解析 i18nJson 用于获取本地化列名
        com.fasterxml.jackson.databind.JsonNode i18nRoot = null;
        if (menu.getI18nJson() != null && !menu.getI18nJson().isEmpty()) {
            try {
                i18nRoot = objectMapper.readTree(menu.getI18nJson());
            } catch (Exception e) {
                log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
            }
        }

        // 获取主键字段名
        String primaryKeyField = "id";
        if (config != null && config.getColumnList() != null) {
            for (ColumnConfigDO column : config.getColumnList()) {
                if (column.getIsPrimaryKey() != null && column.getIsPrimaryKey()) {
                    primaryKeyField = column.getField();
                    break;
                }
            }
        }

        // 构建查询SQL
        String masterSql = request.getExportSql();
        if (masterSql == null || masterSql.isEmpty()) {
            masterSql = menu.getSqlText();
        }

        // 根据导出模式处理SQL
        String finalMasterSql = masterSql;
        if ("selected".equals(request.getExportMode()) && request.getSelectedIds() != null && !request.getSelectedIds().isEmpty()) {
            String idsStr = String.join(",", request.getSelectedIds().stream().map(String::valueOf).toList());
            String upperSql = masterSql.toUpperCase();
            String whereClause = upperSql.contains(" WHERE ")
                ? " AND " + primaryKeyField + " IN (" + idsStr + ")"
                : " WHERE " + primaryKeyField + " IN (" + idsStr + ")";
            finalMasterSql = masterSql + whereClause;
        }

        // 处理动态参数
        if (request.getParams() != null && !request.getParams().isEmpty()) {
            finalMasterSql = buildDynamicSql(finalMasterSql, request.getParams());
        }

        // 添加排序
        if (request.getSortField() != null && !request.getSortField().isEmpty()) {
            boolean isValidSortField = false;
            if (config != null && config.getColumnList() != null) {
                for (ColumnConfigDO column : config.getColumnList()) {
                    if (request.getSortField().equals(column.getField())) {
                        isValidSortField = true;
                        break;
                    }
                }
            }
            if (isValidSortField) {
                String sortOrder = request.getSortOrder() != null ? request.getSortOrder() : "ASC";
                finalMasterSql += " ORDER BY " + request.getSortField() + " " + sortOrder;
            }
        } else {
            finalMasterSql += " ORDER BY " + primaryKeyField + " DESC";
        }

        // 创建导出文件目录
        Path exportDir = Paths.get(exportConfig.getFileDir());
        if (!Files.exists(exportDir)) {
            Files.createDirectories(exportDir);
        }

        // 生成文件名
        String timestamp = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        String fileName = menu.getPageName() + "_" + timestamp + ".xlsx";
        Path filePath = exportDir.resolve(fileName);

        // 使用 SXSSFWorkbook 进行流式写入
        try (SXSSFWorkbook workbook = new SXSSFWorkbook()) {
            // 导出主表数据
            int totalCount = exportMasterSheet(workbook, menu, config, finalMasterSql, task, i18nRoot);

            // 导出从表数据
            if (task.getIncludeDetail() == 1 && config != null && config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {
                exportDetailSheets(workbook, menu, config, primaryKeyField, task, i18nRoot);
            }

            // 写入文件
            try (FileOutputStream out = new FileOutputStream(filePath.toFile())) {
                workbook.write(out);
            }

            // 更新任务总数
            task.setTotalCount(totalCount);
            task.setExportedCount(totalCount);
            exportTaskMapper.updateById(task);
        }

        return filePath.toString();
    }

    /**
     * 导出主表数据
     */
    private int exportMasterSheet(SXSSFWorkbook workbook, SysMenu menu, MenuConfigDO config, String sql, SysExportTask task, com.fasterxml.jackson.databind.JsonNode i18nRoot) {
        Sheet sheet = workbook.createSheet(menu.getPageName());

        // 创建表头样式
        CellStyle headerStyle = createHeaderStyle(workbook);

        // 创建列配置
        List<ColumnConfigDO> columns = config != null && config.getColumnList() != null ? config.getColumnList() : new java.util.ArrayList<>();

        // 写入表头（使用本地化列名）
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < columns.size(); i++) {
            Cell cell = headerRow.createCell(i);
            ColumnConfigDO column = columns.get(i);

            // 尝试从i18n配置中获取列标签
            String columnLabel = column.getField(); // 默认使用字段名
            if (i18nRoot != null && i18nRoot.has("columns")) {
                com.fasterxml.jackson.databind.JsonNode columnsNode = i18nRoot.get("columns");
                if (columnsNode != null && columnsNode.has(column.getField())) {
                    com.fasterxml.jackson.databind.JsonNode columnNode = columnsNode.get(column.getField());
                    if (columnNode != null && columnNode.has("label")) {
                        com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                        // 优先使用中文标签，其次英文
                        if (labelNode.has("zh-CN")) {
                            columnLabel = labelNode.get("zh-CN").asText();
                        } else if (labelNode.has("en-US")) {
                            columnLabel = labelNode.get("en-US").asText();
                        }
                    }
                }
            }

            cell.setCellValue(columnLabel);
            cell.setCellStyle(headerStyle);
        }

        // 分批查询数据并写入
        int batchSize = exportConfig.getAsyncBatchSize();
        int offset = 0;
        int totalCount = 0;

        while (true) {
            String limitSql = sql + " LIMIT " + batchSize + " OFFSET " + offset;
            List<Map<String, Object>> batchData = jdbcTemplate.queryForList(limitSql);

            if (batchData.isEmpty()) {
                break;
            }

            // 写入数据行
            for (Map<String, Object> row : batchData) {
                Row dataRow = sheet.createRow(sheet.getLastRowNum() + 1);
                for (int i = 0; i < columns.size(); i++) {
                    Cell cell = dataRow.createCell(i);
                    Object value = row.get(columns.get(i).getField());
                    setCellValue(cell, value);
                }
            }

            totalCount += batchData.size();
            task.setExportedCount(totalCount);
            exportTaskMapper.updateById(task);

            offset += batchSize;

            if (batchData.size() < batchSize) {
                break;
            }
        }

        // 设置固定列宽（SXSSFWorkbook 不支持 autoSizeColumn）
        for (int i = 0; i < columns.size(); i++) {
            // 根据字段名长度估算列宽，最小15字符宽度，最大50字符宽度
            int fieldLength = columns.get(i).getField() != null ? columns.get(i).getField().length() : 10;
            int columnWidth = Math.max(15, Math.min(50, fieldLength * 2));
            sheet.setColumnWidth(i, columnWidth * 256); // Excel列宽单位是1/256字符宽度
        }

        return totalCount;
    }

    /**
     * 导出从表数据
     */
    private void exportDetailSheets(SXSSFWorkbook workbook, SysMenu menu, MenuConfigDO config, String primaryKeyField, SysExportTask task, com.fasterxml.jackson.databind.JsonNode i18nRoot) {
        if (config.getDetailTables() == null) {
            return;
        }

        for (int detailTableIndex = 0; detailTableIndex < config.getDetailTables().size(); detailTableIndex++) {
            DetailTableConfigDO detailTable = config.getDetailTables().get(detailTableIndex);
            Sheet sheet = workbook.createSheet(detailTable.getTableLabel() != null ? detailTable.getTableLabel() : detailTable.getTableName());

            // 获取从表列配置
            List<ColumnConfigDO> columns = detailTable.getColumnList() != null ? detailTable.getColumnList() : new java.util.ArrayList<>();

            // 写入表头（使用本地化列名）
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = createHeaderStyle(workbook);
            for (int i = 0; i < columns.size(); i++) {
                Cell cell = headerRow.createCell(i);
                ColumnConfigDO column = columns.get(i);

                // 尝试从i18n配置中获取列标签
                String columnLabel = column.getField(); // 默认使用字段名
                if (i18nRoot != null && i18nRoot.has("detailTables")) {
                    com.fasterxml.jackson.databind.JsonNode detailTablesNode = i18nRoot.get("detailTables");
                    if (detailTablesNode != null && detailTablesNode.has(String.valueOf(detailTableIndex))) {
                        com.fasterxml.jackson.databind.JsonNode detailTableI18n = detailTablesNode.get(String.valueOf(detailTableIndex));
                        if (detailTableI18n != null && detailTableI18n.has("columns")) {
                            com.fasterxml.jackson.databind.JsonNode detailColumnsNode = detailTableI18n.get("columns");
                            if (detailColumnsNode != null && detailColumnsNode.has(column.getField())) {
                                com.fasterxml.jackson.databind.JsonNode columnNode = detailColumnsNode.get(column.getField());
                                if (columnNode != null && columnNode.has("label")) {
                                    com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                                    // 优先使用中文标签，其次英文
                                    if (labelNode.has("zh-CN")) {
                                        columnLabel = labelNode.get("zh-CN").asText();
                                    } else if (labelNode.has("en-US")) {
                                        columnLabel = labelNode.get("en-US").asText();
                                    }
                                }
                            }
                        }
                    }
                }

                cell.setCellValue(columnLabel);
                cell.setCellStyle(headerStyle);
            }

            // 分批查询主表数据
            int batchSize = exportConfig.getAsyncBatchSize();
            int offset = 0;

            while (true) {
                // 查询主表ID
                String masterIdSql = menu.getSqlText() + " LIMIT " + batchSize + " OFFSET " + offset;
                List<Map<String, Object>> masterBatch = jdbcTemplate.queryForList(masterIdSql);

                if (masterBatch.isEmpty()) {
                    break;
                }

                // 查询从表数据
                for (Map<String, Object> masterRow : masterBatch) {
                    Object masterKeyValue = masterRow.get(primaryKeyField);
                    if (masterKeyValue == null) continue;

                    String detailSql = detailTable.getSqlText();
                    String upperSql = detailSql.toUpperCase();
                    String whereClause = upperSql.contains(" WHERE ")
                        ? " AND " + detailTable.getForeignKey() + " = " + masterKeyValue
                        : " WHERE " + detailTable.getForeignKey() + " = " + masterKeyValue;
                    detailSql = detailSql + whereClause;

                    List<Map<String, Object>> detailRows = jdbcTemplate.queryForList(detailSql);

                    // 写入数据行
                    for (Map<String, Object> row : detailRows) {
                        Row dataRow = sheet.createRow(sheet.getLastRowNum() + 1);
                        for (int i = 0; i < columns.size(); i++) {
                            Cell cell = dataRow.createCell(i);
                            Object value = row.get(columns.get(i).getField());
                            setCellValue(cell, value);
                        }
                    }
                }

                offset += batchSize;

                if (masterBatch.size() < batchSize) {
                    break;
                }
            }

            // 设置固定列宽（SXSSFWorkbook 不支持 autoSizeColumn）
            for (int i = 0; i < columns.size(); i++) {
                int fieldLength = columns.get(i).getField() != null ? columns.get(i).getField().length() : 10;
                int columnWidth = Math.max(15, Math.min(50, fieldLength * 2));
                sheet.setColumnWidth(i, columnWidth * 256);
            }
        }
    }

    /**
     * 创建表头样式
     */
    private CellStyle createHeaderStyle(SXSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    /**
     * 设置单元格值
     */
    private void setCellValue(Cell cell, Object value) {
        if (value == null) {
            cell.setCellValue("");
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellValue(String.valueOf(value));
        }
    }

    /**
     * 构建动态SQL（简化版本，避免访问MenuService私有方法）
     */
    private String buildDynamicSql(String sqlTemplate, Map<String, Object> params) {
        String sql = sqlTemplate;

        if (params != null && !params.isEmpty()) {
            StringBuilder whereClause = new StringBuilder();
            int index = 0;
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                Object value = entry.getValue();
                if (value != null && !"".equals(value)) {
                    if (index > 0) {
                        whereClause.append(" AND ");
                    }
                    String strValue = String.valueOf(value);
                    String fieldName = entry.getKey();
                    whereClause.append(fieldName).append(" = '").append(strValue).append("'");
                    index++;
                }
            }

            if (whereClause.length() > 0) {
                String upperSql = sql.toUpperCase();
                if (upperSql.contains(" WHERE ")) {
                    sql += " AND " + whereClause;
                } else {
                    sql += " WHERE " + whereClause;
                }
            }
        }

        return sql;
    }

    /**
     * 查询导出任务详情
     */
    public ExportTaskResponse getExportTask(Long taskId) {
        SysExportTask task = exportTaskMapper.selectById(taskId);
        if (task == null) {
            return null;
        }
        return convertToResponse(task);
    }

    /**
     * 分页查询导出任务
     */
    public IPage<ExportTaskResponse> queryExportTasks(ExportTaskQueryRequest request, String username) {
        Page<SysExportTask> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<SysExportTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysExportTask::getCreatedBy, username);

        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            wrapper.eq(SysExportTask::getStatus, request.getStatus());
        }

        if (request.getTaskName() != null && !request.getTaskName().isEmpty()) {
            wrapper.like(SysExportTask::getTaskName, request.getTaskName());
        }

        wrapper.orderByDesc(SysExportTask::getCreatedTime);

        IPage<SysExportTask> taskPage = exportTaskMapper.selectPage(page, wrapper);

        // 转换为响应对象
        Page<ExportTaskResponse> responsePage = new Page<>(taskPage.getCurrent(), taskPage.getSize(), taskPage.getTotal());
        List<ExportTaskResponse> records = taskPage.getRecords().stream()
            .map(this::convertToResponse)
            .toList();
        responsePage.setRecords(records);

        return responsePage;
    }

    /**
     * 删除导出任务
     */
    @Transactional
    public void deleteExportTask(Long taskId, String username) {
        SysExportTask task = exportTaskMapper.selectById(taskId);
        if (task == null) {
            throw new RuntimeException("任务不存在");
        }

        if (!task.getCreatedBy().equals(username)) {
            throw new RuntimeException("无权删除此任务");
        }

        // 删除文件
        if (task.getFilePath() != null) {
            try {
                Files.deleteIfExists(Paths.get(task.getFilePath()));
            } catch (Exception e) {
                log.warn("删除导出文件失败: filePath={}", task.getFilePath(), e);
            }
        }

        // 删除任务记录
        exportTaskMapper.deleteById(taskId);

        // 推送更新后的待下载数量
        try {
            Long userId = getCurrentUserId();
            if (userId != null) {
                int pendingCount = getPendingCount(username);
                webSocketService.sendExportPendingCountToUser(userId, pendingCount);
            }
        } catch (Exception e) {
            log.error("Failed to send WebSocket notification for task deletion", e);
        }
    }

    /**
     * 获取未下载任务数量（已完成但未下载的任务）
     */
    public int getPendingCount(String username) {
        LambdaQueryWrapper<SysExportTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysExportTask::getCreatedBy, username);
        wrapper.eq(SysExportTask::getStatus, "completed");
        // 统计已完成、文件存在、且未下载的任务
        wrapper.isNotNull(SysExportTask::getFilePath);
        wrapper.eq(SysExportTask::getDownloaded, 0);

        List<SysExportTask> tasks = exportTaskMapper.selectList(wrapper);

        // 过滤出文件确实存在的任务
        int count = 0;
        for (SysExportTask task : tasks) {
            if (task.getFilePath() != null) {
                try {
                    File file = new File(task.getFilePath());
                    if (file.exists()) {
                        count++;
                    }
                } catch (Exception e) {
                    // 忽略文件检查错误
                }
            }
        }

        return count;
    }

    /**
     * 转换为响应对象
     */
    private ExportTaskResponse convertToResponse(SysExportTask task) {
        ExportTaskResponse response = new ExportTaskResponse();
        response.setId(task.getId());
        response.setTaskName(task.getTaskName());
        response.setMenuId(task.getMenuId());
        response.setExportMode(task.getExportMode());
        response.setTotalCount(task.getTotalCount());
        response.setExportedCount(task.getExportedCount());
        response.setStatus(task.getStatus());
        response.setFilePath(task.getFilePath());
        response.setErrorMessage(task.getErrorMessage());
        response.setCreatedBy(task.getCreatedBy());
        response.setCreatedTime(task.getCreatedTime() != null ? task.getCreatedTime().toString() : null);
        response.setStartTime(task.getStartTime() != null ? task.getStartTime().toString() : null);
        response.setEndTime(task.getEndTime() != null ? task.getEndTime().toString() : null);

        // 计算进度
        if (task.getTotalCount() != null && task.getTotalCount() > 0) {
            response.setProgress(task.getExportedCount() * 100 / task.getTotalCount());
        } else {
            response.setProgress(0);
        }

        // 状态描述
        response.setStatusDesc(getStatusDesc(task.getStatus()));

        // 下载URL
        if ("completed".equals(task.getStatus()) && task.getFilePath() != null) {
            response.setDownloadUrl("/api/sys/export/download/" + task.getId());
        }

        return response;
    }

    /**
     * 获取状态描述
     */
    private String getStatusDesc(String status) {
        return switch (status) {
            case "pending" -> "等待中";
            case "processing" -> "处理中";
            case "completed" -> "已完成";
            case "failed" -> "失败";
            default -> "未知";
        };
    }

    /**
     * 标记任务为已下载
     */
    public void markAsDownloaded(Long taskId) {
        SysExportTask task = exportTaskMapper.selectById(taskId);
        if (task != null) {
            task.setDownloaded(1);
            exportTaskMapper.updateById(task);
        }
    }

    /**
     * 从Spring Security上下文获取当前登录用户ID
     * 支持 LoginUser 和 UsernamePasswordAuthenticationToken（WebSocket 连接）
     */
    private Long getCurrentUserId() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            log.debug("getCurrentUserId: authentication.getClass={}, principal.getClass={}, name={}, details={}",
                authentication.getClass().getSimpleName(),
                authentication.getPrincipal() != null ? authentication.getPrincipal().getClass().getSimpleName() : "null",
                authentication.getName(),
                authentication.getDetails());

            // 支持 LoginUser（HTTP 请求）
            if (authentication.getPrincipal() instanceof com.example.wms.security.LoginUser) {
                com.example.wms.security.LoginUser loginUser =
                    (com.example.wms.security.LoginUser) authentication.getPrincipal();
                Long userId = loginUser.getUserId();
                log.debug("getCurrentUserId: Found LoginUser, userId={}", userId);
                return userId;
            }
            // 支持 UsernamePasswordAuthenticationToken（WebSocket 连接）
            // WebSocketAuthChannelInterceptor 将 userId 存储在 details 或 name 中
            if (authentication.getDetails() instanceof Long) {
                Long userId = (Long) authentication.getDetails();
                log.debug("getCurrentUserId: Found userId in details, userId={}", userId);
                return userId;
            }
            // 从 Principal 的 name 获取（现在是 userId 字符串）
            if (authentication.getName() != null) {
                try {
                    Long userId = Long.parseLong(authentication.getName());
                    log.debug("getCurrentUserId: Parsed userId from name, userId={}", userId);
                    return userId;
                } catch (NumberFormatException e) {
                    log.warn("getCurrentUserId: Cannot parse name as Long: {}", authentication.getName());
                }
            }
        }
        // 如果无法获取，返回null（推送将被跳过）
        log.warn("getCurrentUserId: Unable to get userId, returning null");
        return null;
    }
}
