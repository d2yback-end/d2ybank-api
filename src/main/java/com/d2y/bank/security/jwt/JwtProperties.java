package com.d2y.bank.security.jwt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {

    private String secretKey;
    private int accessTokenExpiryMinutes = 15;
    private int refreshTokenExpiryDays = 7;
    private String issuer = "d2ybank";
}
