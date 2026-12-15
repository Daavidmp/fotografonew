package com.photographynow.identity.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Usuario de la aplicación. Toda persona nace como alumno; los demás roles (corrector, instructor, admin)
 * se conceden después.
 */
public final class User {

    public static final int MAX_DISPLAY_NAME_LENGTH = 80;

    private final UserId id;
    private Email email;
    private String passwordHash;                // null si solo entra con Google/Apple
    private String displayName;
    private ExperienceLevel experienceLevel;
    private Set<Role> roles;
    private final UserStatus status;
    private final Instant createdAt;
    private Instant lastLoginAt;
    private final String avatarUrl;             // null si no ha puesto foto

    private User(UserId id, Email email, String passwordHash, String displayName, ExperienceLevel experienceLevel,
                 Set<Role> roles, UserStatus status, Instant createdAt, Instant lastLoginAt, String avatarUrl) {
        this.id = Objects.requireNonNull(id);
        this.email = Objects.requireNonNull(email);
        this.passwordHash = passwordHash;
        this.displayName = Objects.requireNonNull(displayName);
        this.experienceLevel = Objects.requireNonNull(experienceLevel);
        this.roles = Collections.unmodifiableSet(roles.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(roles));
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.lastLoginAt = lastLoginAt;
        this.avatarUrl = avatarUrl;
    }

    /** Alta de una cuenta nueva con contraseña. {@code passwordHash} ya viene cifrado: el dominio nunca ve la clave en claro. */
    public static User register(Email email, String passwordHash, String displayName,
                                ExperienceLevel experienceLevel, Instant now) {
        Objects.requireNonNull(passwordHash, "El hash de la contraseña es obligatorio");
        return new User(UserId.generate(), email, passwordHash, validDisplayName(displayName),
                experienceLevel == null ? ExperienceLevel.BEGINNER : experienceLevel,
                EnumSet.of(Role.STUDENT), UserStatus.ACTIVE, now, null, null);
    }

    /** Reconstruye un usuario ya guardado. No aplica reglas de alta: los datos ya eran válidos. */
    public static User restore(UserId id, Email email, String passwordHash, String displayName,
                               ExperienceLevel experienceLevel, Set<Role> roles, UserStatus status,
                               Instant createdAt, Instant lastLoginAt) {
        return restore(id, email, passwordHash, displayName, experienceLevel, roles, status, createdAt, lastLoginAt, null);
    }

    /** Igual que el anterior, con la foto de perfil guardada (puede ser nula). */
    public static User restore(UserId id, Email email, String passwordHash, String displayName,
                               ExperienceLevel experienceLevel, Set<Role> roles, UserStatus status,
                               Instant createdAt, Instant lastLoginAt, String avatarUrl) {
        return new User(id, email, passwordHash, displayName, experienceLevel, roles, status, createdAt, lastLoginAt,
                avatarUrl);
    }

    public boolean canLogin() {
        return status == UserStatus.ACTIVE && passwordHash != null;
    }

    public void recordLogin(Instant at) {
        this.lastLoginAt = Objects.requireNonNull(at);
    }

    /** Concede un rol. Es idempotente: concederlo otra vez no cambia nada. */
    public void grantRole(Role role) {
        Objects.requireNonNull(role);
        EnumSet<Role> updated = roles.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(roles);
        updated.add(role);
        this.roles = Collections.unmodifiableSet(updated);
    }

    /** Cambia el nombre visible, con las mismas reglas que en el alta. */
    public void rename(String newDisplayName) {
        this.displayName = validDisplayName(newDisplayName);
    }

    /** Cambia el correo. Que no lo tenga otra cuenta lo comprueba quien llama: el dominio no ve las demás. */
    public void changeEmail(Email newEmail) {
        this.email = Objects.requireNonNull(newEmail);
    }

    public void changeExperienceLevel(ExperienceLevel level) {
        this.experienceLevel = Objects.requireNonNull(level);
    }

    /** {@code newHash} ya viene cifrado, como en el alta. */
    public void changePasswordHash(String newHash) {
        this.passwordHash = Objects.requireNonNull(newHash);
    }

    private static String validDisplayName(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidUserDataException("El nombre es obligatorio");
        }
        String name = value.strip();
        if (name.length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new InvalidUserDataException("El nombre no puede superar los " + MAX_DISPLAY_NAME_LENGTH + " caracteres");
        }
        return name;
    }

    public UserId id() { return id; }
    public Email email() { return email; }
    public String passwordHash() { return passwordHash; }
    public String displayName() { return displayName; }
    public ExperienceLevel experienceLevel() { return experienceLevel; }
    public Set<Role> roles() { return roles; }
    public UserStatus status() { return status; }
    public Instant createdAt() { return createdAt; }
    public Instant lastLoginAt() { return lastLoginAt; }
    public String avatarUrl() { return avatarUrl; }
}
