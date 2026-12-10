package com.moodtoon.auth;

import com.moodtoon.common.AccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;

public final class SessionUser {
    private static final String KEY = "moodtoon.userId";

    private SessionUser() {
    }

    public static UUID id(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (UUID) session.getAttribute(KEY);
    }

    public static UUID require(HttpServletRequest request) {
        UUID userId = id(request);
        if (userId == null) {
            throw AccessService.loginRequired();
        }
        return userId;
    }

    static void start(HttpServletRequest request, UUID userId) {
        end(request);
        request.getSession(true).setAttribute(KEY, userId);
    }

    static void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
