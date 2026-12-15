package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import java.time.Instant;
import java.util.List;

/** Lo que la API cuenta de un usuario. Nunca incluye el hash de la contraseña. */
record UserResponse(String id, String email, String displayName, ExperienceLevel experienceLevel,
                    List<Role> roles, Instant createdAt, String avatarUrl) {

    static UserResponse from(User user) {
        return new UserResponse(
                user.id().toString(),
                user.email().value(),
                user.displayName(),
                user.experienceLevel(),
                user.roles().stream().sorted().toList(),
                user.createdAt(),
                user.avatarUrl());
    }
}
