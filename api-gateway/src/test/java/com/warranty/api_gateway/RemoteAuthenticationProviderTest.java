package com.warranty.api_gateway;

import com.warranty.api_gateway.config.RemoteAuthenticationProvider;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.client.RestClientException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RemoteAuthenticationProviderTest {
    @Test
    void delegatesAuthenticationToCustomerService() {
        UserService users = mock(UserService.class);
        UserAccount account = new UserAccount("client", null, "Иван Петров", Role.CUSTOMER);
        when(users.authenticate("client", "password25")).thenReturn(account);
        RemoteAuthenticationProvider provider = new RemoteAuthenticationProvider(users);

        Authentication result = provider.authenticate(new UsernamePasswordAuthenticationToken("client", "password25"));

        assertThat(result.isAuthenticated()).isTrue();
        assertThat(result.getAuthorities()).anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));
    }

    @Test
    void remoteFailureBecomesBadCredentials() {
        UserService users = mock(UserService.class);
        when(users.authenticate("client", "wrong")).thenThrow(new RestClientException("Unauthorized"));
        RemoteAuthenticationProvider provider = new RemoteAuthenticationProvider(users);
        assertThatThrownBy(() -> provider.authenticate(new UsernamePasswordAuthenticationToken("client", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
