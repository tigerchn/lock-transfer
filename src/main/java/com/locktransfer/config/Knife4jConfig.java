package com.locktransfer.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("账户转账服务 API")
                        .description("基于分布式锁注解 + MyBatis-Plus 的企业级转账示例")
                        .version("1.0.0")
                        .contact(new Contact().name("lock-transfer")));
    }

    @Bean
    public GroupedOpenApi accountApi() {
        return GroupedOpenApi.builder()
                .group("账户与转账")
                .packagesToScan("com.locktransfer.modules.account.controller")
                .build();
    }
}
