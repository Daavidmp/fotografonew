package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserNotFoundException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class GetUserProfileServiceTest {

    private final InMemoryUsers users = new InMemoryUsers();
    private final GetUserProfileService service = new GetUserProfileService(users);

    @Test
    void returns_the_user() {
        User ana = users.save(User.register(new Email("ana@mail.com"), "hash", "Ana", null, Instant.parse("2026-12-15T10:00:00Z")));

        assertThat(service.getProfile(ana.id())).isEqualTo(ana);
    }

    @Test
    void fails_when_the_user_does_not_exist() {
        UserId unknown = UserId.generate();

        assertThatThrownBy(() -> service.getProfile(unknown)).isInstanceOf(UserNotFoundException.class);
    }
}
