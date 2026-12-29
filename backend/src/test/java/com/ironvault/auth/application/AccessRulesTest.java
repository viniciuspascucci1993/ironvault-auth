package com.ironvault.auth.application;

import com.ironvault.auth.domain.enums.ApprovalStatus;
import com.ironvault.auth.domain.enums.Role;
import com.ironvault.auth.domain.exception.InvalidCredentialsException;
import com.ironvault.auth.domain.model.PasswordResetToken;
import com.ironvault.auth.domain.model.RefreshToken;
import com.ironvault.auth.domain.model.User;
import com.ironvault.auth.domain.port.in.ForgotPasswordUseCase;
import com.ironvault.auth.domain.port.out.PasswordResetTokenRepositoryPort;
import com.ironvault.auth.domain.port.out.RefreshTokenRepositoryPort;
import com.ironvault.auth.domain.port.out.UserRepositoryPort;
import com.ironvault.auth.utils.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccessRulesTest {

    private final UserRepositoryPort users = mock(UserRepositoryPort.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final RefreshTokenRepositoryPort refreshTokens = mock(RefreshTokenRepositoryPort.class);
    private final User user = User.create("loja@teste.local", "hash", Role.MERCHANT);

    @Test
    void cadastroPublicoFicaPendente() {
        User salvo = cadastrar(false);

        assertThat(salvo.isActive()).isFalse();
        assertThat(salvo.getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
    }

    @Test
    void cadastroFeitoPeloAdminEntraAtivo() {
        User salvo = cadastrar(true);

        assertThat(salvo.isActive()).isTrue();
        assertThat(salvo.getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
    }

    @Test
    void contaDesativadaNaoRenovaAcesso() {
        JwtTokenProvider jwt = mock(JwtTokenProvider.class);
        user.setActive(false);
        when(refreshTokens.findByToken("refresh"))
                .thenReturn(Optional.of(RefreshToken.create(user.getId(), "refresh", 60_000)));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> new RefreshTokenService(refreshTokens, users, jwt).refresh("refresh"))
                .isInstanceOf(InvalidCredentialsException.class);
        verifyNoInteractions(jwt);
    }

    @Test
    void trocarSenhaDerrubaSessoes() {
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(encoder.matches("atual", "hash")).thenReturn(true);

        new ChangePasswordService(users, encoder, refreshTokens).execute(user.getId(), "atual", "nova-senha");

        verify(refreshTokens).revokeAllByUserId(user.getId());
    }

    @Test
    void redefinirSenhaDerrubaSessoes() {
        PasswordResetTokenRepositoryPort resetTokens = mock(PasswordResetTokenRepositoryPort.class);
        when(resetTokens.findByToken("reset")).thenReturn(Optional.of(PasswordResetToken.create(user.getId())));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));

        new ResetPasswordService(resetTokens, users, encoder, refreshTokens).execute("reset", "nova-senha");

        verify(refreshTokens).revokeAllByUserId(user.getId());
    }

    private User cadastrar(boolean peloAdmin) {
        when(encoder.encode(any())).thenReturn("hash");
        new RegisterUserService(users, encoder, mock(ForgotPasswordUseCase.class))
                .execute("nova@teste.local", "senha-teste", Role.MERCHANT, peloAdmin);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        return captor.getValue();
    }
}
