package com.fixmyway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import lombok.Data;

@Configuration
@ConfigurationProperties(prefix = "app")
@Data
public class AppProperties {

    private String uploadDir = "uploads";
    private Jwt jwt = new Jwt();

    @Data
    public static class Jwt {
        private String secret;
        private long expirationMs = 86400000;
    }
}

