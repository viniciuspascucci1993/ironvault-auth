package com.ironvault.auth.application;

import com.ironvault.auth.adapter.out.entity.ApiKeyEntity;
import com.ironvault.auth.adapter.out.persistence.ApiKeyJpaRepository;
import com.ironvault.auth.adapter.out.persistence.ApiKeyRepositoryAdapter;
import com.ironvault.auth.domain.enums.Role;
import com.ironvault.auth.domain.model.User;
import com.ironvault.auth.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiKeyTest {

    private final ApiKeyJpaRepository banco = mock(ApiKeyJpaRepository.class);
    private final UserRepositoryPort users = mock(UserRepositoryPort.class);
    private final ApiKeyRepositoryAdapter chaves = new ApiKeyRepositoryAdapter(banco);
    private final GenerateApiKeyService gerar = new GenerateApiKeyService(chaves, users);
    private final ValidateApiKeyService validar = new ValidateApiKeyService(chaves, users);
    private final User loja = User.create("loja@teste.local", "hash", Role.MERCHANT);

    @BeforeEach
    void preparar() {
        loja.setMerchantId(UUID.randomUUID());
        when(users.findById(loja.getId())).thenReturn(Optional.of(loja));
    }

    @Test
    void chaveValidaDevolveOLojista() {
        String chave = gerarEGuardar();

        assertThat(validar.execute(chave)).contains(loja.getMerchantId());
        assertThat(validar.execute("iv_live_outra")).isEmpty();
    }

    @Test
    void bancoNaoGuardaAChaveETelaSoMostraOFinal() {
        String chave = gerarEGuardar();

        assertThat(salva().getKey()).hasSize(64).doesNotContain(chave);
        assertThat(chaves.findMaskedKeyByUserId(loja.getId()))
                .contains("iv_live_••••" + chave.substring(chave.length() - 4));
    }

    @Test
    void contaDesativadaPerdeOAcessoPelaChave() {
        String chave = gerarEGuardar();
        loja.setActive(false);

        assertThat(validar.execute(chave)).isEmpty();
    }

    @Test
    void usuarioSemLojaNaoGeraChave() {
        loja.setMerchantId(null);

        assertThatThrownBy(() -> gerar.execute(loja.getId())).isInstanceOf(IllegalArgumentException.class);
        verify(banco, never()).save(any());
    }

    private String gerarEGuardar() {
        String chave = gerar.execute(loja.getId());
        ApiKeyEntity salva = salva();
        when(banco.findByKeyAndActiveTrue(salva.getKey())).thenReturn(Optional.of(salva));
        when(banco.findByUserIdAndActiveTrue(loja.getId())).thenReturn(Optional.of(salva));
        return chave;
    }

    private ApiKeyEntity salva() {
        ArgumentCaptor<ApiKeyEntity> captor = ArgumentCaptor.forClass(ApiKeyEntity.class);
        verify(banco).save(captor.capture());
        return captor.getValue();
    }
}