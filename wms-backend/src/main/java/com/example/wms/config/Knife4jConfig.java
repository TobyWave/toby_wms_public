package com.example.wms.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityScheme.Type;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("智能仓储管理系统 API")
                        .version("1.0.0")
                        .description("智能仓储管理系统后端接口文档")
                        .contact(new Contact()
                                .name("开发团队")
                                .email("toby_duan@163.com")))
                .components(new Components()
                        .addSecuritySchemes("Bearer",
                                new SecurityScheme()
                                        .type(Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("请输入JWT Token，无需添加 Bearer 前缀")));
    }

    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("01-认证模块")
                .pathsToMatch("/api/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi systemApi() {
        return GroupedOpenApi.builder()
                .group("02-系统管理")
                .pathsToMatch("/api/sys/**")
                .build();
    }

    @Bean
    public GroupedOpenApi warehouseApi() {
        return GroupedOpenApi.builder()
                .group("03-仓储管理")
                .pathsToMatch("/api/warehouse/**")
                .build();
    }

    @Bean
    public GroupedOpenApi inventoryApi() {
        return GroupedOpenApi.builder()
                .group("04-库存管理")
                .pathsToMatch("/api/inventory/**")
                .build();
    }

    /**
     * 自定义 OpenAPI 配置，修复 Swagger 发送 bearer 请求头而不是 Authorization 的问题
     */
    @Bean
    public OpenApiCustomizer openApiCustomizer() {
        return openApi -> {
            openApi.getComponents().getSecuritySchemes().forEach((name, scheme) -> {
                if ("Bearer".equals(name)) {
                    // 使用 HTTP bearer 认证类型，确保 Swagger 发送 Authorization: Bearer <token>
                    scheme.setType(Type.HTTP);
                    scheme.setScheme("bearer");
                }
            });
        };
    }
}
