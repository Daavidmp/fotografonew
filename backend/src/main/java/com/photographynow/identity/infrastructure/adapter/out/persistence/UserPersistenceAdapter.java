package com.photographynow.identity.infrastructure.adapter.out.persistence;

import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** Implementa los puertos de usuarios con JPA sobre PostgreSQL. */
@Component
class UserPersistenceAdapter implements LoadUserPort, SaveUserPort {

    /** Nombre que PostgreSQL da a la restricción UNIQUE de la columna email (ver V1__identity.sql). */
    private static final String EMAIL_UNIQUE_CONSTRAINT = "users_email_key";

    private final UserJpaRepository repository;

    UserPersistenceAdapter(UserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<User> findById(UserId id) {
        return repository.findById(id.value()).map(UserPersistenceMapper::toDomain);
    }

    @Override
    public List<User> findAllById(Collection<UserId> ids) {
        return repository.findAllById(ids.stream().map(UserId::value).toList()).stream()
                .map(UserPersistenceMapper::toDomain).toList();
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return repository.findByEmail(email.value()).map(UserPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return repository.existsByEmail(email.value());
    }

    @Override
    public User save(User user) {
        try {
            // saveAndFlush para que un correo repetido (dos altas simultáneas) falle aquí y no al confirmar la transacción
            return UserPersistenceMapper.toDomain(repository.saveAndFlush(UserPersistenceMapper.toEntity(user)));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && EMAIL_UNIQUE_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new EmailAlreadyRegisteredException(user.email());
            }
            throw e;
        }
    }
}
