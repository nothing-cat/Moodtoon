package com.moodtoon.common;

import com.moodtoon.user.User;
import com.moodtoon.user.UserRepository;
import com.moodtoon.user.UserRole;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccessService {
    private final UserRepository users;

    public AccessService(UserRepository users) {
        this.users = users;
    }

    public User require(UUID id) {
        if (id == null) {
            throw loginRequired();
        }

        return users.findById(id).orElseThrow(AccessService::loginRequired);
    }

    public static ResponseStatusException loginRequired() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }

    public User requireAdmin(UUID id) {
        User user = require(id);
        if (user.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 권한이 필요합니다.");
        }
        return user;
    }

    public User requireContentWriter(UUID id) {
        User user = require(id);
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "차단 기간에는 글과 댓글을 작성하거나 수정할 수 없습니다.");
        }
        return user;
    }

    public void owner(User actor, User owner, boolean allowAdmin) {
        boolean isOwner = actor.getId().equals(owner.getId());
        if (!isOwner && !(allowAdmin && actor.getRole() == UserRole.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한이 없습니다.");
        }
    }

    public static String nonblank(String value) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "필수 항목을 입력하세요.");
        }
        return value.trim();
    }
}
