package com.photographynow.chat.infrastructure.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MessageJpaRepository extends JpaRepository<MessageJpaEntity, UUID> {

    @Query("select m from MessageJpaEntity m where m.conversationId = :conversation order by m.createdAt desc, m.id desc")
    List<MessageJpaEntity> findLatest(@Param("conversation") UUID conversation, Pageable pageable);

    /** Orden total por (fecha, id): dos mensajes con el mismo instante ni se repiten ni se saltan entre páginas. */
    @Query("select m from MessageJpaEntity m where m.conversationId = :conversation "
            + "and (m.createdAt < :at or (m.createdAt = :at and m.id < :id)) order by m.createdAt desc, m.id desc")
    List<MessageJpaEntity> findBefore(@Param("conversation") UUID conversation, @Param("at") Instant at,
                                      @Param("id") UUID id, Pageable pageable);
}
