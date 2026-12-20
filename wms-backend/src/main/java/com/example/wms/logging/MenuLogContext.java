package com.example.wms.logging;

import com.example.wms.modules.system.dto.DataExportRequest;
import com.example.wms.modules.system.dto.LargeDataExportRequest;
import com.example.wms.modules.system.dto.TreeDataRequest;
import com.example.wms.modules.system.dto.DocumentSaveRequest;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.modules.system.dto.MenuIdRequest;
import com.example.wms.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import java.lang.reflect.Type;
import java.util.List;

@ControllerAdvice
public class MenuLogContext extends RequestBodyAdviceAdapter implements WebMvcConfigurer, HandlerInterceptor {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser user) {
            MDC.put("userId", String.valueOf(user.getUserId()));
            MDC.put("username", user.getUsername());
        }
        MDC.put("route", request.getMethod() + " " + request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        return true;
    }

    @Override
    public boolean supports(MethodParameter parameter, Type type, Class<? extends HttpMessageConverter<?>> converter) {
        return true;
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage input, MethodParameter parameter,
                                Type type, Class<? extends HttpMessageConverter<?>> converter) {
        Object first = body instanceof List<?> rows && !rows.isEmpty() ? rows.getFirst() : body;
        if (first instanceof DynamicQueryRequest query) {
            put("menuId", query.getMenuId());
            put("button", query.getButtonCode());
            put("detail", query.getDetailTableIndex());
        } else if (first instanceof DataExportRequest export) {
            put("menuId", export.getMenuId());
            put("button", export.getButtonCode());
        } else if (first instanceof LargeDataExportRequest export) {
            put("menuId", export.getMenuId());
            put("button", export.getButtonCode());
        } else if (first instanceof TreeDataRequest tree) {
            put("menuId", tree.getMenuId());
        } else if (first instanceof MenuIdRequest menu) {
            put("menuId", menu.getMenuId());
        } else if (first instanceof DocumentSaveRequest document) {
            put("menuId", document.menuId());
            if (document.header() != null) put("button", document.header().buttonCode());
        }
        return body;
    }

    private void put(String key, Object value) {
        if (value != null) MDC.put(key, value.toString());
    }
}
