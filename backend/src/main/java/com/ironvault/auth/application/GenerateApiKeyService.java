package com.ironvault.auth.application;

import com.ironvault.auth.domain.exception.UserNotFoundException;
import com.ironvault.auth.domain.port.in.GenerateApiKeyUseCase;
import com.ironvault.auth.domain.port.out.ApiKeyRepositoryPort;
import com.ironvault.auth.domain.port.out.UserRepositoryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Service
@Slf4j
public class GenerateApiKeyService implements GenerateApiKeyUseCase {

    private final ApiKeyRepositoryPort apiKeyRepositoryPort;
    private final UserRepositoryPort userRepositoryPort;

    public GenerateApiKeyService(ApiKeyRepositoryPort apiKeyRepositoryPort, UserRepositoryPort userRepositoryPort) {
        this.apiKeyRepositoryPort = apiKeyRepositoryPort;
        this.userRepositoryPort = userRepositoryPort;
    }

    @Override
    @Transactional
    public String execute(UUID userId) {

        var user = userRepositoryPort.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId.toString()));
        if (user.getMerchantId() == null) {
            throw new IllegalArgumentException("Apenas lojas com perfil completo podem gerar API Key");
        }
        // Revoga a key anterior caso exista
        apiKeyRepositoryPort.revoke(userId);

        // Gera nova API key
        String key = generateKey();
        apiKeyRepositoryPort.save(userId, key);

        log.info("API Key generated for userId={}", userId);
        return key;
    }

    private String generateKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return "iv_live_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
