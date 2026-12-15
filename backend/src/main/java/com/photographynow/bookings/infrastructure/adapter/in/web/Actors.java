package com.photographynow.bookings.infrastructure.adapter.in.web;

import com.photographynow.bookings.application.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Traduce el token a quien hace la petición. Los roles viajan en el claim "roles". */
final class Actors {

    private Actors() {
    }

    static Actor from(Jwt token) {
        List<String> roles = token.getClaimAsStringList("roles");
        List<String> safe = roles == null ? List.of() : roles;
        boolean admin = safe.contains("ADMIN");
        boolean staff = admin || safe.contains("CORRECTOR") || safe.contains("INSTRUCTOR");
        return new Actor(UUID.fromString(token.getSubject()), staff, admin);
    }
}
