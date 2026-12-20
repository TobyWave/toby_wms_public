package com.example.wms.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestTraceFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var previous = MDC.getCopyOfContextMap();
        long start = System.nanoTime();
        try {
            String id = UUID.randomUUID().toString().replace("-", "");
            MDC.put("traceId", id);
            MDC.put("ip", request.getRemoteAddr());
            response.setHeader("X-Trace-Id", id);
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException ex) {
            log.error("请求处理异常", ex);
            throw ex;
        } finally {
            try {
                if (request.getRequestURI().startsWith("/api/")) {
                    log.info("{} {} status={} durationMs={}", request.getMethod(),
                            request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE),
                            response.getStatus(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
                }
            } finally {
                restore(previous);
            }
        }
    }

    public static Runnable decorate(Runnable work) {
        var captured = MDC.getCopyOfContextMap();
        return () -> {
            var previous = MDC.getCopyOfContextMap();
            try {
                restore(captured);
                work.run();
            } finally {
                restore(previous);
            }
        };
    }

    private static void restore(Map<String, String> context) {
        if (context == null) MDC.clear();
        else MDC.setContextMap(context);
    }
}
