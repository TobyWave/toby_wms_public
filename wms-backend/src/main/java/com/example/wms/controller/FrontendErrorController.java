package com.example.wms.controller;

import com.example.wms.common.Result;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j(topic = "wms.frontend")
@RestController
public class FrontendErrorController {
    private static final int MAX_BYTES = 16 * 1024;
    private static final Pattern FRAME = Pattern.compile("[\\w.-]{1,120}\\.(?:js|css|ts|vue)(?::\\d{1,9}:\\d{1,9})?");
    private final Map<String, ArrayDeque<Long>> windows = new LinkedHashMap<>(128, .75f, true);
    private final ObjectReader reader;
    private final boolean enabled;

    public FrontendErrorController(ObjectMapper mapper, @Value("${wms.frontend-errors.enabled:true}") boolean enabled) {
        this.enabled = enabled;
        reader = mapper.readerFor(Report.class).with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    @PostMapping(value = "/api/log/frontend-error", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<Void> report(HttpServletRequest request, Principal principal) throws IOException {
        if (principal == null) return Result.error(401, "请先登录");
        if (!enabled) return Result.success();
        if (!allow(principal.getName() + "@" + request.getRemoteAddr(), System.currentTimeMillis())) {
            return Result.error(429, "上报过于频繁");
        }
        if (request.getContentLengthLong() > MAX_BYTES) return Result.error(413, "异常信息过长");
        byte[] body = request.getInputStream().readNBytes(MAX_BYTES + 1);
        if (body.length > MAX_BYTES) return Result.error(413, "异常信息过长");
        Report report;
        try {
            report = reader.readValue(body);
        } catch (IOException invalid) {
            return Result.error(400, "异常格式有误");
        }
        if (report == null || !report.valid()) return Result.error(400, "异常格式有误");
        log.error("source={} type={} reason={} page={} component={} build={} browser={} frames={}",
                report.source, report.type, report.reason, report.page, report.component,
                report.build, report.browser, report.frames);
        return Result.success();
    }

    // 每个账号和直连地址共用一分钟窗口，限制缓存总量。
    synchronized boolean allow(String key, long now) {
        var times = windows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        if (windows.size() > 4096) windows.remove(windows.keySet().iterator().next());
        while (!times.isEmpty() && now - times.peekFirst() >= 60_000) times.removeFirst();
        if (times.size() >= 10) return false;
        times.addLast(now);
        return true;
    }

    // 仅接受分类和源码定位信息，拒绝原始异常文本、URL、请求体和任意堆栈。
    record Report(String source, String type, String reason, String page, String component,
                  String build, String browser, java.util.List<String> frames) {
        boolean valid() {
            return source != null && source.matches("vue|runtime|promise|resource")
                    && type != null && type.matches("Error|TypeError|RangeError|ReferenceError|SyntaxError|URIError|ResourceError")
                    && reason != null && reason.matches("null-access|not-function|undefined-variable|stack-overflow|chunk-load|parse|resource|unknown")
                    && page != null && page.matches("/(?:[\\w-]{1,80}(?:/[\\w-]{1,80})?)?")
                    && component != null && component.matches("[\\w$-]{1,80}")
                    && build != null && build.matches("[\\w.-]{1,64}")
                    && browser != null && browser.matches("unknown|(?:Edg|Chrome|Firefox|Safari)/\\d{1,4}")
                    && frames != null && frames.size() <= 12
                    && frames.stream().allMatch(frame -> frame != null && FRAME.matcher(frame).matches());
        }
    }
}
