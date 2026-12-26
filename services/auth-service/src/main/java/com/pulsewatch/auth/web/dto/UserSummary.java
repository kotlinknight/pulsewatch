package com.pulsewatch.auth.web.dto;

import com.pulsewatch.auth.domain.User;

import java.util.UUID;

public record UserSummary(UUID id, String email, String fullName) {

    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getEmail(), user.getFullName());
    }
}
