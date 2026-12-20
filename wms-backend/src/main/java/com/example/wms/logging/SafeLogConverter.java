package com.example.wms.logging;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxy;

import java.sql.SQLException;
import java.util.regex.Pattern;

public class SafeLogConverter extends ClassicConverter {
    private static final java.util.Set<String> FIELDS = java.util.Set.of(
            "traceId", "route", "userId", "username", "ip", "menuId", "menuCode", "detail", "button", "taskId");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)(authorization|bearer\\s+|password|passwd|pwd|secret|token|fingerprint|card[_-]?no|卡号|指纹|密码)[\"'\\s:=]*.*|eyJ[\\w-]+\\.[\\w-]+\\.[\\w-]+");

    @Override
    public String convert(ILoggingEvent event) {
        StringBuilder out = new StringBuilder();
        event.getMDCPropertyMap().forEach((key, value) -> {
            if (FIELDS.contains(key)) {
                String field = String.valueOf(value);
                out.append(key).append('=').append(clean(field.substring(0, Math.min(128, field.length())))).append(' ');
            }
        });
        out.append(clean(String.valueOf(event.getFormattedMessage())));
        // JDBC、JSON 和认证异常的原始消息可能包含整条 SQL、请求体或凭据。
        for (IThrowableProxy error = event.getThrowableProxy(); error != null; error = error.getCause()) {
            out.append("\n").append(error.getClassName());
            if (error instanceof ThrowableProxy proxy && proxy.getThrowable() instanceof SQLException sql) {
                out.append(" SQLState=").append(sql.getSQLState()).append(" code=").append(sql.getErrorCode());
            }
            if (error.getStackTraceElementProxyArray() != null) {
                for (var frame : error.getStackTraceElementProxyArray()) out.append("\n\t").append(frame);
            }
        }
        return out.toString();
    }

    private static String clean(String text) {
        return SECRET.matcher(text.replace('\r', ' ').replace('\n', ' ')).replaceAll("[REDACTED]");
    }
}
