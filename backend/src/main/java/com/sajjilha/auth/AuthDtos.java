package com.sajjilha.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    public static final String PASSWORD_PATTERN = "^(?=.*\\p{L})(?=.*\\d).{8,64}$";

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "{validation.required}") @Email(message = "{validation.email}")
            @Size(max = 254, message = "{validation.tooLong}") String email,
            @NotBlank(message = "{validation.required}")
            @Pattern(regexp = PASSWORD_PATTERN, message = "{validation.password}") String password,
            @Size(max = 100, message = "{validation.tooLong}") String displayName) {
    }

    public record LoginRequest(
            @NotBlank(message = "{validation.required}") @Size(max = 254) String email,
            @NotBlank(message = "{validation.required}") @Size(max = 64) String password,
            boolean mergeGuestData) {
    }

    public record DeleteAccountRequest(@Size(max = 64) String password) {
    }

    public record MeResponse(Long id, String email, String displayName, String role, long planCount, boolean admin) {
    }
}
