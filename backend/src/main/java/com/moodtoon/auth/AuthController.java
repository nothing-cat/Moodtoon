package com.moodtoon.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    public record Credentials(String username, String password) {
        @Override
        public String toString() {
            return "Credentials[redacted]";
        }
    }

    public record NicknameInput(String nickname) {
    }

    public record PasswordInput(String currentPassword, String newPassword) {
        @Override
        public String toString() {
            return "PasswordInput[redacted]";
        }
    }

    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> signup(@RequestBody Credentials input) {
        auth.signup(input.username(), input.password());
        return Map.of("message", "가입 완료");
    }

    @PostMapping("/auth/login")
    public AuthService.UserDto login(@RequestBody Credentials input, HttpServletRequest request) {
        AuthService.UserDto user = auth.login(input.username(), input.password());
        SessionUser.start(request, user.id());
        return user;
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        SessionUser.end(request);
    }

    @PutMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody PasswordInput input, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        auth.changePassword(SessionUser.require(request), input.currentPassword(), input.newPassword());
        try {
            session.invalidate();
        } catch (IllegalStateException ignored) {
            // A concurrent logout may already have invalidated this session.
        }
    }

    @PutMapping("/users/me/nickname")
    public AuthService.UserDto updateNickname(@RequestBody NicknameInput input, HttpServletRequest request) {
        return auth.updateNickname(SessionUser.require(request), input.nickname());
    }

    @GetMapping("/users/me")
    public AuthService.UserDto me(HttpServletRequest request) {
        return auth.me(SessionUser.id(request));
    }
}
