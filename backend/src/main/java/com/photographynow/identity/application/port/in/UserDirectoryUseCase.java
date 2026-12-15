package com.photographynow.identity.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consulta mínima de personas pensada para <b>otros contextos</b> (por ejemplo, el chat necesita saber si alguien
 * existe y si es del equipo) y para el perfil público {@code GET /api/users}. No revela datos privados: ni correo ni roles concretos.
 * Devuelve {@link Optional} cuando la persona no existe, para no lanzar excepciones al cruzar una transacción.
 */
public interface UserDirectoryUseCase {

    Optional<DirectoryEntry> find(UUID userId);

    /** Varias personas de una vez (para pintar nombres en una lista). Los ids que no existen se omiten. */
    List<DirectoryEntry> findAll(Collection<UUID> userIds);

    /**
     * @param staff  {@code true} si es corrector, instructor o administrador
     * @param active {@code true} si la cuenta no está suspendida ni borrada
     * @param avatarUrl foto de perfil pública, o {@code null} si no tiene
     */
    record DirectoryEntry(UUID id, String displayName, boolean staff, boolean active, String avatarUrl) {
        /** Sin foto de perfil. */
        public DirectoryEntry(UUID id, String displayName, boolean staff, boolean active) {
            this(id, displayName, staff, active, null);
        }
    }
}
