package com.example.wms.modules.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.DataSource;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.dashboard.dto.BiDataResponse;
import com.example.wms.modules.dashboard.dto.BiSourceRequest;
import com.example.wms.modules.dashboard.mapper.DataSourceMapper;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.example.wms.utils.SqlParserUtil;
import com.example.wms.utils.SqlSafetyValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BiSourceService {
    private final DataSourceMapper sources;
    private final LowCodeAccessService access;
    private final JdbcTemplate jdbc;

    public record SourceResponse(String id, String name, String sourceCode, String accessMenuId,
                                 String sqlText, int refreshInterval, boolean enabled) {}

    public List<SourceResponse> list() {
        return sources.selectList(new LambdaQueryWrapper<DataSource>().eq(DataSource::getType, "sql")
                .orderByDesc(DataSource::getId)).stream()
                .map(s -> new SourceResponse(s.getId().toString(), s.getName(), s.getSourceCode(),
                        s.getAccessMenuId().toString(), s.getSqlText(), s.getRefreshInterval(), isEnabled(s)))
                .toList();
    }

    private boolean isEnabled(DataSource source) {
        return Integer.valueOf(1).equals(source.getIsActive());
    }

    private DataSource source(Long id) {
        var s = sources.selectById(id);
        if (s == null || !"sql".equals(s.getType())) throw new BusinessException("BI 数据源不存在");
        return s;
    }

    private void checkMenu(Long id) {
        var menu = access.requireMenu(id);
        if (!Integer.valueOf(1).equals(menu.getStatus()) || "directory".equals(menu.getPageType())) {
            throw new BusinessException("请绑定已启用的业务菜单");
        }
    }

    @Transactional(readOnly = true)
    public BiDataResponse test(BiSourceRequest request) {
        checkMenu(request.accessMenuId());
        return query(request.sqlText(), 20, request.refreshInterval());
    }

    public String save(Long id, BiSourceRequest request) {
        var s = id == null ? new DataSource() : source(id);
        if (request.enabled()) {
            checkMenu(request.accessMenuId());
            query(request.sqlText(), 1, request.refreshInterval());
        } else {
            checkedSql(request.sqlText());
        }
        s.setType("sql");
        s.setName(request.name().trim());
        s.setSourceCode(request.sourceCode());
        s.setSqlText(request.sqlText());
        s.setAccessMenuId(request.accessMenuId());
        s.setRefreshInterval(request.refreshInterval());
        s.setIsActive(request.enabled() ? 1 : 0);
        try {
            int count = id == null ? sources.insert(s) : sources.updateById(s);
            if (count != 1) throw new BusinessException("数据源保存失败，请刷新后重试");
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("数据源编码已使用");
        }
        return s.getId().toString();
    }

    @Transactional
    public void delete(Long id) {
        source(id);
        Integer used = jdbc.queryForObject("SELECT COUNT(*) FROM " + WmsTables.DASHBOARD_CONFIG
                + " WHERE deleted=0 AND JSON_SEARCH(chart_config,'one',?,NULL,'$[*].dataSourceId') IS NOT NULL",
                Integer.class, id.toString());
        if (used != null && used > 0) throw new BusinessException("大屏仍在使用该数据源，请先解除绑定");
        if (sources.deleteById(id) != 1) throw new BusinessException("数据源已删除");
    }

    @Transactional(readOnly = true)
    public BiDataResponse data(Long id) {
        var s = source(id);
        if (!isEnabled(s)) throw new BusinessException("数据源已停用");
        checkMenu(s.getAccessMenuId());
        return query(s.getSqlText(), 500, s.getRefreshInterval());
    }

    static String checkedSql(String sql) {
        if (sql == null || sql.isBlank() || sql.length() > 16000 || sql.contains("#{") || sql.contains("${")) {
            throw new BusinessException("请填写不含参数占位符的单条 SELECT");
        }
        var parts = SqlParserUtil.parseMultipleSql(sql);
        if (parts.size() != 1) throw new BusinessException("只允许单条 SELECT");
        SqlParserUtil.validateSqlStatements(parts);
        SqlSafetyValidator.assertSingleReadSelect(sql);
        return parts.getFirst();
    }

    private static final Set<Integer> NUMERIC = Set.of(Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT,
            Types.FLOAT, Types.REAL, Types.DOUBLE, Types.NUMERIC, Types.DECIMAL);

    BiDataResponse query(String sql, int limit, int interval) {
        String statement = checkedSql(sql);
        try {
            return jdbc.query(connection -> {
                var ps = connection.prepareStatement(statement);
                ps.setQueryTimeout(10);
                ps.setMaxRows(limit + 1);
                return ps;
            }, (ResultSetExtractor<BiDataResponse>) rs -> {
                var meta = rs.getMetaData();
                var fields = new ArrayList<BiDataResponse.Field>();
                var names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
                if (meta.getColumnCount() > 64) throw new BusinessException("最多返回 64 列");
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    String name = meta.getColumnLabel(i);
                    if (name.isBlank() || !names.add(name)) throw new BusinessException("字段名为空或重复，请使用 AS 设置唯一别名");
                    fields.add(new BiDataResponse.Field(name, meta.getColumnTypeName(i), NUMERIC.contains(meta.getColumnType(i))));
                }
                var rows = new ArrayList<Map<String, Object>>();
                while (rows.size() < limit && rs.next()) {
                    var row = new LinkedHashMap<String, Object>();
                    for (int i = 0; i < fields.size(); i++) {
                        var field = fields.get(i);
                        row.put(field.name(), field.numeric() ? rs.getObject(i + 1) : rs.getString(i + 1));
                    }
                    rows.add(row);
                }
                return new BiDataResponse(fields, rows, interval, rows.size() == limit && rs.next());
            });
        } catch (DataAccessException ex) {
            throw new BusinessException("查询失败，请检查表名、字段及查询耗时（限 10 秒）");
        }
    }
}
