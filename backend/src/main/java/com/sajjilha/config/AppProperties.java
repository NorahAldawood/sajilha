package com.sajjilha.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "sajjilha")
public record AppProperties(
        @Valid @NotNull Security security,
        @Valid @NotNull Guest guest,
        @Valid @NotNull Engine engine,
        @Valid @NotNull Admin admin,
        @Valid @NotNull Ai ai) {
    public record Security(List<String> allowedOrigins) {
    }

    public record Guest(@NotNull Duration retention, @Min(1) int maxPlansPerAccount) {
    }

    public record Engine(@Min(1) int maxCourses, @Min(1) int maxResults, @Min(1) long maxMillis, @Min(1) int maxReturned,
                         @Min(1) int maxSectionsPerCourse) {
    }

    public record Ai(String apiKey, @NotBlank String model, @NotBlank String baseUrl, @NotNull Duration timeout,
                     @Min(1) int maxCallsPerHour) {
        public boolean enabled() {
            return apiKey != null && !apiKey.isBlank();
        }

        @Override
        public String toString() {
            return "Ai[enabled=" + enabled() + ", model=" + model + ", baseUrl=" + baseUrl + "]";
        }
    }

    public record Admin(java.util.List<String> emails) {
        public boolean isAdminEmail(String email) {
            if (email == null || emails == null) {
                return false;
            }
            String e = email.trim().toLowerCase(java.util.Locale.ROOT);
            return emails.stream().anyMatch(a -> a != null && !a.isBlank() && a.trim().toLowerCase(java.util.Locale.ROOT).equals(e));
        }
    }
}
