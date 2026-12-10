package com.moodtoon.admin;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class AdminInput {
    private AdminInput() {
    }

    static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static String webUrl(String value) {
        String url = optional(value);
        if (url == null) {
            return null;
        }
        try {
            URI uri = URI.create(url);
            if (uri.getHost() != null && uri.getUserInfo() == null &&
                ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                return url;
            }
        } catch (IllegalArgumentException ignored) {
            // Invalid URI syntax is reported as a bad request below.
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "http 또는 https 주소를 입력해 주세요.");
    }
}
