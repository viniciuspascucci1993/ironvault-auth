package com.ironvault.auth.application;

import com.ironvault.auth.adapter.in.web.AuthController;
import com.ironvault.auth.adapter.in.web.request.LoginRequest;
import com.ironvault.auth.adapter.out.client.NotificationClient;
import com.ironvault.auth.domain.enums.Role;
import com.ironvault.auth.domain.model.User;
import com.ironvault.auth.domain.port.in.LoginUseCase;
import com.ironvault.auth.domain.port.out.PasswordResetTokenRepositoryPort;
import com.ironvault.auth.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitingTest {

    private final RateLimitingService rateLimiting = new RateLimitingService();

    @Test
    void bloqueiaNaSextaTentativa() {
        for (int i = 0; i < 5; i++) {
            assertThat(rateLimiting.isAllowed("chave")).isTrue();
        }
        assertThat(rateLimiting.isAllowed("chave")).isFalse();
    }

    @Test
    void limpezaNaoLiberaQuemEstaBloqueado() {
        for (int i = 0; i < 6; i++) {
            rateLimiting.isAllowed("bloqueado");
        }
        for (int i = 0; i < 10_100; i++) {
            rateLimiting.isAllowed("outro-" + i);
        }
        assertThat(rateLimiting.isAllowed("bloqueado")).isFalse();
    }

    @Test
    void loginUsaOIpInformadoPeloProxyMaisProximo() {
        LoginUseCase login = mock(LoginUseCase.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "1.2.3.4, 203.0.113.7");

        new AuthController(null, login, null, null, null, null, null, null)
                .login(new LoginRequest("loja@teste.local", "senha"), request);

        verify(login).execute("loja@teste.local", "senha", "203.0.113.7", null);
    }

    @Test
    void limitaPedidosDeRedefinicaoPorEmail() {
        UserRepositoryPort users = mock(UserRepositoryPort.class);
        PasswordResetTokenRepositoryPort tokens = mock(PasswordResetTokenRepositoryPort.class);
        when(users.findByEmail("loja@teste.local"))
                .thenReturn(Optional.of(User.create("loja@teste.local", "hash", Role.MERCHANT)));
        ForgotPasswordService service =
                new ForgotPasswordService(users, tokens, mock(NotificationClient.class), rateLimiting);

        for (int i = 0; i < 8; i++) {
            service.execute("loja@teste.local");
        }

        verify(tokens, times(5)).save(any());
    }
}
