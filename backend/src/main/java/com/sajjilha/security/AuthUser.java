package com.sajjilha.security;

import com.sajjilha.user.Role;

import java.io.Serializable;

public record AuthUser(Long id, Role role) implements Serializable {
    public boolean isGuest() {
        return role == Role.GUEST;
    }
}
