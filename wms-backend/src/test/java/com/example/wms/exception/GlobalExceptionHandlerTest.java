package com.example.wms.exception;

import com.example.wms.common.Result;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTest {

    @Test
    void objectErrorDoesNotClassCast() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "orderForm");
        binding.addError(new ObjectError("orderForm", "类级错误"));
        binding.addError(new FieldError("orderForm", "name", "不能为空"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("objectErrorDoesNotClassCast"),
                binding);

        Result<Map<String, String>> result = new GlobalExceptionHandler().handleValidationException(exception);
        assertEquals(400, result.getCode());
        assertEquals("类级错误", result.getData().get("orderForm"));
        assertEquals("不能为空", result.getData().get("name"));
        assertFalse(result.getData().isEmpty());
    }

    @Test
    void accessDeniedReturns403() throws Exception {
        ResponseStatus status = AnnotatedElementUtils.findMergedAnnotation(
                GlobalExceptionHandler.class.getMethod("handleAccessDenied", AccessDeniedException.class),
                ResponseStatus.class);
        assertEquals(HttpStatus.FORBIDDEN, status.code());

        Result<Void> body = new GlobalExceptionHandler().handleAccessDenied(new AccessDeniedException("denied"));
        assertEquals(403, body.getCode());
        assertEquals("没有权限", body.getMessage());

        standaloneSetup(new DeniedController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @RestController
    static class DeniedController {
        @GetMapping("/denied")
        public void denied() {
            throw new AccessDeniedException("denied");
        }
    }
}
