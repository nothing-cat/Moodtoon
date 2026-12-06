package com.moodtoon.admin;

import com.moodtoon.admin.AdminModels.Banner;
import com.moodtoon.admin.AdminModels.Member;
import com.moodtoon.admin.AdminModels.WebtoonEntry;
import com.moodtoon.admin.AdminModels.WebtoonInput;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminRepository {
    private final JdbcTemplate jdbc;

    public AdminRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<WebtoonEntry> webtoons(String title, long offset, int limit) {
        return jdbc.query("""
            select w.id, w.title, w.picture_writer, w.story_writer, w.description,
                   w.thumbnail_url, w.genre_id, w.age_rating,
                   array(select wp.platform_id from public.webtoon_platforms wp
                         where wp.webtoon_id=w.id order by wp.platform_id) as platform_ids
            from public.webtoons w
            where strpos(lower(w.title), lower(?)) > 0
            order by w.title, w.id limit ? offset ?
            """, (row, index) -> new WebtoonEntry(row.getString("id"), row.getString("title"),
            row.getString("picture_writer"), row.getString("story_writer"), row.getString("description"),
            row.getString("thumbnail_url"), row.getString("genre_id"), row.getString("age_rating"),
            List.of((String[]) row.getArray("platform_ids").getArray())), title, limit, offset);
    }

    boolean deleteWebtoon(String id) {
        if (jdbc.queryForList("select id from public.webtoons where id=? for update", String.class, id).isEmpty()) {
            return false;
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
        return true;
    }

    boolean saveWebtoon(String id, WebtoonInput values, Set<String> platforms, boolean create) {
        String sql = create ? """
            insert into public.webtoons
                (title, picture_writer, story_writer, description, thumbnail_url, genre_id, age_rating, id)
            values (?, ?, ?, ?, ?, ?, ?, ?)
            """ : """
            update public.webtoons set title=?, picture_writer=?, story_writer=?, description=?,
                thumbnail_url=?, genre_id=?, age_rating=? where id=?
            """;
        int updated = jdbc.update(sql, values.title(), values.pictureWriter(),
            values.storyWriter(), values.description(), values.thumbnailUrl(), values.genreId(), values.ageRating(), id);
        if (updated == 0) {
            return false;
        }
        if (!create) {
            jdbc.update("delete from public.webtoon_platforms where webtoon_id=?", id);
        }
        for (String platform : platforms) {
            jdbc.update("insert into public.webtoon_platforms (webtoon_id, platform_id) values (?, ?)", id, platform);
        }
        return true;
    }

    List<Member> members(String username, boolean blockedOnly, long offset, int limit) {
        return jdbc.query("""
            select id, username, role, blocked_until, blocked
            from (
                select id, username, role, blocked_until,
                    is_blocked and (blocked_until is null or blocked_until > now()) as blocked
                from public.users where strpos(username, ?) > 0
            ) members
            where not ? or blocked order by username limit ? offset ?
            """, (row, index) -> new Member(row.getObject("id", UUID.class), row.getString("username"),
            row.getString("role"), row.getBoolean("blocked"), row.getObject("blocked_until", OffsetDateTime.class)),
            username, blockedOnly, limit, offset);
    }

    int updateMemberBlock(UUID id, boolean blocked, OffsetDateTime until) {
        return jdbc.update(
            "update public.users set is_blocked=?, blocked_until=? where id=? and role='USER'",
            blocked, until, id);
    }

    Banner banner() {
        return jdbc.query("select image_url, alt_text, link_url from public.banners where id=1",
            (row, index) -> new Banner(row.getString(1), row.getString(2), row.getString(3)))
            .stream().findFirst().orElse(null);
    }

    void saveBanner(Banner banner) {
        jdbc.update("""
            insert into public.banners (id, image_url, alt_text, link_url) values (1, ?, ?, ?)
            on conflict (id) do update set image_url=excluded.image_url, alt_text=excluded.alt_text,
                link_url=excluded.link_url, updated_at=now()
            """, banner.imageUrl(), banner.altText(), banner.linkUrl());
    }

    List<Banner> banners() {
        return jdbc.query("select image_url, alt_text, link_url from public.banners order by id",
            (row, index) -> new Banner(row.getString(1), row.getString(2), row.getString(3)));
    }

    void replaceBanners(List<Banner> banners) {
        // 목록 전체를 교체하므로 다른 저장 요청과 배너 순서가 섞이지 않게 합니다.
        jdbc.execute("lock table public.banners in share row exclusive mode");
        jdbc.update("delete from public.banners");
        for (int index = 0; index < banners.size(); index++) {
            Banner banner = banners.get(index);
            jdbc.update("insert into public.banners (id, image_url, alt_text, link_url) values (?, ?, ?, ?)",
                index + 1, banner.imageUrl(), banner.altText(), banner.linkUrl());
        }
    }

    boolean genreExists(String id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from public.genres where id=?)", Boolean.class, id));
    }

    boolean platformExists(String id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from public.platforms where id=?)", Boolean.class, id));
    }
}
