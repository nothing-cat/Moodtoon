package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.Banner;
import com.moodtoon.common.AccessService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminBannerService {
    private final AdminRepository adminData;
    private final AccessService access;

    public AdminBannerService(AdminRepository adminData, AccessService access) {
        this.adminData = adminData;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Banner banner() {
        return adminData.banner();
    }

    public Banner updateBanner(Banner input, UUID actorId) {
        access.requireAdmin(actorId);
        Banner banner = validatedBanner(input);
        adminData.saveBanner(banner);
        return banner;
    }

    @Transactional(readOnly = true)
    public List<Banner> banners() {
        return adminData.banners();
    }

    @Transactional
    public List<Banner> updateBanners(List<Banner> input, UUID actorId) {
        access.requireAdmin(actorId);
        if (input.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "배너 항목을 확인해 주세요.");
        }
        List<Banner> banners = input.stream().map(AdminBannerService::validatedBanner).toList();

        adminData.replaceBanners(banners);
        return banners;
    }

    private static Banner validatedBanner(Banner input) {
        return new Banner(AdminInput.webUrl(AccessService.nonblank(input.imageUrl())),
            AccessService.nonblank(input.altText()), AdminInput.webUrl(input.linkUrl()));
    }
}
