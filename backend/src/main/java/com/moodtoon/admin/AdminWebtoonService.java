package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.WebtoonEntry;
import com.moodtoon.admin.AdminModels.WebtoonInput;
import com.moodtoon.common.AccessService;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminWebtoonService {
    private final AdminRepository adminData;
    private final AccessService access;

    public AdminWebtoonService(AdminRepository adminData, AccessService access) {
        this.adminData = adminData;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<WebtoonEntry> webtoons(int page,
                                      String title,
                                      UUID actorId) {
        access.requireAdmin(actorId);
        long offset = AdminPagination.offset(page);
        return adminData.webtoons(title.strip(), offset, AdminPagination.QUERY_LIMIT);
    }

    @Transactional
    public Map<String, String> createWebtoon(WebtoonInput input, UUID actorId) {
        access.requireAdmin(actorId);
        String id = "manual-" + UUID.randomUUID();
        saveWebtoon(id, input, true);
        return Map.of("id", id);
    }

    @Transactional
    public void updateWebtoon(String id, WebtoonInput input,
                              UUID actorId) {
        access.requireAdmin(actorId);
        saveWebtoon(id, input, false);
    }

    @Transactional
    public void deleteWebtoon(String id, UUID actorId) {
        access.requireAdmin(actorId);
        if (!adminData.deleteWebtoon(id)) {
            throw webtoonNotFound();
        }
    }

    private void saveWebtoon(String id, WebtoonInput input, boolean create) {
        String title = AccessService.nonblank(input.title());
        String genre = AdminInput.optional(input.genreId());
        if (genre != null) {
            requireLookup(adminData.genreExists(genre));
        }
        var platforms = new LinkedHashSet<>(input.platformIds() == null ? List.of() : input.platformIds());
        for (String platform : platforms) {
            requireLookup(adminData.platformExists(platform));
        }

        WebtoonInput values = new WebtoonInput(title, AdminInput.optional(input.pictureWriter()),
            AdminInput.optional(input.storyWriter()), AdminInput.optional(input.description()), AdminInput.webUrl(input.thumbnailUrl()),
            genre, AdminInput.optional(input.ageRating()), input.platformIds());
        if (!adminData.saveWebtoon(id, values, platforms, create)) {
            throw webtoonNotFound();
        }
    }

    private static ResponseStatusException webtoonNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "웹툰을 찾을 수 없어요.");
    }

    private static void requireLookup(boolean exists) {
        if (!exists) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "장르 또는 플랫폼을 확인해 주세요.");
        }
    }
}
