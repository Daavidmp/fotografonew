package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class GrantRoleService implements GrantRoleUseCase {

    private final LoadUserPort loadUser;
    private final SaveUserPort saveUser;

    GrantRoleService(LoadUserPort loadUser, SaveUserPort saveUser) {
        this.loadUser = loadUser;
        this.saveUser = saveUser;
    }

    @Override
    public void grant(Command command) {
        Email email = new Email(command.email());
        User user = loadUser.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        user.grantRole(command.role());
        saveUser.save(user);
    }
}
