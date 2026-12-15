package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.GetUserProfileUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetUserProfileService implements GetUserProfileUseCase {

    private final LoadUserPort loadUser;

    GetUserProfileService(LoadUserPort loadUser) {
        this.loadUser = loadUser;
    }

    @Override
    public User getProfile(UserId id) {
        return loadUser.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
