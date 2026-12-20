package com.example.wms.aspect;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.annotation.Log;
import com.example.wms.common.Result;
import com.example.wms.entity.SysOperLog;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.modules.system.service.OperLogService;
import com.example.wms.security.LoginUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 操作日志记录切面
 *
 * 通过AOP拦截带有@Log注解的方法，记录操作日志
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Aspect
@Component
public class LogAspect {

    private static final Logger log = LoggerFactory.getLogger(LogAspect.class);
    private static final int MAX_PARAM_LENGTH = 2000;
    private static final int MAX_RESULT_LENGTH = 4000;
    private static final ObjectMapper FALLBACK_MAPPER = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private OperLogService operLogService;

    @Autowired
    private ObjectMapper objectMapper;

    private ObjectMapper mapper() {
        return objectMapper != null ? objectMapper : FALLBACK_MAPPER;
    }

    @Autowired
    private IpLocationService locations;

    @Autowired
    private org.springframework.beans.factory.ObjectProvider<com.example.wms.modules.system.service.LowCodeAccessService> access;

    // 无 @Log 的内部 API 也可由菜单按钮发起。普通请求直接放行。
    @org.aspectj.lang.annotation.Around("within(com.example.wms..*) && @within(org.springframework.web.bind.annotation.RestController) && !@annotation(com.example.wms.annotation.Log)")
    public Object apiButton(org.aspectj.lang.ProceedingJoinPoint point) throws Throwable {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)
                || attributes.getRequest().getHeader("X-Wms-Button") == null || OperationAudit.current() != null) {
            return point.proceed();
        }
        doBefore(point, null);
        try {
            Object result = point.proceed();
            handleLog(point, null, null, result);
            return result;
        } catch (Throwable error) {
            handleLog(point, null, error, null);
            throw error;
        }
    }

    private boolean apiContext(HttpServletRequest request) {
        String header = request.getHeader("X-Wms-Button");
        if (header == null || header.length() > 2048) return false;
        try {
            var context = mapper().readValue(java.net.URLDecoder.decode(header, java.nio.charset.StandardCharsets.UTF_8),
                    com.example.wms.modules.system.dto.ButtonEventRequest.class);
            var service = access.getObject();
            var menu = service.requireMenu(context.menuId());
            var button = service.requireButton(menu, context.buttonCode(), context.parentButtonCode(), context.detailTableIndex());
            if (!"api".equalsIgnoreCase(button.getButtonConfigType())) return false;
            var url = java.net.URI.create(button.getApiUrl());
            String method = org.springframework.util.StringUtils.hasText(button.getApiMethod()) ? button.getApiMethod() : "POST";
            if (url.isAbsolute() || url.getAuthority() != null || !method.equalsIgnoreCase(request.getMethod())
                    || !request.getRequestURI().equals(request.getContextPath() + "/api/" + url.getPath().replaceFirst("^/", ""))) return false;
            OperationAudit.recordButton(menu.getPageName(), button, "custom");
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 使用ThreadLocal记录每个线程的开始时间
     */
    private static final ThreadLocal<Long> START_TIME_THREAD_LOCAL = new ThreadLocal<>();

    /**
     * 前置通知：记录方法开始时间
     *
     * @param joinPoint 切点
     * @param controllerLog 日志注解
     */
    @Before("@annotation(controllerLog)")
    public void doBefore(JoinPoint joinPoint, Log controllerLog) {
        OperationAudit.begin();
        START_TIME_THREAD_LOCAL.set(System.currentTimeMillis());
    }

    /**
     * 处理完请求后执行
     *
     * @param joinPoint 切点
     * @param controllerLog 日志注解
     * @param jsonResult JSON结果
     */
    @AfterReturning(pointcut = "@annotation(controllerLog)", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, Log controllerLog, Object jsonResult) {
        handleLog(joinPoint, controllerLog, null, jsonResult);
    }

    /**
     * 拦截异常操作
     *
     * @param joinPoint 切点
     * @param controllerLog 日志注解
     * @param e 异常
     */
    @AfterThrowing(value = "@annotation(controllerLog)", throwing = "e")
    public void doAfterThrowing(JoinPoint joinPoint, Log controllerLog, Throwable e) {
        handleLog(joinPoint, controllerLog, e, null);
    }

    /**
     * 记录日志（同步方式）
     *
     * @param joinPoint 切点
     * @param controllerLog 日志注解
     * @param e 异常
     * @param jsonResult JSON结果
     */
    protected void handleLog(final JoinPoint joinPoint, Log controllerLog, final Throwable e, Object jsonResult) {
        try {
            // 获得注解
            if (joinPoint.getArgs().length > 0 && joinPoint.getArgs()[0] instanceof
                    com.example.wms.modules.system.dto.DynamicQueryRequest query
                    && !org.springframework.util.StringUtils.hasText(query.getButtonCode())) return;


            // 获取request
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();

            boolean api = apiContext(request);
            if (controllerLog == null && !api) return;

            // 设置日志信息
            SysOperLog operLog = new SysOperLog();
            boolean failed = jsonResult instanceof com.example.wms.common.Result<?> result
                    && !Integer.valueOf(200).equals(result.getCode());
            operLog.setStatus(e == null && !failed ? 1 : 0);
            if (failed) operLog.setErrorMsg("业务处理失败");
            operLog.setOperTime(LocalDateTime.now());

            // 设置当前登录用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && authentication.getPrincipal() instanceof LoginUser) {
                LoginUser loginUser = (LoginUser) authentication.getPrincipal();
                operLog.setOperUserId(loginUser.getUserId());
                operLog.setOperUsername(loginUser.getUsername());
            }

            // 设置IP地址和地点
            String ip = locations.clientIp(request);
            operLog.setOperIp(substring(ip, 0, 50));
            operLog.setOperLocation(substring(locations.resolve(ip), 0, 200));

            // 设置请求信息
            operLog.setRequestMethod(request.getMethod());
            operLog.setOperUrl(request.getRequestURI());
            if (controllerLog != null) {
                operLog.setModule(controllerLog.module());
                operLog.setOperationName(controllerLog.description());
                operLog.setBusinessType(controllerLog.businessType().name());
            }

            OperationAudit audit = OperationAudit.current();
            boolean saveRequest = controllerLog != null ? controllerLog.isSaveRequestData() : api;
            boolean saveResponse = controllerLog != null ? controllerLog.isSaveResponseData() : api;

            // 处理请求参数
            if (saveRequest) {
                setRequestValue(joinPoint, operLog, audit, controllerLog == null && api);
            }

            // 处理响应参数
            if (saveResponse && jsonResult != null) {
                operLog.setJsonResult(formatResponseJson(jsonResult, audit));
            }

            audit.apply(operLog);
            operLog.setModule(substring(operLog.getModule(), 0, 255));
            operLog.setMethod(substring(joinPoint.getSignature().toString(), 0, 200));

            // 设置错误信息
            if (e != null) {
                operLog.setErrorMsg(e.getClass().getSimpleName());
            }

            // 计算耗时（毫秒）
            Long startTime = START_TIME_THREAD_LOCAL.get();
            if (startTime != null) {
                operLog.setCostTime(System.currentTimeMillis() - startTime);
            } else {
                operLog.setCostTime(0L);
            }

            // 保存日志（异步）
            operLogService.saveAsync(operLog);

        } catch (Exception exp) {
            log.error("操作日志记录异常", exp);
        } finally {
            // 清理ThreadLocal，防止内存泄漏
            START_TIME_THREAD_LOCAL.remove();
            OperationAudit.clear();
        }
    }

    /**
     * 设置请求参数
     *
     * @param operLog 操作日志
     * @param joinPoint 切点
     */
    private void setRequestValue(JoinPoint joinPoint, SysOperLog operLog, OperationAudit audit, boolean fallbackOnEmpty) {
        try {
            String requestMethod = operLog.getRequestMethod();
            if ("PUT".equals(requestMethod) || "POST".equals(requestMethod)) {
                String params = argsArrayToJson(joinPoint.getArgs(), audit);
                if (params == null) {
                    String queryParams = getQueryString(audit, true);
                    if (queryParams != null) {
                        operLog.setOperParam(queryParams);
                    } else if (!fallbackOnEmpty) {
                        operLog.setOperParam("");
                    }
                } else {
                    operLog.setOperParam(params);
                }
            } else {
                String params = getQueryString(audit, fallbackOnEmpty);
                if (params != null) {
                    operLog.setOperParam(params);
                }
            }
        } catch (Exception e) {
            log.error("获取请求参数失败", e);
        }
    }

    /**
     * 获取查询字符串
     */
    private String getQueryString(OperationAudit audit, boolean nullWhenEmpty) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            Map<String, String[]> parameterMap = request.getParameterMap();
            if (nullWhenEmpty && (parameterMap == null || parameterMap.isEmpty())) {
                return null;
            }
            return toJsonString(parameterMap, audit, MAX_PARAM_LENGTH);
        }
        return null;
    }

    /**
     * 参数拼装为合法 JSON
     */
    private String argsArrayToJson(Object[] paramsArray, OperationAudit audit) {
        if (paramsArray == null || paramsArray.length == 0) {
            return null;
        }
        List<JsonNode> nodes = new ArrayList<>();
        for (Object o : paramsArray) {
            if (o != null && !isFilterObject(o)) {
                try {
                    nodes.add(toRequestNode(o, audit));
                } catch (Exception e) {
                    // ignore unserializable argument
                }
            }
        }
        if (nodes.isEmpty()) {
            return null;
        }
        JsonNode root;
        if (nodes.size() == 1) {
            root = nodes.get(0);
        } else {
            ArrayNode array = mapper().createArrayNode();
            nodes.forEach(array::add);
            root = array;
        }
        return writeBoundedJson(root, MAX_PARAM_LENGTH);
    }

    private JsonNode toRequestNode(Object obj, OperationAudit audit) {
        if (obj instanceof DynamicQueryRequest) {
            JsonNode node = mapper().valueToTree(obj);
            pruneDynamicRequestNode(node);
            redact(node, audit);
            return node;
        }
        if (obj instanceof Collection<?> collection) {
            ArrayNode array = mapper().createArrayNode();
            for (Object item : collection) {
                array.add(toRequestNode(item, audit));
            }
            return array;
        }
        JsonNode node = mapper().valueToTree(obj);
        redact(node, audit);
        return node;
    }

    private void pruneDynamicRequestNode(JsonNode node) {
        if (!(node instanceof ObjectNode object)) {
            return;
        }
        object.remove("pageColumnConfig");
        object.remove("i18nConfig");
        Iterator<Map.Entry<String, JsonNode>> it = object.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> entry = it.next();
            if (entry.getValue() == null || entry.getValue().isNull()) {
                it.remove();
            }
        }
        JsonNode params = object.get("params");
        if (params instanceof ObjectNode paramsObj) {
            paramsObj.remove("_pageColumnConfig");
        }
    }

    private String formatResponseJson(Object jsonResult, OperationAudit audit) {
        if (jsonResult instanceof Result<?> res && res.getData() instanceof IPage<?> page) {
            try {
                ObjectNode root = mapper().createObjectNode();
                if (res.getCode() != null) {
                    root.put("code", res.getCode());
                } else {
                    root.putNull("code");
                }
                if (res.getMessage() != null) {
                    root.put("message", res.getMessage());
                } else {
                    root.putNull("message");
                }
                ObjectNode data = mapper().createObjectNode();
                data.put("total", page.getTotal());
                data.put("size", page.getSize());
                data.put("current", page.getCurrent());
                data.put("pages", page.getPages());
                if (audit != null && audit.affectedCount() > 0) {
                    data.put("affectedRows", audit.affectedCount());
                }
                List<?> records = page.getRecords();
                JsonNode recordsNode = mapper().valueToTree(records != null ? records : List.of());
                redact(recordsNode, audit);
                data.set("records", recordsNode);
                root.set("data", data);

                String serialized = mapper().writeValueAsString(root);
                if (serialized.length() <= MAX_RESULT_LENGTH) {
                    return serialized;
                }
                data.remove("records");
                data.put("recordCount", records != null ? records.size() : 0);
                data.put("truncated", true);
                return writeBoundedJson(root, MAX_RESULT_LENGTH);
            } catch (Exception e) {
                return "{\"error\":\"无法序列化\"}";
            }
        }
        return toJsonString(jsonResult, audit, MAX_RESULT_LENGTH);
    }

    /**
     * 判断是否需要过滤的对象
     */
    public boolean isFilterObject(final Object o) {
        Class<?> clazz = o.getClass();
        if (clazz.isArray()) {
            return clazz.getComponentType().isAssignableFrom(HttpServletRequest.class);
        } else if (Collection.class.isAssignableFrom(clazz)) {
            Collection collection = (Collection) o;
            for (Object value : collection) {
                if (value instanceof HttpServletRequest) {
                    return true;
                }
            }
        } else if (Map.class.isAssignableFrom(clazz)) {
            Map map = (Map) o;
            for (Object value : map.entrySet()) {
                Map.Entry entry = (Map.Entry) value;
                Object val = entry.getValue();
                if (val instanceof HttpServletRequest || val instanceof HttpServletResponse) {
                    return true;
                }
            }
        }
        return o instanceof HttpServletRequest
                || o instanceof HttpServletResponse
                || o instanceof MultipartFile
                || o instanceof Principal
                || o instanceof BindingResult;
    }

    /**
     * 对象转JSON字符串
     */
    private void redact(JsonNode node, OperationAudit audit) {
        if (node instanceof ObjectNode object) {
            List<String> keys = new ArrayList<>();
            object.fieldNames().forEachRemaining(keys::add);
            for (String key : keys) {
                if ("pageColumnConfig".equalsIgnoreCase(key)
                        || "i18nConfig".equalsIgnoreCase(key)
                        || "_pageColumnConfig".equalsIgnoreCase(key)) {
                    object.remove(key);
                } else if (OperationAudit.sensitive(key)
                        || key.matches("(?i)config_?(value|json)|sql_?text|methodParams")
                        || (audit != null && audit.isExcluded(key))) {
                    object.put(key, "***");
                } else {
                    redact(object.get(key), audit);
                }
            }
        } else if (node != null && node.isArray()) {
            node.forEach(child -> redact(child, audit));
        }
    }

    private String toJsonString(Object obj, OperationAudit audit, int maxLength) {
        try {
            JsonNode tree = mapper().valueToTree(obj);
            redact(tree, audit);
            return writeBoundedJson(tree, maxLength);
        } catch (Exception e) {
            return "{\"error\":\"无法序列化\"}";
        }
    }

    private String writeBoundedJson(JsonNode tree, int maxLength) {
        try {
            String json = mapper().writeValueAsString(tree);
            if (json.length() <= maxLength) {
                return json;
            }
            shortenLongStrings(tree, 200);
            json = mapper().writeValueAsString(tree);
            if (json.length() <= maxLength) {
                return json;
            }
            if (tree instanceof ArrayNode array) {
                ObjectNode wrapper = mapper().createObjectNode();
                wrapper.put("truncated", true);
                wrapper.put("totalCount", array.size());
                ArrayNode kept = mapper().createArrayNode();
                wrapper.set("items", kept);
                for (JsonNode item : array) {
                    kept.add(item);
                    String candidate = mapper().writeValueAsString(wrapper);
                    if (candidate.length() > maxLength) {
                        kept.remove(kept.size() - 1);
                        break;
                    }
                }
                String bounded = mapper().writeValueAsString(wrapper);
                if (bounded.length() <= maxLength) {
                    return bounded;
                }
            }
            ObjectNode fallback = mapper().createObjectNode();
            fallback.put("truncated", true);
            fallback.put("totalLength", json.length());
            int budget = Math.max(0, maxLength - mapper().writeValueAsString(fallback).length() - 20);
            String preview = json.length() > budget ? json.substring(0, budget) : json;
            while (preview.length() > 0) {
                fallback.put("preview", preview);
                String candidate = mapper().writeValueAsString(fallback);
                if (candidate.length() <= maxLength) {
                    return candidate;
                }
                preview = preview.substring(0, Math.max(0, preview.length() - 64));
            }
            fallback.remove("preview");
            return mapper().writeValueAsString(fallback);
        } catch (Exception e) {
            return "{\"error\":\"无法序列化\"}";
        }
    }

    private void shortenLongStrings(JsonNode node, int limit) {
        if (node instanceof ObjectNode object) {
            List<String> keys = new ArrayList<>();
            object.fieldNames().forEachRemaining(keys::add);
            for (String key : keys) {
                JsonNode val = object.get(key);
                if (val != null && val.isTextual()) {
                    String text = val.asText();
                    if (text.length() > limit) {
                        object.put(key, text.substring(0, limit) + "…");
                    }
                } else {
                    shortenLongStrings(val, limit);
                }
            }
        } else if (node instanceof ArrayNode array) {
            for (int i = 0; i < array.size(); i++) {
                JsonNode val = array.get(i);
                if (val != null && val.isTextual()) {
                    String text = val.asText();
                    if (text.length() > limit) {
                        array.set(i, mapper().getNodeFactory().textNode(text.substring(0, limit) + "…"));
                    }
                } else {
                    shortenLongStrings(val, limit);
                }
            }
        }
    }

    /**
     * 字符串截取
     */
    private String substring(String str, int start, int end) {
        if (str == null) {
            return null;
        }
        if (str.length() > end) {
            return str.substring(start, end);
        }
        return str;
    }
}
