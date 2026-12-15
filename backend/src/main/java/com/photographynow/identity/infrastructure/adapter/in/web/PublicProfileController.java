package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.application.port.in.UserDirectoryUseCase;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Datos públicos de otras personas (para pintar nombres en chats y correcciones). Nunca correo ni roles concretos. */
@RestController
@RequestMapping("/api/users")
class PublicProfileController {

    static final int MAX_IDS = 50;

    private final UserDirectoryUseCase directory;

    PublicProfileController(UserDirectoryUseCase directory) {
        this.directory = directory;
    }

    /** {@code GET /api/users?ids=a,b,c}: las personas que existan, en una sola consulta. Los ids desconocidos se omiten. */
    @GetMapping
    List<PublicProfileResponse> find(@RequestParam List<UUID> ids) {
        if (ids.isEmpty() || ids.size() > MAX_IDS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica entre 1 y " + MAX_IDS + " ids");
        }
        return directory.findAll(new LinkedHashSet<>(ids)).stream().map(PublicProfileResponse::from).toList();
    }

    record PublicProfileResponse(String id, String displayName, boolean staff, boolean active, String avatarUrl) {
        static PublicProfileResponse from(UserDirectoryUseCase.DirectoryEntry e) {
            return new PublicProfileResponse(e.id().toString(), e.displayName(), e.staff(), e.active(), e.avatarUrl());
        }
    }
}
