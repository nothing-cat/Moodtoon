package com.moodtoon.post;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostReviewWebtoons {
    private final JdbcTemplate jdbc;
    public PostReviewWebtoons(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Work(String id, String title, String thumbnailUrl) {}
    @Transactional(readOnly = true)
    public List<Work> list(Long postId) {
        return jdbc.query("""
            select w.id,w.title,w.thumbnail_url from public.post_review_webtoons r
            join public.webtoons w on w.id=r.webtoon_id where r.post_id=? order by r.position
            """, (row, index) -> new Work(row.getString(1), row.getString(2), row.getString(3)), postId);
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public void sync(Long postId, List<String> ids) {
        jdbc.queryForObject("select id from public.posts where id=? for update", Long.class, postId);
        jdbc.update("delete from public.post_review_webtoons where post_id=?", postId);
        for (int i = 0; i < ids.size(); i++) {
            jdbc.update("insert into public.post_review_webtoons(post_id,webtoon_id,position) values(?,?,?)", postId, ids.get(i), i);
        }
    }
}
