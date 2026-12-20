package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExportDetailQueryTest {
    @Test
    void preservesAdjacentSnowflakeIdsAndBindsTextKeys() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:keys;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new NamedParameterJdbcTemplate(source);
        var db = jdbc.getJdbcTemplate();
        db.execute("CREATE TABLE details(owner_id BIGINT, code VARCHAR(30))");
        db.execute("INSERT INTO details VALUES (2131645771324149761,'A''1'),(2131645771324149762,'B')");
        List<String> keys = new ArrayList<>();
        new ExportDetailQuery(jdbc, "SELECT * FROM details", "owner_id").forEachRow(
                List.of(Map.of("id", 2131645771324149762L), Map.of("id", 2131645771324149761L)), "id",
                (key, row) -> keys.add(row.get("code").toString()));
        assertEquals(List.of("B", "A'1"), keys);
        keys.clear();
        new ExportDetailQuery(jdbc, "SELECT * FROM details", "code").forEachRow(
                List.of(Map.of("id", "A'1"), Map.of("id", "missing")), "id",
                (key, row) -> keys.add(key));
        assertEquals(List.of("A'1"), keys);
    }

    @Test
    void batchesKeysInMasterOrderWithoutLeakingHelperColumns() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:batch;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = spy(new NamedParameterJdbcTemplate(source));
        var db = jdbc.getJdbcTemplate();
        db.execute("CREATE TABLE lines(master_id BIGINT, item VARCHAR(20))");
        db.execute("INSERT INTO lines VALUES (1,'one'),(2,'two'),(3,'outside'),(2,'other')");
        var query = new ExportDetailQuery(jdbc, "SELECT * FROM lines", "master_id");
        List<Map<String, Object>> masters = new ArrayList<>();
        masters.add(Map.of("id", 2L));
        masters.add(Map.of());
        for (int i = 1; i < ExportDetailQuery.BATCH_SIZE; i++) masters.add(Map.of("id", 100L + i));
        masters.add(Map.of("id", 1L));
        List<String> actual = new ArrayList<>();
        query.forEachRow(masters, "id", (key, row) -> {
            assertEquals(2, row.size());
            assertEquals(key, row.get("master_id").toString());
            actual.add(key);
        });
        assertEquals(List.of("2", "2", "1"), actual);
        verify(jdbc, times(2)).query(anyString(), anyMap(), any(RowCallbackHandler.class));
        assertThrows(BusinessException.class, () -> new ExportDetailQuery(jdbc, "SELECT * FROM lines", "bad key"));
    }
}
