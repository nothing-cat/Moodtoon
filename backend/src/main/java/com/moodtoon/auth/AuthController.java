package com.moodtoon.auth;
import com.moodtoon.user.*;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.UUID;
@RestController
@RequestMapping("/api")
public class AuthController {
    private static final String USERNAME_PATTERN = "[a-z0-9_]{4,20}";
    private final UserRepository users;
    private final LoginAttemptService loginAttempts;
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
    private final String dummyPasswordHash = encoder.encode(UUID.randomUUID().toString());

    public AuthController(UserRepository users, LoginAttemptService loginAttempts) {
        this.users = users;
        this.loginAttempts = loginAttempts;
    }
    public record Credentials(String username,String password){}
    public record UserDto(UUID id,String username,UserRole role,String nickname,boolean blocked,java.time.OffsetDateTime blockedUntil){}
    public record NicknameInput(String nickname){}
    public record PasswordInput(String currentPassword, String newPassword) {
        @Override
        public String toString() {
            return "PasswordInput[redacted]";
        }
    }
    private UserDto dto(User u){return new UserDto(u.getId(),u.getUsername(),u.getRole(),u.getNickname(),u.isBlocked(),u.getBlockedUntil());}
    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> signup(@RequestBody Credentials c){
        if(c.username()==null||!c.username().matches(USERNAME_PATTERN)||c.password()==null||c.password().length()<8||c.password().getBytes(StandardCharsets.UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"아이디 4~20자, 비밀번호 8자 이상(72바이트 이하)을 입력하세요.");
        if(users.existsByUsername(c.username()))throw new ResponseStatusException(HttpStatus.CONFLICT,"이미 존재하는 아이디입니다.");
        User u=new User();u.setUsername(c.username());u.setPasswordHash(encoder.encode(c.password()));users.save(u);return Map.of("message","가입 완료");
    }
    @PostMapping("/auth/login")
    public UserDto login(@RequestBody Credentials c,HttpServletRequest request){
        String username = c.username();
        if (username == null || !username.matches(USERNAME_PATTERN)) throw invalidCredentials();

        loginAttempts.checkAllowed(username);
        User u = users.findByUsername(username).orElse(null);
        String password = c.password();
        String hash = u == null ? dummyPasswordHash : u.getPasswordHash();
        boolean matches = password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72
            && encoder.matches(password, hash);
        if (u == null || !matches) {
            loginAttempts.recordFailure(username);
            throw invalidCredentials();
        }

        loginAttempts.recordSuccess(username);
        var previous=request.getSession(false);if(previous!=null)previous.invalidate();
        request.getSession(true).setAttribute(SessionUser.KEY,u.getId());return dto(u);
    }

    private static ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다.");
    }
    @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request){var session=request.getSession(false);if(session!=null)session.invalidate();}
    @PutMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody PasswordInput input, HttpServletRequest request) {
        var session = request.getSession(false);
        UUID id = SessionUser.require(request);
        User user = users.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."));
        String newPassword = input.newPassword();
        if (newPassword == null || newPassword.length() < 8 || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "새 비밀번호는 8자 이상, 72바이트 이하로 입력해 주세요.");
        }

        String username = user.getUsername();
        loginAttempts.checkAllowed(username);
        String currentPassword = input.currentPassword();
        String currentHash = user.getPasswordHash();
        if (currentPassword == null || currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(currentPassword, currentHash)) {
            loginAttempts.recordFailure(username);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다.");
        }
        loginAttempts.recordSuccess(username);
        if (currentPassword.equals(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호와 다른 비밀번호를 입력해 주세요.");
        }
        if (users.updatePasswordHash(id, currentHash, encoder.encode(newPassword)) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "계정 정보가 변경됐습니다. 다시 로그인해 주세요.");
        }
        try {
            session.invalidate();
        } catch (IllegalStateException ignored) {
            // A concurrent logout may already have invalidated this session.
        }
    }

    @PutMapping("/users/me/nickname")
    @Transactional
    public UserDto updateNickname(@RequestBody NicknameInput input, HttpServletRequest request) {
        UUID id = SessionUser.require(request);
        String nickname = input.nickname() == null ? "" :
            java.text.Normalizer.normalize(input.nickname().strip(), java.text.Normalizer.Form.NFC);
        int length = nickname.codePointCount(0, nickname.length());
        if (length < 2 || length > 20 || nickname.isBlank() || nickname.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "닉네임을 2~20자로 입력해 주세요.");
        }
        if (users.updateNickname(id, nickname) == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "닉네임을 변경할 수 없는 계정입니다.");
        }
        return me(request);
    }
    @GetMapping("/users/me")
    public UserDto me(HttpServletRequest request){return dto(users.findById(SessionUser.require(request)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"로그인이 필요합니다.")));}
}
