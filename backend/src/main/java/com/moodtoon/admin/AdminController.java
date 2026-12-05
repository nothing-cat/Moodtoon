package com.moodtoon.admin;

import com.moodtoon.auth.SessionUser;
import com.moodtoon.common.AccessService;
import com.moodtoon.activity.ActivityLog;
import com.moodtoon.kmas.KmasImporter;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AdminController {
    private final JdbcTemplate jdbc;
    private final AccessService access;
    private final KmasImporter kmas;

    private final ActivityLog activityLog;

    public AdminController(JdbcTemplate jdbc, AccessService access, KmasImporter kmas, ActivityLog activityLog) {
        this.jdbc = jdbc;
        this.access = access;
        this.kmas = kmas;
        this.activityLog = activityLog;
    }

    @GetMapping("/admin/webtoons/kmas-import")
    public KmasImporter.ImportStatus kmasStatus(HttpServletRequest request) {
        requireAdmin(request);
        return kmas.status();
    }

    @PostMapping("/admin/webtoons/kmas-import")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public KmasImporter.ImportStatus importFromKmas(HttpServletRequest request) {
        requireAdmin(request);
        return kmas.start();
    }

    public record WebtoonInput(String title, String pictureWriter, String storyWriter,
                              String description, String thumbnailUrl, String genreId,
                              String ageRating, List<String> platformIds) {}
    public record WebtoonEntry(String id, String title, String pictureWriter, String storyWriter,
                               String description, String thumbnailUrl, String genreId,
                               String ageRating, List<String> platformIds) {}
    public record Member(UUID id, String username, String role, boolean blocked, OffsetDateTime blockedUntil) {}
    public record BlockInput(Boolean blocked, Integer hours) {}
    public record Banner(String imageUrl, String altText, String linkUrl) {}

    @GetMapping("/admin/webtoons")
    public List<WebtoonEntry> webtoons(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "") String title,
                                      HttpServletRequest request) {
        requireAdmin(request);
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호를 확인해 주세요.");
        return jdbc.query("""
            select w.id, w.title, w.picture_writer, w.story_writer, w.description,
                   w.thumbnail_url, w.genre_id, w.age_rating,
                   array(select wp.platform_id from public.webtoon_platforms wp
                         where wp.webtoon_id=w.id order by wp.platform_id) as platform_ids
            from public.webtoons w
            where strpos(lower(w.title), lower(?)) > 0
            order by w.title, w.id limit 31 offset ?
            """, (row, index) -> new WebtoonEntry(row.getString("id"), row.getString("title"),
            row.getString("picture_writer"), row.getString("story_writer"), row.getString("description"),
            row.getString("thumbnail_url"), row.getString("genre_id"), row.getString("age_rating"),
            List.of((String[]) row.getArray("platform_ids").getArray())), title.strip(), 30L * page);
    }

    @PostMapping("/admin/webtoons")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, String> createWebtoon(@RequestBody WebtoonInput input, HttpServletRequest request) {
        requireAdmin(request);
        String id = "manual-" + UUID.randomUUID();
        saveWebtoon(id, input, true);
        return Map.of("id", id);
    }

    @PutMapping("/admin/webtoons/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateWebtoon(@PathVariable String id, @RequestBody WebtoonInput input,
                              HttpServletRequest request) {
        requireAdmin(request);
        saveWebtoon(id, input, false);
    }

    @DeleteMapping("/admin/webtoons/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWebtoon(@PathVariable String id, HttpServletRequest request) {
        requireAdmin(request);
        if (jdbc.queryForList("select id from public.webtoons where id=? for update", String.class, id).isEmpty()) {
            throw webtoonNotFound();
        }
        jdbc.update("update public.posts set webtoon_id=null where webtoon_id=?", id);
        jdbc.update("""
            delete from public.comment_likes
            where comment_id in (select id from public.comments where webtoon_id=?)
            """, id);
        jdbc.update("delete from public.comments where webtoon_id=?", id);
        jdbc.update("delete from public.favorite_webtoons where webtoon_id=?", id);
        jdbc.update("delete from public.webtoon_platforms where webtoon_id=?", id);
        jdbc.update("delete from public.webtoons where id=?", id);
    }

    private void saveWebtoon(String id, WebtoonInput input, boolean create) {
        String title = AccessService.nonblank(input.title());
        String genre = optional(input.genreId());
        if (genre != null) requireLookup("select exists(select 1 from public.genres where id=?)", genre);
        var platforms = new LinkedHashSet<>(input.platformIds() == null ? List.of() : input.platformIds());
        for (String platform : platforms) {
            requireLookup("select exists(select 1 from public.platforms where id=?)", platform);
        }

        String sql = create ? """
            insert into public.webtoons
                (title, picture_writer, story_writer, description, thumbnail_url, genre_id, age_rating, id)
            values (?, ?, ?, ?, ?, ?, ?, ?)
            """ : """
            update public.webtoons set title=?, picture_writer=?, story_writer=?, description=?,
                thumbnail_url=?, genre_id=?, age_rating=? where id=?
            """;
        int updated = jdbc.update(sql, title, optional(input.pictureWriter()),
            optional(input.storyWriter()), optional(input.description()), webUrl(input.thumbnailUrl()),
            genre, optional(input.ageRating()), id);
        if (updated == 0) throw webtoonNotFound();
        if (!create) jdbc.update("delete from public.webtoon_platforms where webtoon_id=?", id);
        for (String platform : platforms) {
            jdbc.update("insert into public.webtoon_platforms (webtoon_id, platform_id) values (?, ?)", id, platform);
        }
    }

    private static ResponseStatusException webtoonNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "웹툰을 찾을 수 없어요.");
    }

    @GetMapping("/admin/users")
    public List<Member> members(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "") String username,
                                @RequestParam(defaultValue = "false") boolean blockedOnly,
                                HttpServletRequest request) {
        requireAdmin(request);
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호를 확인해 주세요.");
        return jdbc.query("""
            select id, username, role, blocked_until, blocked
            from (
                select id, username, role, blocked_until,
                    is_blocked and (blocked_until is null or blocked_until > now()) as blocked
                from public.users where strpos(username, ?) > 0
            ) members
            where not ? or blocked order by username limit 31 offset ?
            """, (row, index) -> new Member(row.getObject("id", UUID.class), row.getString("username"),
            row.getString("role"), row.getBoolean("blocked"), row.getObject("blocked_until", OffsetDateTime.class)),
            username.strip(), blockedOnly, 30L * page);
    }

    @PutMapping("/admin/users/{id}/block")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockMember(@PathVariable UUID id, @RequestBody BlockInput input, HttpServletRequest request) {
        var admin = access.require(SessionUser.require(request));
        requireAdmin(admin);
        if (input.blocked() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "차단 상태를 입력해 주세요.");
        Integer hours = input.hours();
        if (hours != null && (!input.blocked() || !List.of(1, 24, 168).contains(hours))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "차단 기간을 확인해 주세요.");
        }
        OffsetDateTime until = hours == null ? null : OffsetDateTime.now().plusHours(hours);
        int updated = jdbc.update(
            "update public.users set is_blocked=?, blocked_until=? where id=? and role='USER'",
            input.blocked(), until, id);
        if (updated == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "관리할 수 있는 회원이 없습니다.");
        activityLog.record(admin, input.blocked() ? ActivityLog.Action.BLOCK_USER : ActivityLog.Action.UNBLOCK_USER, id);
    }

    @GetMapping("/banner")
    public Banner banner() {
        return jdbc.query("select image_url, alt_text, link_url from public.banners where id=1",
            (row, index) -> new Banner(row.getString(1), row.getString(2), row.getString(3)))
            .stream().findFirst().orElse(null);
    }

    @PutMapping("/admin/banner")
    public Banner updateBanner(@RequestBody Banner input, HttpServletRequest request) {
        requireAdmin(request);
        Banner banner = validatedBanner(input);
        jdbc.update("""
            insert into public.banners (id, image_url, alt_text, link_url) values (1, ?, ?, ?)
            on conflict (id) do update set image_url=excluded.image_url, alt_text=excluded.alt_text,
                link_url=excluded.link_url, updated_at=now()
            """, banner.imageUrl(), banner.altText(), banner.linkUrl());
        return banner;
    }

    @GetMapping("/banners")
    public List<Banner> banners() {
        return jdbc.query("select image_url, alt_text, link_url from public.banners order by id",
            (row, index) -> new Banner(row.getString(1), row.getString(2), row.getString(3)));
    }

    @PutMapping("/admin/banners")
    @Transactional
    public List<Banner> updateBanners(@RequestBody List<Banner> input, HttpServletRequest request) {
        requireAdmin(request);
        if (input.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "배너 항목을 확인해 주세요.");
        }
        List<Banner> banners = input.stream().map(AdminController::validatedBanner).toList();

        // 목록 전체를 교체하므로 다른 저장 요청과 배너 순서가 섞이지 않게 합니다.
        jdbc.execute("lock table public.banners in share row exclusive mode");
        jdbc.update("delete from public.banners");
        for (int index = 0; index < banners.size(); index++) {
            Banner banner = banners.get(index);
            jdbc.update("insert into public.banners (id, image_url, alt_text, link_url) values (?, ?, ?, ?)",
                index + 1, banner.imageUrl(), banner.altText(), banner.linkUrl());
        }
        return banners;
    }

    private static Banner validatedBanner(Banner input) {
        return new Banner(webUrl(AccessService.nonblank(input.imageUrl())),
            AccessService.nonblank(input.altText()), webUrl(input.linkUrl()));
    }

    private void requireAdmin(HttpServletRequest request) {
        requireAdmin(access.require(SessionUser.require(request)));
    }

    private void requireAdmin(com.moodtoon.user.User user) {
        if (user.getRole() != com.moodtoon.user.UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 권한이 필요합니다.");
        }
    }

    private void requireLookup(String sql, String id) {
        if (!Boolean.TRUE.equals(jdbc.queryForObject(sql, Boolean.class, id))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "장르 또는 플랫폼을 확인해 주세요.");
        }
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String webUrl(String value) {
        String url = optional(value);
        if (url == null) return null;
        try {
            URI uri = URI.create(url);
            if (uri.getHost() != null && uri.getUserInfo() == null &&
                ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) return url;
        } catch (IllegalArgumentException ignored) {
            // Invalid URI syntax is reported as a bad request below.
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "http 또는 https 주소를 입력해 주세요.");
    }
}
