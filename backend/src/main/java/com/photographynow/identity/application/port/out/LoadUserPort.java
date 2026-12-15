package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LoadUserPort {

    Optional<User> findById(UserId id);

    /** Las que existan; los ids desconocidos se ignoran. Una sola consulta. */
    List<User> findAllById(Collection<UserId> ids);

    Optional<User> findByEmail(Email email);

    boolean existsByEmail(Email email);
}
