package com.moodtoon.activity;

import com.moodtoon.auth.SessionUser;
import com.moodtoon.common.AccessService;
import com.moodtoon.user.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ActivityLogController {
    private final AccessService access;
    private final ActivityLog activityLog;

    public ActivityLogController(AccessService access, ActivityLog activityLog) {
        this.access = access;
        this.activityLog = activityLog;
    }

    @GetMapping("/api/admin/activity-logs")
    public ActivityLog.Page list(@RequestParam(defaultValue = "0") int page, HttpServletRequest request) {
        if (access.require(SessionUser.require(request)).getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 권한이 필요합니다.");
        }
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호를 확인해 주세요.");
        }
        return activityLog.page(page);
    }
}
