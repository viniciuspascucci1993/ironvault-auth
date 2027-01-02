package com.ironvault.auth.application;

import com.ironvault.auth.domain.model.User;
import com.ironvault.auth.domain.port.in.ValidateApiKeyUseCase;
import com.ironvault.auth.domain.port.out.ApiKeyRepositoryPort;
import com.ironvault.auth.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class ValidateApiKeyService implements ValidateApiKeyUseCase {

    private final ApiKeyRepositoryPort apiKeyRepositoryPort;
    private final UserRepositoryPort userRepositoryPort;

    public ValidateApiKeyService(ApiKeyRepositoryPort apiKeyRepositoryPort, UserRepositoryPort userRepositoryPort) {
        this.apiKeyRepositoryPort = apiKeyRepositoryPort;
        this.userRepositoryPort = userRepositoryPort;
    }

    @Override
    public Optional<UUID> execute(String apiKey) {
        return apiKeyRepositoryPort.findOwnerByKey(apiKey)
                .flatMap(userRepositoryPort::findById)
                .filter(User::isActive)
                .map(User::getMerchantId);
    }
}
