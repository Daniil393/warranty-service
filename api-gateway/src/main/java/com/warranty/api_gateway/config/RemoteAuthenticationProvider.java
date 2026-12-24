package com.warranty.api_gateway.config;

import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.UserService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class RemoteAuthenticationProvider implements AuthenticationProvider {
    private final UserService userService;

    public RemoteAuthenticationProvider(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        try {
            UserAccount account = userService.authenticate(authentication.getName(),
                    authentication.getCredentials().toString());
            return new UsernamePasswordAuthenticationToken(account.getUsername(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())));
        } catch (RestClientException exception) {
            throw new BadCredentialsException("Неверный логин или пароль", exception);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
