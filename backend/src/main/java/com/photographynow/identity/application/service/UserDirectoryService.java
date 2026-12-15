package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.UserDirectoryUseCase;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class UserDirectoryService implements UserDirectoryUseCase {

    private final LoadUserPort loadUser;

    UserDirectoryService(LoadUserPort loadUser) {
        this.loadUser = loadUser;
    }

    @Override
    public Optional<DirectoryEntry> find(UUID userId) {
        return loadUser.findById(new UserId(userId)).map(UserDirectoryService::entry);
    }

    @Override
    public List<DirectoryEntry> findAll(Collection<UUID> userIds) {
        return loadUser.findAllById(userIds.stream().map(UserId::new).toList()).stream()
                .map(UserDirectoryService::entry).toList();
    }

    private static DirectoryEntry entry(User user) {
        boolean staff = user.roles().stream().anyMatch(role -> role != Role.STUDENT);
        return new DirectoryEntry(user.id().value(), user.displayName(), staff, user.status() == UserStatus.ACTIVE,
                user.avatarUrl());
    }
}
