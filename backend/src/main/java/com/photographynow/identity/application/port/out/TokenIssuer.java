package com.photographynow.identity.application.port.out;

import com.photographynow.identity.application.AccessToken;
import com.photographynow.identity.domain.User;

public interface TokenIssuer {

    AccessToken issueFor(User user);
}
