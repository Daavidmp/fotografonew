package com.photographynow.chat.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConversationJpaRepository extends JpaRepository<ConversationJpaEntity, UUID> {

    Optional<ConversationJpaEntity> findByCorrectionId(UUID correctionId);

    Optional<ConversationJpaEntity> findByDirectKey(String directKey);
}
