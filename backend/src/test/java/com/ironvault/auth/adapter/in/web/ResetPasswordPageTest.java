package com.ironvault.auth.adapter.in.web;

import com.ironvault.auth.domain.port.in.ResetPasswordUseCase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ResetPasswordPageTest {

    private final ResetPasswordUseCase resetPassword = mock(ResetPasswordUseCase.class);
    private final AuthController controller =
            new AuthController(null, null, null, null, null, resetPassword, null, null);

    @Test
    void escapaTokenNoHtml() {
        String html = controller.resetPasswordForm("\"><script>alert(1)</script>").getBody();

        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;");
    }

    @Test
    void recusaSenhaCurta() {
        assertThat(controller.processResetPassword("token", "1234567").getStatusCode().value()).isEqualTo(400);
        verifyNoInteractions(resetPassword);
    }

    @Test
    void aceitaSenhaComOitoCaracteres() {
        assertThat(controller.processResetPassword("token", "12345678").getStatusCode().value()).isEqualTo(200);
        verify(resetPassword).execute("token", "12345678");
    }
}
