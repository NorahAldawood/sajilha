package com.sajjilha.security;

import com.sajjilha.common.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;

import java.io.IOException;

public class SecurityErrorResponses {
    private final Messages messages;

    public SecurityErrorResponses(Messages messages) {
        this.messages = messages;
    }

    public void unauthorized(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex)
            throws IOException {
        SecurityErrorWriter.write(res, 401, "UNAUTHORIZED", messages.forRequest(req, "error.UNAUTHORIZED"));
    }

    public void forbidden(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex)
            throws IOException {
        if (ex instanceof CsrfException) {
            SecurityErrorWriter.write(res, 403, "CSRF_INVALID", messages.forRequest(req, "error.CSRF_INVALID"));
        } else {
            SecurityErrorWriter.write(res, 403, "FORBIDDEN", messages.forRequest(req, "error.FORBIDDEN"));
        }
    }
}
