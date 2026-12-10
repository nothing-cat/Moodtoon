package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.Banner;
import com.moodtoon.auth.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AdminBannerController {
    private final AdminBannerService admin;

    public AdminBannerController(AdminBannerService admin) {
        this.admin = admin;
    }

    @GetMapping("/banner")
    public Banner banner() {
        return admin.banner();
    }

    @PutMapping("/admin/banner")
    public Banner updateBanner(@RequestBody Banner input, HttpServletRequest request) {
        return admin.updateBanner(input, SessionUser.id(request));
    }

    @GetMapping("/banners")
    public List<Banner> banners() {
        return admin.banners();
    }

    @PutMapping("/admin/banners")
    public List<Banner> updateBanners(@RequestBody List<Banner> input, HttpServletRequest request) {
        return admin.updateBanners(input, SessionUser.id(request));
    }
}
