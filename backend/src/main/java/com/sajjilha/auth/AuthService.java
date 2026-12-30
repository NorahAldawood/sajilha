package com.sajjilha.auth;

import com.sajjilha.common.ApiException;
import com.sajjilha.config.AppProperties;
import com.sajjilha.plan.PlanRepository;
import com.sajjilha.security.AuthUser;
import com.sajjilha.user.AppUser;
import com.sajjilha.user.Role;
import com.sajjilha.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PlanRepository plans;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public AuthService(UserRepository users, PlanRepository plans, PasswordEncoder passwordEncoder, AppProperties props) {
        this.users = users;
        this.plans = plans;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> currentGuest(AuthUser me) {
        if (me == null || !me.isGuest()) {
            return Optional.empty();
        }
        return users.findById(me.id()).filter(AppUser::isGuest);
    }

    @Transactional
    public AppUser startGuest(Optional<AppUser> currentGuest) {
        return currentGuest.orElseGet(() -> users.save(AppUser.guest()));
    }

    @Transactional
    public AppUser register(AuthDtos.RegisterRequest req, Optional<AppUser> currentGuest) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("EMAIL_TAKEN");
        }
        String hash = passwordEncoder.encode(req.password());
        String name = req.displayName() == null || req.displayName().isBlank() ? null : req.displayName().trim();
        if (currentGuest.isPresent()) {
            AppUser guest = users.findById(currentGuest.get().getId()).orElseThrow();
            guest.upgradeFromGuest(email, hash, name);
            return guest;
        }
        return users.save(AppUser.registered(email, hash, name));
    }

    @Transactional
    public AppUser login(AuthDtos.LoginRequest req, Optional<AppUser> currentGuest) {
        AppUser user = users.findByEmail(normalize(req.email()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS"));
        if (req.mergeGuestData()) {
            currentGuest.flatMap(g -> users.findById(g.getId()))
                    .filter(g -> !g.getId().equals(user.getId()))
                    .ifPresent(g -> {
                        plans.transferAll(g.getId(), user.getId());
                        users.delete(g);
                    });
        }
        user.touch();
        return user;
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse me(AuthUser me) {
        AppUser u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("user"));
        return new AuthDtos.MeResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole().name(),
                plans.countByOwnerId(u.getId()), isAdmin(u));
    }

    public boolean isAdmin(AppUser u) {
        return u.getRole() == Role.USER && props.admin().isAdminEmail(u.getEmail());
    }

    @Transactional
    public void deleteAccount(AuthUser me, AuthDtos.DeleteAccountRequest req) {
        AppUser user = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("user"));
        if (!user.isGuest()) {
            String password = req == null ? null : req.password();
            if (password == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
                throw ApiException.badRequest("WRONG_PASSWORD");
            }
        }
        users.delete(user);
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void cleanupGuests() {
        users.deleteGuestsInactiveSince(Instant.now().minus(props.guest().retention()));
    }

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
