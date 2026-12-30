package com.sajjilha.auth;

import com.sajjilha.security.AuthUser;
import com.sajjilha.user.AppUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName());
    }

    @PostMapping("/guest")
    public AuthDtos.MeResponse guest(@AuthenticationPrincipal AuthUser me,
                                     HttpServletRequest request, HttpServletResponse response) {
        AppUser user = auth.startGuest(auth.currentGuest(me));
        signIn(user, request, response);
        return toMe(user);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.MeResponse> register(@AuthenticationPrincipal AuthUser me,
                                                        @Valid @RequestBody AuthDtos.RegisterRequest body,
                                                        HttpServletRequest request, HttpServletResponse response) {
        AppUser user = auth.register(body, auth.currentGuest(me));
        signIn(user, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMe(user));
    }

    @PostMapping("/login")
    public AuthDtos.MeResponse login(@AuthenticationPrincipal AuthUser me,
                                     @Valid @RequestBody AuthDtos.LoginRequest body,
                                     HttpServletRequest request, HttpServletResponse response) {
        AppUser user = auth.login(body, auth.currentGuest(me));
        signIn(user, request, response);
        return toMe(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        signOut(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AuthDtos.MeResponse me(@AuthenticationPrincipal AuthUser me) {
        return auth.me(me);
    }

    @DeleteMapping("/account")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal AuthUser me,
                                              @Valid @RequestBody(required = false) AuthDtos.DeleteAccountRequest body,
                                              HttpServletRequest request) {
        auth.deleteAccount(me, body);
        signOut(request);
        return ResponseEntity.noContent().build();
    }

    private void signIn(AppUser user, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId();
        AuthUser principal = new AuthUser(user.getId(), user.getRole());
        var authentication = new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }

    private void signOut(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    private AuthDtos.MeResponse toMe(AppUser user) {
        return new AuthDtos.MeResponse(user.getId(), user.getEmail(), user.getDisplayName(),
                user.getRole().name(), 0, auth.isAdmin(user));
    }
}
