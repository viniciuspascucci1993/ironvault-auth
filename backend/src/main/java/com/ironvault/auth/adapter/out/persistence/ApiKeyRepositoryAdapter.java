package com.ironvault.auth.adapter.out.persistence;

import com.ironvault.auth.adapter.out.entity.ApiKeyEntity;
import com.ironvault.auth.domain.port.out.ApiKeyRepositoryPort;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Component
public class ApiKeyRepositoryAdapter implements ApiKeyRepositoryPort {

    private final ApiKeyJpaRepository jpaRepository;

    public ApiKeyRepositoryAdapter(ApiKeyJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(UUID userId, String key) {
        ApiKeyEntity entity = new ApiKeyEntity();

        entity.setUserId(userId);
        entity.setKey(hash(key));
        entity.setLastChars(key.substring(key.length() - 4));
        entity.setActive(true);
        entity.setCreatedAt(Instant.now());
        jpaRepository.save(entity);
    }

    @Override
    public Optional<String> findMaskedKeyByUserId(UUID userId) {
        return jpaRepository.findByUserIdAndActiveTrue(userId)
                .map(entity -> "iv_live_••••" + (entity.getLastChars() == null ? "" : entity.getLastChars()));
    }

    @Override
    public void revoke(UUID userId) {
        jpaRepository.findByUserIdAndActiveTrue(userId)
                .ifPresent(entity -> {
                    entity.setActive(false);
                    entity.setRevokedAt(Instant.now());
                    jpaRepository.save(entity);
                });
    }

    @Override
    public Optional<UUID> findOwnerByKey(String key) {
        return jpaRepository.findByKeyAndActiveTrue(hash(key))
                .map(ApiKeyEntity::getUserId);
    }

    // SHA-256 basta aqui: a chave tem 32 bytes aleatórios, não dá para adivinhar como uma senha
    private String hash(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }
}
