package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.ManageAccountUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.PasswordHasher;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.RawPassword;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserNotFoundException;
import com.photographynow.identity.domain.WrongPasswordException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageAccountService implements ManageAccountUseCase {

    private final LoadUserPort loadUser;
    private final SaveUserPort saveUser;
    private final PasswordHasher passwordHasher;

    ManageAccountService(LoadUserPort loadUser, SaveUserPort saveUser, PasswordHasher passwordHasher) {
        this.loadUser = loadUser;
        this.saveUser = saveUser;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional(readOnly = true)
    public void verifyPassword(UserId userId, String password) {
        checkPassword(load(userId), password);
    }

    @Override
    public User update(UserId userId, UpdateCommand command) {
        User user = load(userId);
        checkPassword(user, command.currentPassword());
        if (command.displayName() != null) {
            user.rename(command.displayName());
        }
        if (command.email() != null) {
            Email email = new Email(command.email());
            if (!email.equals(user.email()) && loadUser.existsByEmail(email)) {
                throw new EmailAlreadyRegisteredException(email);
            }
            user.changeEmail(email);
        }
        if (command.experienceLevel() != null) {
            user.changeExperienceLevel(command.experienceLevel());
        }
        if (command.newPassword() != null) {
            user.changePasswordHash(passwordHasher.hash(new RawPassword(command.newPassword())));
        }
        return saveUser.save(user);
    }

    private User load(UserId userId) {
        return loadUser.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }

    private void checkPassword(User user, String password) {
        if (password == null || user.passwordHash() == null || !passwordHasher.matches(password, user.passwordHash())) {
            throw new WrongPasswordException();
        }
    }
}
