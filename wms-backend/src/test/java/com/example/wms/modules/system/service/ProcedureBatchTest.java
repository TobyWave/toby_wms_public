package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ProcedureParamConfigDO;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProcedureBatchTest {
    @Test
    void validatesBeforeCallingAndBindsEachId() {
        var executor = mock(ProcedureExecutor.class, CALLS_REAL_METHODS);
        var p = new ProcedureParamConfigDO();
        p.setType("IN");
        p.setValue("#{task}");
        var args = List.of(p);
        List<String> calls = new ArrayList<>();
        doAnswer(invocation -> {
            Map<String,Object> context = invocation.getArgument(3);
            calls.add(context.get("task").toString());
            return null;
        }).when(executor).executeProcedure(eq("demo"), eq(args), isNull(), anyMap(), eq("outParams"), eq(1L));
        assertThrows(BusinessException.class, () -> executor.executeBatch("demo",args,
                Map.of("ids",List.of("A","A")),"task","outParams",1L));
        assertTrue(calls.isEmpty());
        executor.executeBatch("demo",args,Map.of("ids",List.of("A","B"),"task","C"),"task","outParams",1L);
        assertEquals(List.of("A","B"),calls);
    }
}
