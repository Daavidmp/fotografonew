package com.photographynow.photos.infrastructure.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PhotoJpaRepository extends JpaRepository<PhotoJpaEntity, UUID> {
}
