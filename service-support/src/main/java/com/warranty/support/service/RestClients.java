package com.warranty.support.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class RestClients {
    private RestClients() {
    }

    public static RestClient create(String baseUrl) {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Integer.getInteger("warranty.http.connect-ms", 2000));
        factory.setReadTimeout(Integer.getInteger("warranty.http.read-ms", 10000));
        return RestClient.builder().requestFactory(factory).baseUrl(baseUrl).requestInterceptor((request, body, execution) -> {
            String token = System.getenv("WARRANTY_INTERNAL_TOKEN");
            if (token != null && !token.isBlank()) request.getHeaders().set("X-Internal-Token", token);
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && !(authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
                request.getHeaders().set("X-User", authentication.getName());
                authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                        .filter(value -> value.startsWith("ROLE_")).findFirst()
                        .ifPresent(value -> request.getHeaders().set("X-User-Role", value.substring(5)));
            } else if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                HttpServletRequest incoming = attributes.getRequest();
                copyHeader(incoming, request, "X-User");
                copyHeader(incoming, request, "X-User-Role");
            }
            return execution.execute(request, body);
        }).build();
    }

    private static void copyHeader(HttpServletRequest incoming, org.springframework.http.HttpRequest outgoing, String name) {
        String value = incoming.getHeader(name);
        if (value != null && !value.isBlank()) outgoing.getHeaders().set(name, value);
    }
}
