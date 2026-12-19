package org.example.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档（SpringDoc / Swagger UI）
 *
 * 打开地址：http://localhost:8080/restCase2/swagger-ui/index.html
 * OpenAPI JSON：http://localhost:8080/restCase2/v3/api-docs
 *
 * 除了注册/登录，其他接口都需要 Authorization: Bearer <token>，
 * 在页面右上角 Authorize 里填 token 就能直接调试。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI merchantOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("外卖点单系统 API")
                        .version("v1")
                        .description("Vue 3 + Spring Boot 3 前后端分离课程作业。"
                                + "认证：JWT；权限：RBAC（角色-权限存数据库）。"
                                + "除 /auth/register、/auth/login 外都需要 Bearer token。")
                        .contact(new Contact().name("课程作业")));
    }
}
