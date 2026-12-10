package com.moodtoon.admin;

import com.moodtoon.auth.SessionUser;
import com.moodtoon.common.AccessService;
import com.moodtoon.kmas.KmasImporter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AdminImportController {
    private final AccessService access;
    private final KmasImporter kmas;

    public AdminImportController(AccessService access, KmasImporter kmas) {
        this.access = access;
        this.kmas = kmas;
    }

    @GetMapping("/admin/webtoons/kmas-import")
    public KmasImporter.ImportStatus kmasStatus(HttpServletRequest request) {
        access.requireAdmin(SessionUser.id(request));
        return kmas.status();
    }

    @PostMapping("/admin/webtoons/kmas-import")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public KmasImporter.ImportStatus importFromKmas(HttpServletRequest request) {
        access.requireAdmin(SessionUser.id(request));
        return kmas.start();
    }
}
