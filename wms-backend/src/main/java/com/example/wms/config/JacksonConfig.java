package com.example.wms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * Jackson 配置类
 * 主要解决雪花算法生成的 Long 类型 ID 在前端 JavaScript 中精度丢失问题
 * 将所有 Long 类型序列化为字符串返回
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper objectMapper = builder.createXmlMapper(false).build();

        // 创建自定义模块
        SimpleModule module = new SimpleModule();
        // 将 Long 类型序列化为字符串
        module.addSerializer(Long.class, ToStringSerializer.instance);
        // 将 long 基本类型序列化为字符串
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);

        // 注册模块
        objectMapper.registerModule(module);

        return objectMapper;
    }
}
