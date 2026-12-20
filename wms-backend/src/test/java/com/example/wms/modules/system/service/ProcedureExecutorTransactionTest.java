package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import org.h2.tools.SimpleResultSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 ProcedureExecutor.executeProcedure 独立 Bean 的 @Transactional 代理事务边界：
 * 过程执行、结果集读取与 500 行超限异常均在同一事务中；未显式 COMMIT 的 DML 在超限或 SQL 异常时自动回滚。
 */
@SpringJUnitConfig(ProcedureExecutorTransactionTest.Config.class)
public class ProcedureExecutorTransactionTest {

    @Autowired
    private ProcedureExecutor procedureExecutor;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public static ResultSet insertAndReturnRows(Connection conn, int rowCount) throws SQLException {
        SimpleResultSet rs = new SimpleResultSet();
        rs.addColumn("id", Types.INTEGER, 10, 0);
        if ("jdbc:columnlist:connection".equals(conn.getMetaData().getURL())) {
            return rs;
        }
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO t_proc_tx (id, tag) VALUES (?, ?)")) {
            ps.setInt(1, rowCount);
            ps.setString(2, "rows-" + rowCount);
            ps.executeUpdate();
        }
        for (int i = 1; i <= rowCount; i++) {
            rs.addRow(i);
        }
        return rs;
    }

    public static void insertAndFail(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO t_proc_tx (id, tag) VALUES (999, 'fail')")) {
            ps.executeUpdate();
        }
        throw new SQLException("simulated procedure failure");
    }

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS t_proc_tx");
        jdbcTemplate.execute("CREATE TABLE t_proc_tx (id INT PRIMARY KEY, tag VARCHAR(32))");
        jdbcTemplate.execute("DROP ALIAS IF EXISTS sp_insert_and_return_rows");
        jdbcTemplate.execute("DROP ALIAS IF EXISTS sp_insert_and_fail");
        jdbcTemplate.execute("CREATE ALIAS sp_insert_and_return_rows FOR '"
                + ProcedureExecutorTransactionTest.class.getName() + ".insertAndReturnRows'");
        jdbcTemplate.execute("CREATE ALIAS sp_insert_and_fail FOR '"
                + ProcedureExecutorTransactionTest.class.getName() + ".insertAndFail'");
    }

    @Test
    void proxyCommitsAt500RowsAndRollsBackAt501RowsAndOnSqlError() {
        assertTrue(AopUtils.isAopProxy(procedureExecutor), "ProcedureExecutor 应由 Spring 事务代理包装");

        // 1. 恰好 500 行放行并提交事务
        com.example.wms.modules.system.dto.config.ProcedureParamConfigDO countParam =
                new com.example.wms.modules.system.dto.config.ProcedureParamConfigDO();
        countParam.setName("rowCount");
        countParam.setType("IN");
        countParam.setDataType("INT");
        countParam.setValue("#{rowCount}");

        var okPage = procedureExecutor.executeProcedure(
                "sp_insert_and_return_rows", List.of(countParam), null,
                Map.of("rowCount", 500), "resultSet", null);
        assertEquals(500, okPage.getRecords().size());
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_proc_tx WHERE id = 500", Integer.class));

        // 2. 501 行触发超限异常，Spring 事务代理自动回滚存储过程内的 INSERT
        assertThrows(BusinessException.class, () -> procedureExecutor.executeProcedure(
                "sp_insert_and_return_rows", List.of(countParam), null,
                Map.of("rowCount", 501), "resultSet", null));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_proc_tx WHERE id = 501", Integer.class));

        // 3. 存储过程内部抛出 SQLException，Spring 事务代理自动回滚过程内的 INSERT
        assertThrows(BusinessException.class, () -> procedureExecutor.executeProcedure(
                "sp_insert_and_fail", List.of(), null,
                Map.of(), "outParams", null));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_proc_tx WHERE id = 999", Integer.class));
    }

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean
        DataSource dataSource() {
            DriverManagerDataSource ds = new DriverManagerDataSource();
            ds.setDriverClassName("org.h2.Driver");
            ds.setUrl("jdbc:h2:mem:proc_tx_test;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            ds.setPassword("");
            return ds;
        }

        @Bean
        JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean
        ProcedureExecutor procedureExecutor(JdbcTemplate jdbcTemplate) {
            return new ProcedureExecutor(jdbcTemplate);
        }
    }
}
