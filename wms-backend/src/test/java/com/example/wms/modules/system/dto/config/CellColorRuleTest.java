package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CellColorRuleTest {
    @Test
    void preservesLegacyAndScopedRulesInNestedMenus() throws Exception {
        var mapper = new ObjectMapper();
        String column = """
                {"field":"status","colorRules":[
                  {"field":"status","operator":"eq","valueType":"literal","value":"1","color":"#C62828"},
                  {"field":"status","operator":"eq","valueType":"literal","value":"2","color":"#2259B0","scope":"row"},
                  {"field":"status","operator":"eq","valueType":"literal","value":"3","color":"#957000","scope":"column"}
                ]}
                """;
        String menu = """
                {"columnList":[%1$s],"detailTables":[{"columnList":[%1$s]}],
                 "buttonList":[{"pageConfig":{"columnList":[%1$s],"detailTables":[{"columnList":[%1$s]}]}}]}
                """.formatted(column);
        var config = mapper.readValue(menu, MenuConfigDO.class);
        assertEquals(mapper.readTree(menu), mapper.valueToTree(config));
    }
}
