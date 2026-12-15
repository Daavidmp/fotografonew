package com.photographynow.corrections.infrastructure.adapter.out.persistence;

import com.photographynow.corrections.domain.CorrectionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CorrectionJpaRepository extends JpaRepository<CorrectionJpaEntity, UUID> {

    List<CorrectionJpaEntity> findByStudentIdOrderByRequestedAtDesc(UUID studentId, Pageable pageable);

    @Query("select c from CorrectionJpaEntity c where c.status = :status and c.studentId <> :excluded order by c.requestedAt asc")
    List<CorrectionJpaEntity> findByStatusExcludingStudent(@Param("status") CorrectionStatus status,
                                                           @Param("excluded") UUID excludedStudent, Pageable pageable);

    /**
     * Una sola sentencia: la base de datos decide quién gana si dos correctores llegan a la vez.
     * Devuelve las filas modificadas: 1 si este llamante la cogió, 0 si ya no estaba sin coger.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CorrectionJpaEntity c set c.correctorId = :corrector, c.status = :to, c.acceptedAt = :at "
            + "where c.id = :id and c.status = :from")
    int assign(@Param("id") UUID id, @Param("corrector") UUID corrector, @Param("at") Instant at,
               @Param("from") CorrectionStatus from, @Param("to") CorrectionStatus to);

    /**
     * Completa solo si sigue en curso y la lleva ese corrector. Devuelve 1 si este llamante la completó.
     * Las sugerencias se añaden después, en la misma transacción, solo cuando esto ha devuelto 1.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CorrectionJpaEntity c set c.status = :to, c.completedAt = :at, "
            + "c.cropX = :cropX, c.cropY = :cropY, c.cropWidth = :cropWidth, c.cropHeight = :cropHeight "
            + "where c.id = :id and c.correctorId = :corrector and c.status = :from")
    int complete(@Param("id") UUID id, @Param("corrector") UUID corrector, @Param("at") Instant at,
                 @Param("cropX") BigDecimal cropX, @Param("cropY") BigDecimal cropY,
                 @Param("cropWidth") BigDecimal cropWidth, @Param("cropHeight") BigDecimal cropHeight,
                 @Param("from") CorrectionStatus from, @Param("to") CorrectionStatus to);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CorrectionJpaEntity c set c.status = :to where c.id = :id and c.studentId = :student and c.status = :from")
    int cancel(@Param("id") UUID id, @Param("student") UUID student,
               @Param("from") CorrectionStatus from, @Param("to") CorrectionStatus to);
}
