package com.warranty.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RemoteAuthenticationProvider authenticationProvider,
                                     com.warranty.api_gateway.service.UserService users) throws Exception {
        http.authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/fonts/**", "/login", "/register",
                                "/track/**", "/api/public/**", "/error").permitAll()
                        .requestMatchers("/reports/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/audit/**", "/notification-templates/**", "/rules/**", "/issue-types/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true)
                        .failureUrl("/login?error").permitAll())
                .rememberMe(remember -> remember.tokenValiditySeconds(7 * 86400).userDetailsService(username -> {
                    var account = users.getByUsername(username);
                    return org.springframework.security.core.userdetails.User.withUsername(account.getUsername())
                            .password(account.getId() + "/" + account.getRole() + "/" + account.getSessionVersion())
                            .disabled(!account.isEnabled()).roles(account.getRole().name()).build();
                }))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .sessionManagement(session -> session.sessionFixation(fixation -> fixation.migrateSession()));
        return http.build();
    }
}
