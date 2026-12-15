package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.RegisterUserUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.PasswordHasher;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.RawPassword;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RegisterUserService implements RegisterUserUseCase {

    private final LoadUserPort loadUser;
    private final SaveUserPort saveUser;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    RegisterUserService(LoadUserPort loadUser, SaveUserPort saveUser, PasswordHasher passwordHasher, Clock clock) {
        this.loadUser = loadUser;
        this.saveUser = saveUser;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    @Override
    public User register(Command command) {
        Email email = new Email(command.email());
        RawPassword password = new RawPassword(command.password());

        if (loadUser.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }

        User user = User.register(email, passwordHasher.hash(password), command.displayName(),
                command.experienceLevel(), clock.instant());
        return saveUser.save(user);
    }
}
