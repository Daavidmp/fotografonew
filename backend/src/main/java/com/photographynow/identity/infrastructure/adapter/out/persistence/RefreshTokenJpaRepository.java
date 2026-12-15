package com.photographynow.identity.infrastructure.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, UUID> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    /**
     * Una sola sentencia: la base de datos decide quién gana si dos peticiones llegan a la vez.
     * Devuelve las filas modificadas: 1 si este llamante lo revocó, 0 si ya estaba revocado.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenJpaEntity t set t.revokedAt = :at where t.tokenHash = :hash and t.revokedAt is null")
    int revokeActiveByHash(@Param("hash") String hash, @Param("at") Instant at);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenJpaEntity t set t.revokedAt = :at where t.userId = :userId and t.revokedAt is null")
    int revokeAllActiveOfUser(@Param("userId") UUID userId, @Param("at") Instant at);
}
