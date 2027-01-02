package com.ironvault.auth.domain.port.in;

import java.util.Optional;
import java.util.UUID;

public interface ValidateApiKeyUseCase {
    /** Devolve o lojista dono da chave, ou vazio se ela não vale. */
    Optional<UUID> execute(String apiKey);
}
