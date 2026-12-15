package com.photographynow.identity.infrastructure.adapter.out.persistence;

import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.UserStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Fila de la tabla {@code users} (más sus roles en {@code user_roles}). Solo la conoce este adaptador. */
@Entity
@Table(name = "users")
class UserJpaEntity {

    @Id
    UUID id;

    @Column(nullable = false)
    String email;

    @Column(name = "password_hash")
    String passwordHash;

    @Column(name = "display_name", nullable = false)
    String displayName;

    @Column(name = "avatar_url")
    String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", nullable = false)
    ExperienceLevel experienceLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    UserStatus status;

    @Column(nullable = false)
    String locale = "es";

    @Column(name = "last_login_at")
    Instant lastLoginAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    /** La actualiza un trigger de la base de datos. */
    @Column(name = "updated_at", insertable = false, updatable = false)
    Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    Set<Role> roles = new HashSet<>();

    protected UserJpaEntity() {
        // lo exige JPA
    }
}
