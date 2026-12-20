package com.example.wms.modules.system.scheduler;

import com.example.wms.entity.SysScheduledTask;
import com.example.wms.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 动态任务调用器。只调用带白名单注解的 public 方法。
 */
@Slf4j
@Component
public class DynamicTaskInvoker implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 保存和执行共用的白名单校验。参数无法解析时直接失败，不降级成空参数。
     */
    public void validateInvocation(String beanName, String methodName, String methodParams) {
        if (beanName == null || beanName.isBlank() || methodName == null || methodName.isBlank()) {
            throw new BusinessException("任务Bean或方法不能为空");
        }
        Object bean = getRequiredBean(beanName);
        Class<?> targetClass = AopUtils.getTargetClass(bean);
        assertAllowedTarget(beanName, targetClass);
        Object[] args = parseMethodParameters(methodParams);
        Method method = resolvePublicMethod(targetClass, methodName, args);
        if (!Modifier.isPublic(method.getModifiers()) || !method.isAnnotationPresent(ScheduledTaskMethod.class)) {
            throw new BusinessException("任务方法未开放: " + beanName + "." + methodName);
        }
    }

    public Object invokeTask(SysScheduledTask task) throws Exception {
        try {
            validateInvocation(task.getBeanName(), task.getMethodName(), task.getMethodParams());
            Object bean = getRequiredBean(task.getBeanName());
            Object[] args = parseMethodParameters(task.getMethodParams());
            Method method = resolvePublicMethod(AopUtils.getTargetClass(bean), task.getMethodName(), args);
            log.info("执行定时任务: bean={}, method={}", task.getBeanName(), task.getMethodName());
            return method.invoke(bean, args);
        } catch (BusinessException e) {
            throw e;
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof BusinessException businessException) {
                throw businessException;
            }
            log.error("任务执行失败: {}", task.getTaskName(), e);
            throw e;
        } catch (BeansException e) {
            log.error("Bean查找失败: {}", task.getBeanName(), e);
            throw new BusinessException("任务Bean不存在: " + task.getBeanName());
        } catch (Exception e) {
            log.error("任务执行失败: {}", task.getTaskName(), e);
            throw e;
        }
    }

    private Object getRequiredBean(String beanName) {
        try {
            Object bean = applicationContext.getBean(beanName);
            if (bean == null) {
                throw new BusinessException("任务Bean不存在: " + beanName);
            }
            return bean;
        } catch (BusinessException e) {
            throw e;
        } catch (BeansException e) {
            throw new BusinessException("任务Bean不存在: " + beanName);
        }
    }

    private void assertAllowedTarget(String beanName, Class<?> targetClass) {
        String normalized = beanName.trim();
        if ("scheduledTaskService".equalsIgnoreCase(normalized)
                || "dynamicTaskInvoker".equalsIgnoreCase(normalized)
                || "ScheduledTaskService".equals(targetClass.getSimpleName())
                || DynamicTaskInvoker.class.isAssignableFrom(targetClass)) {
            throw new BusinessException("不允许调度该Bean: " + beanName);
        }
        if (targetClass.getSimpleName().endsWith("Controller")
                || targetClass.isAnnotationPresent(RestController.class)
                || targetClass.isAnnotationPresent(Controller.class)) {
            throw new BusinessException("不允许调度Controller: " + beanName);
        }
        if (!targetClass.isAnnotationPresent(ScheduledTaskBean.class)) {
            throw new BusinessException("任务Bean未标注允许调度: " + beanName);
        }
    }

    private Object[] parseMethodParameters(String methodParams) {
        if (methodParams == null || methodParams.trim().isEmpty()) {
            return new Object[0];
        }
        try {
            Object[] parsed = objectMapper.readValue(methodParams, Object[].class);
            if (parsed == null) {
                throw new BusinessException("方法参数解析失败");
            }
            return parsed;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("定时任务参数解析失败", e);
            throw new BusinessException("方法参数解析失败");
        }
    }

    private Method resolvePublicMethod(Class<?> type, String methodName, Object[] args) {
        if (args.length == 0) {
            try {
                return type.getMethod(methodName);
            } catch (NoSuchMethodException e) {
                throw new BusinessException("任务方法不存在或不可访问: " + type.getSimpleName() + "." + methodName);
            }
        }
        for (Method method : type.getMethods()) {
            if (!method.getName().equals(methodName) || !Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            if (method.getParameterCount() != args.length) {
                continue;
            }
            if (parametersMatch(method.getParameterTypes(), args)) {
                return method;
            }
        }
        throw new BusinessException("任务方法不存在或不可访问: " + type.getSimpleName() + "." + methodName);
    }

    private boolean parametersMatch(Class<?>[] types, Object[] args) {
        for (int i = 0; i < types.length; i++) {
            if (args[i] == null) {
                if (types[i].isPrimitive()) {
                    return false;
                }
                continue;
            }
            Class<?> expected = wrapper(types[i]);
            if (!expected.isAssignableFrom(args[i].getClass())) {
                return false;
            }
        }
        return true;
    }

    private Class<?> wrapper(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == boolean.class) return Boolean.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        return type;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
