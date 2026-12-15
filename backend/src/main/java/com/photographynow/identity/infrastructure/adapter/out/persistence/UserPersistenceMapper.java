package com.photographynow.identity.infrastructure.adapter.out.persistence;

import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import java.util.HashSet;

/** Traduce entre el usuario del dominio y su fila en la base de datos. */
final class UserPersistenceMapper {

    private UserPersistenceMapper() {
    }

    static User toDomain(UserJpaEntity entity) {
        return User.restore(
                new UserId(entity.id),
                new Email(entity.email),
                entity.passwordHash,
                entity.displayName,
                entity.experienceLevel,
                entity.roles,
                entity.status,
                entity.createdAt,
                entity.lastLoginAt,
                entity.avatarUrl);
    }

    static UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.id = user.id().value();
        entity.email = user.email().value();
        entity.passwordHash = user.passwordHash();
        entity.displayName = user.displayName();
        entity.experienceLevel = user.experienceLevel();
        entity.status = user.status();
        entity.roles = new HashSet<>(user.roles());
        entity.createdAt = user.createdAt();
        entity.lastLoginAt = user.lastLoginAt();
        entity.avatarUrl = user.avatarUrl();
        return entity;
    }
}
