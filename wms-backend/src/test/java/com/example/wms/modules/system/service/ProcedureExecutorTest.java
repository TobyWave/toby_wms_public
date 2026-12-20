package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ProcedureParamConfigDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.jdbc.core.CallableStatementCreator;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcedureExecutorTest {

    private JdbcTemplate jdbcTemplate;
    private ProcedureExecutor executor;
    private CallableStatement callableStatement;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate = mock(JdbcTemplate.class);
        executor = new ProcedureExecutor();
        Field field = ProcedureExecutor.class.getDeclaredField("jdbcTemplate");
        field.setAccessible(true);
        field.set(executor, jdbcTemplate);
        callableStatement = mock(CallableStatement.class);
        Connection connection = mock(Connection.class);
        when(connection.prepareCall(anyString())).thenReturn(callableStatement);
        when(jdbcTemplate.execute(any(CallableStatementCreator.class), any(CallableStatementCallback.class)))
                .thenAnswer(invocation -> {
                    CallableStatementCreator creator = invocation.getArgument(0);
                    CallableStatementCallback<?> callback = invocation.getArgument(1);
                    creator.createCallableStatement(connection);
                    return callback.doInCallableStatement(callableStatement);
                });
    }

    @Test
    void decimalUsesBigDecimalAndNullUsesDeclaredSqlType() throws Exception {
        when(callableStatement.execute()).thenReturn(false);
        when(callableStatement.getResultSet()).thenReturn(null);

        ProcedureParamConfigDO decimal = param("amount", "DECIMAL");
        ProcedureParamConfigDO missing = param("note", "DECIMAL");
        executor.executeProcedure("sp_demo", List.of(decimal, missing), null,
                Map.of("amount", "12345678901234567890.123456789"), "outParams", null);

        verify(callableStatement).setBigDecimal(eq(1), eq(new BigDecimal("12345678901234567890.123456789")));
        verify(callableStatement, never()).setDouble(anyInt(), org.mockito.ArgumentMatchers.anyDouble());
        verify(callableStatement).setNull(2, Types.DECIMAL);
    }

    @Test
    void allowsExactly500Rows() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        ResultSetMetaData metaData = mock(ResultSetMetaData.class);
        when(metaData.getColumnCount()).thenReturn(1);
        when(metaData.getColumnName(1)).thenReturn("id");
        when(resultSet.getMetaData()).thenReturn(metaData);
        AtomicInteger rows = new AtomicInteger();
        when(resultSet.next()).thenAnswer(invocation -> rows.incrementAndGet() <= 500);
        when(resultSet.getObject(1)).thenAnswer(invocation -> rows.get());
        when(callableStatement.execute()).thenReturn(true);
        when(callableStatement.getResultSet()).thenReturn(resultSet);

        ProcedureParamConfigDO param = param("amount", "VARCHAR");
        var page = executor.executeProcedure(
                "sp_demo", List.of(param), null, Map.of("amount", "x"), "resultSet", null);
        assertEquals(500, page.getRecords().size());
        assertEquals(500L, page.getTotal());
    }

    @Test
    void rejectsMoreThan500Rows() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        ResultSetMetaData metaData = mock(ResultSetMetaData.class);
        when(metaData.getColumnCount()).thenReturn(1);
        when(metaData.getColumnName(1)).thenReturn("id");
        when(resultSet.getMetaData()).thenReturn(metaData);
        AtomicInteger rows = new AtomicInteger();
        when(resultSet.next()).thenAnswer(invocation -> rows.incrementAndGet() <= 501);
        when(resultSet.getObject(1)).thenReturn(1);
        when(callableStatement.execute()).thenReturn(true);
        when(callableStatement.getResultSet()).thenReturn(resultSet);

        ProcedureParamConfigDO decimal = param("amount", "VARCHAR");
        BusinessException ex = assertThrows(BusinessException.class, () -> executor.executeProcedure(
                "sp_demo", List.of(decimal), null, Map.of("amount", "x"), "resultSet", null));
        assertFalse(ex.getMessage().contains("SQLException"));
    }

    @Test
    void businessExceptionHidesDriverText() throws Exception {
        when(callableStatement.execute()).thenThrow(new SQLException("communications link failure: secret-driver-text"));
        ProcedureParamConfigDO decimal = param("amount", "VARCHAR");
        BusinessException ex = assertThrows(BusinessException.class, () -> executor.executeProcedure(
                "sp_demo", List.of(decimal), null, Map.of("amount", "x"), "outParams", null));
        assertFalse(ex.getMessage().contains("secret-driver-text"));
        assertFalse(ex.getMessage().contains("communications"));
        assertNotNull(ex.getCause());
    }

    @Test
    void checksExplicitProcedureOutcomeAndLeavesOtherOutputsAlone() throws Exception {
        var flag = param("o_result", "INT");
        flag.setType("OUT");
        var message = param("o_msg", "VARCHAR");
        message.setType("OUT");
        message.setOutField("_resultMessage");
        var params = List.of(flag, message);
        when(callableStatement.getObject(1)).thenReturn(0);
        when(callableStatement.getObject(2)).thenReturn("资源已占用");
        assertEquals(0, executor.executeProcedure("sp_demo", params, null, Map.of(), "outParams", null)
                .getRecords().get(0).get("o_result"));
        flag.setOutField("_successFlag");
        var error = assertThrows(BusinessException.class, () ->
                executor.executeProcedure("sp_demo", params, null, Map.of(), "outParams", null));
        assertEquals("资源已占用", error.getMessage());
        when(callableStatement.getObject(1)).thenReturn(1);
        assertEquals(1, executor.executeProcedure("sp_demo", params, null, Map.of(), "outParams", null)
                .getRecords().get(0).get("_successFlag"));
    }

    @Test
    void supportsFixedLiteralParamsAndBlankNumericAsNull() throws Exception {
        when(callableStatement.execute()).thenReturn(false);
        when(callableStatement.getResultSet()).thenReturn(null);

        ProcedureParamConfigDO emptyId = new ProcedureParamConfigDO();
        emptyId.setName("V_T_ID");
        emptyId.setType("IN");
        emptyId.setDataType("VARCHAR");
        emptyId.setValue("");

        ProcedureParamConfigDO action = new ProcedureParamConfigDO();
        action.setName("V_ACTION");
        action.setType("IN");
        action.setDataType("VARCHAR");
        action.setValue("Add");

        ProcedureParamConfigDO blankInt = new ProcedureParamConfigDO();
        blankInt.setName("V_NUM");
        blankInt.setType("IN");
        blankInt.setDataType("INT");
        blankInt.setValue("");

        executor.executeProcedure("M_INITECHNOLOGYPROJECT", List.of(emptyId, action, blankInt), null,
                Map.of(), "outParams", null);

        verify(callableStatement).setString(1, "");
        verify(callableStatement).setString(2, "Add");
        verify(callableStatement).setNull(3, Types.INTEGER);
    }

    private ProcedureParamConfigDO param(String name, String dataType) {
        ProcedureParamConfigDO config = new ProcedureParamConfigDO();
        config.setName(name);
        config.setType("IN");
        config.setDataType(dataType);
        config.setValue("#{" + name + "}");
        return config;
    }
}
