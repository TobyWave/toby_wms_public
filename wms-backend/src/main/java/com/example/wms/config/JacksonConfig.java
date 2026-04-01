package com.example.wms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Jackson 配置类
 * 主要解决雪花算法生成的 Long 类型 ID 在前端 JavaScript 中精度丢失问题
 * 将所有 Long 类型序列化为字符串返回
 */
@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();

        // 注册 JavaTimeModule 以支持 Java 8 日期时间类型（LocalDateTime, LocalDate等）
        objectMapper.registerModule(new JavaTimeModule());

        // 创建自定义模块
        SimpleModule module = new SimpleModule();
        // 将 Long 类型序列化为字符串
        module.addSerializer(Long.class, ToStringSerializer.instance);
        // 将 long 基本类型序列化为字符串
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);

        // 注册模块
        objectMapper.registerModule(module);

        // 配置压缩输出（不缩进），节省存储空间
        objectMapper.disable(SerializationFeature.INDENT_OUTPUT);

        // 确保不使用漂亮的打印
        objectMapper.configure(SerializationFeature.INDENT_OUTPUT, false);

        // 配置日期格式
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return objectMapper;
    }
}
