package com.example.wms.modules.system.service;

import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MenuServiceDataSourceParamTest {

    @Test
    void bindDataSourceParametersLeavesPlainSqlUntouched() {
        String sql = "SELECT id AS value, name AS label FROM demo_option_item WHERE status = '1'";
        MenuService.BoundDataSourceSql bound = MenuService.bindDataSourceParameters(sql, Map.of("project_id", "P1"));
        assertEquals(sql, bound.sql());
        assertTrue(bound.parameters().isEmpty());
    }

    @Test
    void bindDataSourceParametersMatchesCaseInsensitiveAndSkipsLiterals() {
        String sql = "SELECT id AS value, CONCAT(item_name, ' (#{keep})') AS label " +
                "FROM demo_option_item WHERE status = '1' AND project_id = #{PROJECT_ID} AND code <> #{Missing}";
        MenuService.BoundDataSourceSql bound = MenuService.bindDataSourceParameters(
                sql, Map.of("project_id", "PROJ-01"));

        assertEquals(
                "SELECT id AS value, CONCAT(item_name, ' (#{keep})') AS label " +
                        "FROM demo_option_item WHERE status = '1' AND project_id = ? AND code <> ?",
                bound.sql());
        assertEquals(2, bound.parameters().size());
        assertEquals("PROJ-01", bound.parameters().get(0));
        assertNull(bound.parameters().get(1));
    }

    @Test
    void buttonPageConfigOpenConditionSerializesAndDeserializes() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ButtonPageConfigDO config = new ButtonPageConfigDO();
        config.setPageTitle("明细配置");
        config.setOpenConditionField("record_type");
        config.setOpenConditionValues("Detail");
        config.setOpenConditionMessage("只有指定类型的记录才允许打开配置");

        String json = mapper.writeValueAsString(config);
        ButtonPageConfigDO restored = mapper.readValue(json, ButtonPageConfigDO.class);
        assertEquals("record_type", restored.getOpenConditionField());
        assertEquals("Detail", restored.getOpenConditionValues());
        assertEquals("只有指定类型的记录才允许打开配置", restored.getOpenConditionMessage());

        // 旧配置不带打开条件字段时正常反序列化为 null
        ButtonPageConfigDO legacy = mapper.readValue("{\"pageTitle\":\"明细列表\"}", ButtonPageConfigDO.class);
        assertEquals("明细列表", legacy.getPageTitle());
        assertNull(legacy.getOpenConditionField());
        assertNull(legacy.getOpenConditionValues());
        assertNull(legacy.getOpenConditionMessage());
    }
}
