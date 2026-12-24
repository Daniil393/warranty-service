package com.warranty.support.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@AutoConfiguration
public class InternalApiConfiguration {
    @Bean
    Filter internalApiFilter(@Value("${spring.application.name:}") String application) {
        String token = System.getenv("WARRANTY_INTERNAL_TOKEN");
        boolean protectedService = !"api-gateway".equals(application) && token != null && !token.isBlank();
        return (request, response, chain) -> {
            if (protectedService) {
                String supplied = ((HttpServletRequest) request).getHeader("X-Internal-Token");
                if (supplied == null || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                        supplied.getBytes(StandardCharsets.UTF_8))) {
                    ((HttpServletResponse) response).setStatus(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
            }
            chain.doFilter(request, response);
        };
    }
}
