package com.photographynow.chat.infrastructure.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ParticipantJpaRepository extends JpaRepository<ParticipantJpaEntity, ParticipantId> {

    List<ParticipantJpaEntity> findByConversationId(UUID conversationId);

    /** Solo avanza: una lectura anotada más reciente no se pisa con una más antigua (peticiones que se cruzan). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ParticipantJpaEntity p set p.lastReadAt = :at "
            + "where p.conversationId = :conversation and p.userId = :user and (p.lastReadAt is null or p.lastReadAt < :at)")
    int advanceLastRead(@Param("conversation") UUID conversation, @Param("user") UUID user, @Param("at") Instant at);
}
