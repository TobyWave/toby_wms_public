package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.SqlWithParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 菜单动态 SQL 执行器（独立 Bean）。
 *
 * 提取自 MenuService，让 @Transactional 在跨 Bean 调用时通过 Spring AOP 代理真正生效。
 * 原 MenuService.executeCustomSql 是 private + 同类自调用（queryDynamicData 直接调它），
 * Spring AOP 代理不拦截 private 方法和同类自调用，事务完全不生效——多条 SQL 中途失败不会回滚。
 *
 * 提取为独立 Bean 后，MenuService 通过注入的代理对象调用本类的 public 方法，
 * 事务织入点正常工作。
 */
@Slf4j
@Component
public class MenuDynamicSqlExecutor {

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Autowired
    public MenuDynamicSqlExecutor(JdbcTemplate jdbcTemplate) {
        this.namedParameterJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    /**
     * 事务执行多条参数化 SQL（增删改），任一失败则全部回滚。
     *
     * <p>所有 SQL 必须是写操作（INSERT/UPDATE/DELETE 及非 SELECT 的 DDL/DML）。
     * SELECT 查询不应走此方法（查询无副作用，无需事务回滚），由调用方在 MenuService 中直接执行。
     *
     * <p>所有 SQL 在同一事务内逐条通过 {@link NamedParameterJdbcTemplate#update(String, Map)} 执行，
     * 共享同一连接；任一抛出异常即触发整个事务回滚（{@link Transactional#rollbackFor()} = Exception.class）。
     *
     * @param menuId 菜单ID（仅用于日志）
     * @param sqls 待执行的 SqlWithParams 列表（每条含 SQL + params）
     * @param action 操作类型（仅用于日志）
     * @return 受影响总行数（包在 Page.total 中，records 为空列表，与原 MenuService 返回结构一致）
     */
    @Transactional(rollbackFor = Exception.class)
    public IPage<Map<String, Object>> executeTransactionally(
            Long menuId,
            List<SqlWithParams> sqls,
            String action) {
        log.info("事务执行 {} 条 SQL，menuId={}, action={}", sqls.size(), menuId, action);
        long totalAffected = 0;
        for (int i = 0; i < sqls.size(); i++) {
            SqlWithParams swp = sqls.get(i);
            try {
                log.info("执行第 {}/{} 条 SQL: {}", i + 1, sqls.size(), swp.getSql());
                int affected = namedParameterJdbcTemplate.update(swp.getSql(), swp.getParams());
                totalAffected += affected;
                log.info("第 {}/{} 条 SQL 执行成功，影响 {} 行", i + 1, sqls.size(), affected);
            } catch (Exception e) {
                // 保留原始异常链；包装为 BusinessException 触发 rollback（rollbackFor=Exception.class 也会回滚 RuntimeException）
                String errorMsg = String.format(
                        "执行第%d/%d条SQL失败: %s。事务已回滚。",
                        i + 1, sqls.size(), e.getMessage());
                log.error(errorMsg);
                log.error("失败的SQL: {}", swp.getSql());
                throw new BusinessException(errorMsg, e);
            }
        }
        log.info("事务执行完成，共 {} 条 SQL，影响总行数 {}", sqls.size(), totalAffected);

        Page<Map<String, Object>> page = new Page<>(1, 1, totalAffected > 0 ? 1 : 0);
        page.setRecords(new java.util.ArrayList<>());
        page.setTotal(totalAffected);
        return page;
    }
}
