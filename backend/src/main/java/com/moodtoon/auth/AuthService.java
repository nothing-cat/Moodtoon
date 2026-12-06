package com.moodtoon.auth;

import com.moodtoon.common.AccessService;
import com.moodtoon.user.User;
import com.moodtoon.user.UserRepository;
import com.moodtoon.user.UserRole;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[a-z0-9_]{4,20}");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final LoginAttemptService loginAttempts;
    private final AccessService access;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String dummyPasswordHash = encoder.encode(UUID.randomUUID().toString());

    public AuthService(UserRepository users, LoginAttemptService loginAttempts, AccessService access) {
        this.users = users;
        this.loginAttempts = loginAttempts;
        this.access = access;
    }

    public record UserDto(UUID id, String username, UserRole role, String nickname,
                          boolean blocked, OffsetDateTime blockedUntil) {
    }

    public void signup(String username, String password) {
        if (!validUsername(username) || !validNewPassword(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "아이디 4~20자, 비밀번호 8자 이상(72바이트 이하)을 입력하세요.");
        }
        if (users.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 존재하는 아이디입니다.");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(password));
        users.save(user);
    }

    public UserDto login(String username, String password) {
        if (!validUsername(username)) {
            throw invalidCredentials();
        }

        loginAttempts.checkAllowed(username);
        User user = users.findByUsername(username).orElse(null);
        // 사용자 존재 여부에 관계없이 입력 가능한 비밀번호를 BCrypt로 검증합니다.
        String hash = user == null ? dummyPasswordHash : user.getPasswordHash();
        boolean matches = matchesPassword(password, hash);
        if (user == null || !matches) {
            loginAttempts.recordFailure(username);
            throw invalidCredentials();
        }
        loginAttempts.recordSuccess(username);
        return toDto(user);
    }

    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = access.require(userId);
        if (!validNewPassword(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "새 비밀번호는 8자 이상, 72바이트 이하로 입력해 주세요.");
        }

        String username = user.getUsername();
        loginAttempts.checkAllowed(username);
        String currentHash = user.getPasswordHash();
        if (!matchesPassword(currentPassword, currentHash)) {
            loginAttempts.recordFailure(username);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다.");
        }
        loginAttempts.recordSuccess(username);
        if (currentPassword.equals(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호와 다른 비밀번호를 입력해 주세요.");
        }
        if (users.updatePasswordHash(userId, currentHash, encoder.encode(newPassword)) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "계정 정보가 변경됐습니다. 다시 로그인해 주세요.");
        }
    }

    @Transactional
    public UserDto updateNickname(UUID userId, String value) {
        String nickname = value == null ? "" :
            Normalizer.normalize(value.strip(), Normalizer.Form.NFC);
        int length = nickname.codePointCount(0, nickname.length());
        if (length < 2 || length > 20 || nickname.isBlank() || nickname.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "닉네임을 2~20자로 입력해 주세요.");
        }
        if (users.updateNickname(userId, nickname) == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "닉네임을 변경할 수 없는 계정입니다.");
        }
        return me(userId);
    }

    public UserDto me(UUID userId) {
        return toDto(access.require(userId));
    }

    private static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getUsername(), user.getRole(), user.getNickname(),
            user.isBlocked(), user.getBlockedUntil());
    }

    private static boolean validUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    private static boolean validNewPassword(String password) {
        return fitsBcrypt(password) && password.length() >= MIN_PASSWORD_LENGTH;
    }

    private static boolean fitsBcrypt(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES;
    }

    private boolean matchesPassword(String password, String hash) {
        return fitsBcrypt(password) && encoder.matches(password, hash);
    }

    private static ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다.");
    }
}
