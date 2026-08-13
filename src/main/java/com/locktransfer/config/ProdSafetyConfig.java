package com.locktransfer.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

@Slf4j
@Configuration
@Profile("prod")
public class ProdSafetyConfig {

    @Bean
    public ApplicationRunner prodSafetyChecker(
            @Value("${app.security.api-token:}") String apiToken,
            @Value("${spring.datasource.username:}") String jdbcUser) {
        return args -> {
            if (!StringUtils.hasText(apiToken)) {
                throw new IllegalStateException("prod profile requires APP_API_TOKEN");
            }
            if ("root".equalsIgnoreCase(jdbcUser)) {
                log.warn("prod is using MySQL root account; switch to a least-privilege user");
            }
        };
    }
}
