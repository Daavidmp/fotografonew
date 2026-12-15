package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Almacén de usuarios en memoria para probar los casos de uso sin base de datos. */
class InMemoryUsers implements LoadUserPort, SaveUserPort {

    private final Map<UserId, User> users = new HashMap<>();

    @Override
    public Optional<User> findById(UserId id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public List<User> findAllById(Collection<UserId> ids) {
        return ids.stream().map(users::get).filter(Objects::nonNull).toList();
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return users.values().stream().filter(u -> u.email().equals(email)).findFirst();
    }

    @Override
    public boolean existsByEmail(Email email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public User save(User user) {
        users.put(user.id(), user);
        return user;
    }

    int size() {
        return users.size();
    }
}
