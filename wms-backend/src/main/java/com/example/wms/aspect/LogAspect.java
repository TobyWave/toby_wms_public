package com.example.wms.aspect;

import com.example.wms.annotation.Log;
import com.example.wms.entity.SysOperLog;
import com.example.wms.modules.system.service.OperLogService;
import com.example.wms.security.LoginUser;
import com.example.wms.utils.IpUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Collection;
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

    @Autowired
    private OperLogService operLogService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 排除敏感字段
     */
    private static final String[] SENSITIVE_FIELDS = {"password", "oldPassword", "newPassword", "secret"};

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
    public void doAfterThrowing(JoinPoint joinPoint, Log controllerLog, Exception e) {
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
    protected void handleLog(final JoinPoint joinPoint, Log controllerLog, final Exception e, Object jsonResult) {
        try {
            // 获得注解
            if (controllerLog == null) {
                return;
            }

            // 获取request
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();

            // 设置日志信息
            SysOperLog operLog = new SysOperLog();
            operLog.setStatus(e == null ? 1 : 0);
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
            String ip = IpUtils.getIpAddr(request);
            operLog.setOperIp(ip);
            operLog.setOperLocation(IpUtils.getRealAddressByIP(ip));

            // 设置请求信息
            operLog.setRequestMethod(request.getMethod());
            operLog.setOperUrl(request.getRequestURI());
            operLog.setModule(controllerLog.module());
            operLog.setBusinessType(controllerLog.businessType().name());
            operLog.setMethod(joinPoint.getSignature().toString());

            // 处理请求参数
            if (controllerLog.isSaveRequestData()) {
                setRequestValue(joinPoint, operLog);
            }

            // 处理响应参数
            if (controllerLog.isSaveResponseData() && jsonResult != null) {
                operLog.setJsonResult(toJsonString(jsonResult));
            }

            // 设置错误信息
            if (e != null) {
                operLog.setErrorMsg(substring(e.getMessage(), 0, 2000));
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
        }
    }

    /**
     * 设置请求参数
     *
     * @param operLog 操作日志
     * @param joinPoint 切点
     */
    private void setRequestValue(JoinPoint joinPoint, SysOperLog operLog) {
        try {
            String requestMethod = operLog.getRequestMethod();
            if ("PUT".equals(requestMethod) || "POST".equals(requestMethod)) {
                String params = argsArrayToString(joinPoint.getArgs());
                operLog.setOperParam(substring(params, 0, 2000));
            } else {
                String params = getQueryString();
                operLog.setOperParam(substring(params, 0, 2000));
            }
        } catch (Exception e) {
            log.error("获取请求参数失败", e);
        }
    }

    /**
     * 获取查询字符串
     */
    private String getQueryString() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            return request.getQueryString();
        }
        return null;
    }

    /**
     * 参数拼装
     */
    private String argsArrayToString(Object[] paramsArray) {
        StringBuilder params = new StringBuilder();
        if (paramsArray != null && paramsArray.length > 0) {
            for (Object o : paramsArray) {
                if (o != null && !isFilterObject(o)) {
                    try {
                        String jsonObj = toJsonString(o);
                        params.append(jsonObj).append(" ");
                    } catch (Exception e) {
                        // ignore
                    }
                }
            }
        }
        return params.toString().trim();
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
                || o instanceof MultipartFile;
    }

    /**
     * 对象转JSON字符串
     */
    private String toJsonString(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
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
