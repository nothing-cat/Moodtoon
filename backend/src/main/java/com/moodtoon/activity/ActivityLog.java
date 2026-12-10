package com.moodtoon.activity;

import com.moodtoon.user.User;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityLog {
    private static final int PAGE_SIZE = 30;
    private final JdbcTemplate jdbc;

    public ActivityLog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public enum Action {
        CREATE_POST, UPDATE_POST, DELETE_POST,
        CREATE_POST_COMMENT, UPDATE_POST_COMMENT, DELETE_POST_COMMENT,
        CREATE_WEBTOON_COMMENT, UPDATE_WEBTOON_COMMENT, DELETE_WEBTOON_COMMENT,
        BLOCK_USER, UNBLOCK_USER
    }

    public record Entry(Long id, UUID actorId, String actorName, String actorRole,
                        String action, String targetId, OffsetDateTime createdAt) {}

    public record Page(List<Entry> items, boolean hasNext) {}

    // 호출자의 트랜잭션에 참여하므로 원래 작업이 롤백되면 로그도 함께 롤백된다.
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(User actor, Action action, Object targetId) {
        jdbc.update("""
            insert into public.activity_logs (actor_id, actor_name, actor_role, action, target_id)
            values (?, ?, ?, ?, ?)
            """, actor.getId(), actor.getDisplayName(), actor.getRole().name(), action.name(), targetId.toString());
    }

    public Page page(int page) {
        List<Entry> entries = jdbc.query("""
            select id, actor_id, actor_name, actor_role, action, target_id, created_at
            from public.activity_logs
            order by id desc
            limit ? offset ?
            """, (rs, row) -> new Entry(rs.getLong("id"), rs.getObject("actor_id", UUID.class),
                rs.getString("actor_name"), rs.getString("actor_role"), rs.getString("action"),
                rs.getString("target_id"), rs.getObject("created_at", OffsetDateTime.class)),
            PAGE_SIZE + 1, (long) page * PAGE_SIZE);
        boolean hasNext = entries.size() > PAGE_SIZE;
        return new Page(hasNext ? entries.subList(0, PAGE_SIZE) : entries, hasNext);
    }
}
