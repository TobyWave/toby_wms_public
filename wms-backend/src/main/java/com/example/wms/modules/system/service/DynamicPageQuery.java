package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.config.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.utils.SqlSafetyValidator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.util.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
final class DynamicPageQuery {
    private final LowCodeAccessService lowCodeAccessService;
    private final DynamicSqlBinder dynamicSqlBinder;
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    IPage<Map<String, Object>> query(SysMenu menu, MenuConfigDO config, DynamicQueryRequest request, int[] page) {
        String rawSql;
        List<ColumnConfigDO> columns;
        Map<String, Object> relations = new LinkedHashMap<>();
        boolean allowUnion = true;

        if (StringUtils.hasText(request.getParentButtonCode())) {
            lowCodeAccessService.requireOwnedButton(menu, request.getParentButtonCode());
            ButtonConfigDO parent = lowCodeAccessService.findDialogOwner(config, request.getParentButtonCode());
            ButtonPageConfigDO pageConfig = parent.getPageConfig();
            if (pageConfig == null) {
                throw new BusinessException("弹窗页面未配置");
            }
            if (request.getDetailTableIndex() != null) {
                if (pageConfig.getDetailTables() == null
                        || request.getDetailTableIndex() < 0
                        || request.getDetailTableIndex() >= pageConfig.getDetailTables().size()) {
                    throw new BusinessException("从表索引超出范围");
                }
                DetailTableConfigDO detail = pageConfig.getDetailTables().get(request.getDetailTableIndex());
                rawSql = detail.getSqlText();
                columns = detail.getColumnList();
                relations.putAll(relationParams(request, detail));
            } else {
                rawSql = pageConfig.getSqlText();
                columns = pageConfig.getColumnList();
            }
        } else if (request.getDetailTableIndex() != null) {
            if (config.getDetailTables() == null || config.getDetailTables().isEmpty()) {
                throw new BusinessException("菜单未配置从表");
            }
            int detailIndex = request.getDetailTableIndex();
            if (detailIndex < 0 || detailIndex >= config.getDetailTables().size()) {
                throw new BusinessException("从表索引超出范围");
            }
            DetailTableConfigDO detail = config.getDetailTables().get(detailIndex);
            rawSql = detail.getSqlText();
            columns = detail.getColumnList();
            relations.putAll(relationParams(request, detail));
        } else {
            rawSql = menu.getSqlText();
            columns = config.getColumnList();
        }

        if (!StringUtils.hasText(rawSql)) {
            throw new BusinessException("菜单SQL配置为空");
        }
        long started = System.nanoTime();
        try {
            if (StringUtils.hasText(request.getLocateKey())) {
                if (page[1] != 1 || request.getDetailTableIndex() != null || request.getParentButtonCode() != null
                        || !("form".equals(menu.getPageType()) || "document".equals(menu.getPageType()))) {
                    throw new BusinessException("只能定位单头记录");
                }
                SqlSafetyValidator.assertReadSelect(rawSql, true);
                var key = columns.stream().filter(c -> Boolean.TRUE.equals(c.getIsPrimaryKey()))
                        .map(ColumnConfigDO::getField).findFirst().orElse("id");
                DynamicSqlBinder.assertColumn(key, columns);
                var query = dynamicSqlBinder.bindSelect(DerivedTableSql.wrapAsDerivedTable(rawSql), request.getParams(), columns);
                var order = dynamicSqlBinder.appendOrderBy(new DynamicSqlBinder.BoundQuery("", Map.of()),
                        StringUtils.hasText(request.getSortField()) ? request.getSortField() : key,
                        request.getSortOrder(), columns);
                var params = new LinkedHashMap<>(query.getParams());
                params.put("_locate", request.getLocateKey());
                Integer position = jdbc.queryForObject("SELECT MIN(pos) FROM (SELECT " + key
                        + " AS row_key, ROW_NUMBER() OVER (" + order.getSql() + ") AS pos FROM ("
                        + query.getSql() + ") src) ranked WHERE row_key=:_locate", params, Integer.class);
                if (position == null) throw new BusinessException("已保存，但当前查询范围内未找到该记录");
                page[0] = position;
                if (!StringUtils.hasText(request.getSortField())) request.setSortField(key);
            }
            return runPagedSelect(rawSql, request.getParams(), columns, relations, page[0], page[1],
                    request.getSortField(), request.getSortOrder(), request.getI18nConfig(), request.getLocale(), allowUnion);
        } finally {
            long elapsed = (System.nanoTime() - started) / 1_000_000;
            if (elapsed >= 1000) {
                log.warn("动态分页慢查询 menuId={} detailIndex={} page={} size={} elapsedMs={}",
                        menu.getId(), request.getDetailTableIndex(), page[0], page[1], elapsed);
            }
        }
    }

    private Map<String, Object> relationParams(DynamicQueryRequest request, DetailTableConfigDO detail) {
        Map<String, Object> relations = new LinkedHashMap<>();
        if (hasDataMapping(detail)) {
            for (DetailTableConfigDO.DataMappingDO mapping : detail.getDataMapping()) {
                Object value = getMappingValue(request, mapping);
                if (value != null && StringUtils.hasText(mapping.getTargetField())) {
                    relations.put(mapping.getTargetField(), value);
                }
            }
            return relations;
        }
        if (request.getMasterKeyValue() != null) {
            String linkField = detail.getLinkField();
            String foreignKey = detail.getForeignKey();
            if (!StringUtils.hasText(linkField) && !StringUtils.hasText(foreignKey)) {
                throw new BusinessException("从表关联字段配置为空（请配置 dataMapping 或 linkField/foreignKey）");
            }
            String keyField = StringUtils.hasText(linkField) ? linkField : foreignKey;
            relations.put(keyField, request.getMasterKeyValue());
        }
        return relations;
    }

    IPage<Map<String, Object>> runPagedSelect(String rawSql, Map<String, Object> params, List<ColumnConfigDO> columns,
                                                      Map<String, Object> relations, int pageNum, int pageSize,
                                                      String sortField, String sortOrder, String i18nConfig, String locale,
                                                      boolean allowUnion) {
        SqlSafetyValidator.assertReadSelect(rawSql, allowUnion);
        String wrapped = DerivedTableSql.wrapAsDerivedTable(rawSql);
        DynamicSqlBinder.BoundQuery bound = dynamicSqlBinder.bindSelect(wrapped, params, columns);
        bound = dynamicSqlBinder.appendEqualities(bound, relations);
        if (StringUtils.hasText(sortField)) {
            bound = dynamicSqlBinder.appendOrderBy(bound, sortField, sortOrder, columns);
        }
        Map<String, Object> countParams = new LinkedHashMap<>(bound.getParams());
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM (" + bound.getSql() + ") AS tmp_count", countParams, Long.class);
        if (total == null) {
            total = 0L;
        }
        Page<Map<String, Object>> page = new Page<>(pageNum, pageSize, total);
        long offset = (pageNum - 1L) * pageSize;
        if (offset >= total) {
            return page;
        }
        Map<String, Object> pageParams = new LinkedHashMap<>(bound.getParams());
        pageParams.put("_limit", pageSize);
        pageParams.put("_offset", offset);
        List<Map<String, Object>> records = jdbc.queryForList(
                bound.getSql() + " LIMIT :_limit OFFSET :_offset", pageParams);
        if (StringUtils.hasText(i18nConfig) && StringUtils.hasText(locale)) {
            records = applyI18nToRecords(records, i18nConfig, locale);
        }
        page.setRecords(records);
        return page;
    }

    static int[] normalizePage(Integer pageNum, Integer pageSize) {
        int num = pageNum == null ? 1 : pageNum;
        int size = pageSize == null ? 50 : pageSize;
        if (num < 1) {
            throw new BusinessException("页码必须大于等于1");
        }
        if (size < 1 || size > 1000) {
            throw new BusinessException("每页条数不能超过1000");
        }
        return new int[]{num, size};
    }

    /**
     * 应用多语言翻译到查询结果记录
     * @param records 查询结果记录
     * @param i18nConfigJson 多语言配置JSON
     * @param locale 语言代码
     * @return 应用翻译后的记录
     */
    private List<Map<String, Object>> applyI18nToRecords(
            List<Map<String, Object>> records,
            String i18nConfigJson,
            String locale) {
        if (records == null || records.isEmpty()) {
            return records;
        }

        try {
            // 解析 i18n 配置
            Map<String, Object> i18nConfig = objectMapper.readValue(i18nConfigJson, new TypeReference<Map<String, Object>>() {});

            // 获取弹窗按钮的翻译配置
            Map<String, Object> buttons = (Map<String, Object>) i18nConfig.get("buttons");
            if (buttons == null || buttons.isEmpty()) {
                return records;
            }

            // 遍历每个按钮的翻译配置
            for (Map.Entry<String, Object> buttonEntry : buttons.entrySet()) {
                Map<String, Object> buttonConfig = (Map<String, Object>) buttonEntry.getValue();
                Map<String, Object> dialogConfig = (Map<String, Object>) buttonConfig.get("dialogConfig");
                if (dialogConfig == null) {
                    continue;
                }

                // 应用列字段翻译
                Map<String, Object> columns = (Map<String, Object>) dialogConfig.get("columns");
                if (columns != null && !columns.isEmpty()) {
                    for (Map<String, Object> record : records) {
                        for (Map.Entry<String, Object> columnEntry : columns.entrySet()) {
                            String fieldName = columnEntry.getKey();
                            Map<String, Object> columnI18n = (Map<String, Object>) columnEntry.getValue();
                            Map<String, Object> labelConfig = (Map<String, Object>) columnI18n.get("label");

                            if (labelConfig != null && labelConfig.containsKey(locale)) {
                                String translatedLabel = (String) labelConfig.get(locale);
                                // 如果记录中有这个字段，替换其值
                                if (record.containsKey(fieldName)) {
                                    Object originalValue = record.get(fieldName);
                                    record.put(fieldName + "_i18n", translatedLabel);
                                    // 保留原始值在另一个字段中（如果需要）
                                    // record.put(fieldName + "_original", originalValue);
                                }
                            }
                        }
                    }
                }

                // 应用按钮翻译
                Map<String, Object> dialogButtons = (Map<String, Object>) dialogConfig.get("buttons");
                if (dialogButtons != null && !dialogButtons.isEmpty()) {
                    // 按钮翻译通常用于前端显示，这里可以记录到某个特殊字段
                    // 或者直接忽略，因为按钮翻译主要在前端处理
                }
            }

        } catch (JsonProcessingException e) {
            log.warn("解析 i18n 配置失败", e);
        }

        return records;
    }

    // ==================== 数据映射辅助方法 ====================

    /**
     * 检查从表是否配置了 dataMapping
     * @param detailTable 从表配置
     * @return 是否配置了 dataMapping
     */
    private boolean hasDataMapping(DetailTableConfigDO detailTable) {
        return detailTable.getDataMapping() != null && !detailTable.getDataMapping().isEmpty();
    }

    /**
     * 从请求中获取映射字段的值
     * 优先从 parentData 中获取，其次从 params 中查找
     * @param request 查询请求
     * @param mapping 数据映射配置
     * @return 映射字段的值
     */
    private Object getMappingValue(DynamicQueryRequest request, DetailTableConfigDO.DataMappingDO mapping) {
        // 优先从 parentData 中获取
        if (request.getParentData() != null) {
            Object value = request.getParentData().get(mapping.getSourceField());
            if (value != null) return value;
        }

        // 兼容：从 params 中查找
        if (request.getParams() != null) {
            Object value = request.getParams().get(mapping.getSourceField());
            if (value != null) return value;
        }

        // 兼容：如果 sourceField 是 "id"，尝试从 masterKeyValue 获取
        if ("id".equalsIgnoreCase(mapping.getSourceField()) && request.getMasterKeyValue() != null) {
            return request.getMasterKeyValue();
        }

        return null;
    }
}
