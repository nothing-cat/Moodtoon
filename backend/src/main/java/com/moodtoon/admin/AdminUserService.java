package com.moodtoon.admin;

import com.moodtoon.activity.ActivityLog;
import com.moodtoon.admin.AdminModels.BlockInput;
import com.moodtoon.admin.AdminModels.Member;
import com.moodtoon.common.AccessService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminUserService {
    private static final List<Integer> BLOCK_HOURS = List.of(1, 24, 168);

    private final AdminRepository adminData;
    private final AccessService access;
    private final ActivityLog activityLog;

    public AdminUserService(AdminRepository adminData, AccessService access, ActivityLog activityLog) {
        this.adminData = adminData;
        this.access = access;
        this.activityLog = activityLog;
    }

    @Transactional(readOnly = true)
    public List<Member> members(int page,
                                String username,
                                boolean blockedOnly,
                                UUID actorId) {
        access.requireAdmin(actorId);
        long offset = AdminPagination.offset(page);
        return adminData.members(username.strip(), blockedOnly, offset, AdminPagination.QUERY_LIMIT);
    }

    @Transactional
    public void blockMember(UUID id, BlockInput input, UUID actorId) {
        var admin = access.requireAdmin(actorId);
        if (input.blocked() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "차단 상태를 입력해 주세요.");
        }
        Integer hours = input.hours();
        if (hours != null && (!input.blocked() || !BLOCK_HOURS.contains(hours))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "차단 기간을 확인해 주세요.");
        }
        OffsetDateTime until = hours == null ? null : OffsetDateTime.now().plusHours(hours);
        int updated = adminData.updateMemberBlock(id, input.blocked(), until);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "관리할 수 있는 회원이 없습니다.");
        }
        activityLog.record(admin, input.blocked() ? ActivityLog.Action.BLOCK_USER : ActivityLog.Action.UNBLOCK_USER, id);
    }
}
