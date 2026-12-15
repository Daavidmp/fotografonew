package com.photographynow.identity.application.service;

import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.in.AuthenticateUserUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.PasswordHasher;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.InvalidCredentialsException;
import com.photographynow.identity.domain.InvalidUserDataException;
import com.photographynow.identity.domain.RawPassword;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AuthenticateUserService implements AuthenticateUserUseCase {

    private final LoadUserPort loadUser;
    private final SaveUserPort saveUser;
    private final PasswordHasher passwordHasher;
    private final SessionIssuer sessionIssuer;
    private final Clock clock;

    /**
     * Hash de una contraseña inventada. Se compara aunque el correo no exista para que responder
     * "cuenta inexistente" tarde lo mismo que responder "contraseña incorrecta".
     */
    private final String timingEqualizerHash;

    AuthenticateUserService(LoadUserPort loadUser, SaveUserPort saveUser, PasswordHasher passwordHasher,
                            SessionIssuer sessionIssuer, Clock clock) {
        this.loadUser = loadUser;
        this.saveUser = saveUser;
        this.passwordHasher = passwordHasher;
        this.sessionIssuer = sessionIssuer;
        this.clock = clock;
        this.timingEqualizerHash = passwordHasher.hash(new RawPassword("contraseña-inventada-sin-uso"));
    }

    @Override
    public Session authenticate(Command command) {
        String rawPassword = command.password() == null ? "" : command.password();
        Optional<User> found = findUser(command.email());

        String hashToCheck = found.map(User::passwordHash).orElse(timingEqualizerHash);
        boolean passwordMatches = passwordHasher.matches(rawPassword, hashToCheck != null ? hashToCheck : timingEqualizerHash);

        User user = found.filter(u -> passwordMatches && u.canLogin())
                .orElseThrow(InvalidCredentialsException::new);

        user.recordLogin(clock.instant());
        saveUser.save(user);
        return sessionIssuer.open(user, command.userAgent());
    }

    private Optional<User> findUser(String rawEmail) {
        try {
            return loadUser.findByEmail(new Email(rawEmail));
        } catch (InvalidUserDataException malformedEmail) {
            return Optional.empty();   // un correo mal formado es, a efectos de login, una cuenta que no existe
        }
    }
}
