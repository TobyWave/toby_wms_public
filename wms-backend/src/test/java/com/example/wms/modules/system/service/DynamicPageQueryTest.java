package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DynamicPageQueryTest {

    @Test
    void defaultsToFiftyAndAllowsThousand() {
        assertArrayEquals(new int[]{1, 50}, DynamicPageQuery.normalizePage(null, null));
        assertArrayEquals(new int[]{2, 1000}, DynamicPageQuery.normalizePage(2, 1000));
    }

    @Test
    void rejectsPageSizeAboveThousand() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> DynamicPageQuery.normalizePage(1, 1001));
        assertEquals("每页条数不能超过1000", error.getMessage());
    }
}
