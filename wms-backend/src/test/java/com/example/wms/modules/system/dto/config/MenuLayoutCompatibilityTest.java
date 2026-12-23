package com.example.wms.modules.system.dto.config;

import com.example.wms.config.JacksonConfig;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MenuLayoutCompatibilityTest {
    private final com.fasterxml.jackson.databind.ObjectMapper mapper = new JacksonConfig().objectMapper();

    @Test
    void menuConfigWorksBeforeAndAfterOptionalAssistantMigration() throws Exception {
        var original = mapper.readValue("{\"defaultPageSize\":50}", MenuConfigDO.class);
        assertNull(original.getLayout());
        var migrated = mapper.readValue("""
                {"defaultPageSize":50,"layout":{"futurePanel":{},"assistant":{
                  "enabled":true,"fields":["review_status"],"futureOption":1}}}
                """, MenuConfigDO.class);
        assertEquals(original.getDefaultPageSize(), migrated.getDefaultPageSize());
        assertTrue(migrated.getLayout().getAssistant().getEnabled());
        assertEquals("review_status", migrated.getLayout().getAssistant().getFields().get(0));
        assertThrows(UnrecognizedPropertyException.class,
                () -> mapper.readValue("{\"unknownRoot\":true}", MenuConfigDO.class));
    }
}
