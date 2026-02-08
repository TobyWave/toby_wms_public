package com.example.wms.modules.system.scheduler;

import com.example.wms.entity.SysScheduledTask;
import com.example.wms.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 动态任务调用器
 * 通过反射动态调用 Spring Bean 中的方法
 */
@Slf4j
@Component
public class DynamicTaskInvoker implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 动态调用任务方法
     *
     * @param task 任务配置
     * @return 方法执行结果
     * @throws Exception 调用异常
     */
    public Object invokeTask(SysScheduledTask task) throws Exception {
        try {
            // 获取Bean
            Object bean = applicationContext.getBean(task.getBeanName());
            if (bean == null) {
                throw new BusinessException("任务Bean不存在: " + task.getBeanName());
            }

            // 获取方法参数类型和参数值
            Object[] args = parseMethodParameters(task.getMethodParams());
            Class<?>[] parameterTypes = getParameterTypes(args);

            // 获取方法
            Method method = findBestMatchMethod(bean.getClass(), task.getMethodName(), parameterTypes);
            if (method == null) {
                throw new BusinessException("任务方法不存在: " + task.getBeanName() + "." + task.getMethodName());
            }

            // 设置方法可访问（处理私有方法）
            method.setAccessible(true);

            // 调用方法
            log.debug("执行任务: bean={}, method={}", task.getBeanName(), task.getMethodName());
            return method.invoke(bean, args);

        } catch (BeansException e) {
            log.error("Bean查找失败: {}", task.getBeanName(), e);
            throw new BusinessException("任务Bean不存在: " + task.getBeanName());
        } catch (Exception e) {
            log.error("任务执行失败: {}", task.getTaskName(), e);
            throw e;
        }
    }

    /**
     * 解析方法参数
     *
     * @param methodParams JSON格式的参数字符串
     * @return 参数数组
     */
    private Object[] parseMethodParameters(String methodParams) {
        if (methodParams == null || methodParams.trim().isEmpty()) {
            return new Object[0];
        }

        try {
            return objectMapper.readValue(methodParams, Object[].class);
        } catch (Exception e) {
            log.error("参数解析失败: {}", methodParams, e);
            return new Object[0];
        }
    }

    /**
     * 获取参数类型数组
     *
     * @param args 参数值数组
     * @return 参数类型数组
     */
    private Class<?>[] getParameterTypes(Object[] args) {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            if (args[i] == null) {
                types[i] = Object.class;
            } else {
                types[i] = args[i].getClass();
            }
        }
        return types;
    }

    /**
     * 查找最佳匹配的方法
     * 支持参数类型兼容性检查（如 Integer 可以匹配 int）
     *
     * @param clazz          类
     * @param methodName     方法名
     * @param parameterTypes 参数类型
     * @return 匹配的方法
     */
    private Method findBestMatchMethod(Class<?> clazz, String methodName, Class<?>[] parameterTypes) {
        // 首先尝试精确匹配
        try {
            return clazz.getMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException e) {
            // 精确匹配失败，尝试模糊匹配
        }

        // 获取所有声明的方法
        Method[] methods = clazz.getDeclaredMethods();
        for (Method method : methods) {
            if (method.getName().equals(methodName)) {
                Class<?>[] methodParamTypes = method.getParameterTypes();
                if (methodParamTypes.length == parameterTypes.length) {
                    boolean match = true;
                    for (int i = 0; i < methodParamTypes.length; i++) {
                        if (!isTypeCompatible(parameterTypes[i], methodParamTypes[i])) {
                            match = false;
                            break;
                        }
                    }
                    if (match) {
                        return method;
                    }
                }
            }
        }

        return null;
    }

    /**
     * 检查类型是否兼容
     *
     * @param actualType   实际类型
     * @param expectedType 期望类型
     * @return 是否兼容
     */
    private boolean isTypeCompatible(Class<?> actualType, Class<?> expectedType) {
        if (actualType == null) {
            return true;
        }

        // 精确匹配
        if (expectedType.isAssignableFrom(actualType)) {
            return true;
        }

        // 基本类型和包装类型兼容
        if (expectedType.isPrimitive() || actualType.isPrimitive()) {
            Class<?> unboxedExpected = primitiveToWrapper(expectedType);
            Class<?> unboxedActual = primitiveToWrapper(actualType);
            return unboxedExpected.isAssignableFrom(unboxedActual);
        }

        return false;
    }

    /**
     * 将基本类型转换为包装类型
     *
     * @param type 类型
     * @return 包装类型
     */
    private Class<?> primitiveToWrapper(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == boolean.class) return Boolean.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        if (type == short.class) return Short.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        return type;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
