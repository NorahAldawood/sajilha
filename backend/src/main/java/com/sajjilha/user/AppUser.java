package com.sajjilha.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "display_name")
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    protected AppUser() {
        // for JPA
    }

    public static AppUser guest() {
        AppUser u = new AppUser();
        u.role = Role.GUEST;
        return u;
    }

    public static AppUser registered(String email, String passwordHash, String displayName) {
        AppUser u = new AppUser();
        u.role = Role.USER;
        u.email = email;
        u.passwordHash = passwordHash;
        u.displayName = displayName;
        return u;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        lastActiveAt = now;
    }

    public void upgradeFromGuest(String email, String passwordHash, String displayName) {
        if (role != Role.GUEST) {
            throw new IllegalStateException("Only a guest account can be upgraded");
        }
        this.role = Role.USER;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }

    public void touch() {
        this.lastActiveAt = Instant.now();
    }

    public boolean isGuest() {
        return role == Role.GUEST;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
