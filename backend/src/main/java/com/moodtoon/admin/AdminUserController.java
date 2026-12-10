package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.BlockInput;
import com.moodtoon.admin.AdminModels.Member;
import com.moodtoon.auth.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AdminUserController {
    private final AdminUserService admin;

    public AdminUserController(AdminUserService admin) {
        this.admin = admin;
    }

    @GetMapping("/admin/users")
    public List<Member> members(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "") String username,
                                @RequestParam(defaultValue = "false") boolean blockedOnly,
                                HttpServletRequest request) {
        return admin.members(page, username, blockedOnly, SessionUser.id(request));
    }

    @PutMapping("/admin/users/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockMember(@PathVariable UUID id, @RequestBody BlockInput input, HttpServletRequest request) {
        admin.blockMember(id, input, SessionUser.id(request));
    }
}
