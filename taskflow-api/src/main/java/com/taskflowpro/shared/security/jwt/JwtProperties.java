package com.taskflowpro.shared.security.jwt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    private String privateKeyPath;
    private String publicKeyPath;
    private int accessTokenExpiryMinutes = 15;
    private int refreshTokenExpiryDays = 7;
    private String issuer = "taskflow-pro";
    private String audience = "taskflow-pro-api";
}
