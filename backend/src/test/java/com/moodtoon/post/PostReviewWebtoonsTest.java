package com.moodtoon.post;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class PostReviewWebtoonsTest {
    @Test void linksPreserveOrderRollbackAndCascade() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        jdbc.execute("create table posts(id bigint primary key)");
        jdbc.execute("create table webtoons(id varchar primary key, title varchar, thumbnail_url varchar)");
        jdbc.execute("create table post_review_webtoons(post_id bigint references posts(id) on delete cascade, webtoon_id varchar references webtoons(id) on delete cascade, position smallint, primary key(post_id,webtoon_id))");
        jdbc.update("insert into posts values(1)");
        jdbc.update("insert into webtoons values('a','A',null),('b','B',null)");
        var service = new PostReviewWebtoons(jdbc);
        tx.executeWithoutResult(status -> service.sync(1L, List.of("b", "a")));
        assertEquals(List.of("b", "a"), service.list(1L).stream().map(PostReviewWebtoons.Work::id).toList());
        assertThrows(RuntimeException.class, () -> tx.executeWithoutResult(status -> service.sync(1L, List.of("a", "missing"))));
        assertEquals(2, service.list(1L).size());
        tx.executeWithoutResult(status -> service.sync(1L, List.of("a")));
        assertEquals("a", service.list(1L).getFirst().id());
        jdbc.update("delete from posts where id=1");
        assertTrue(service.list(1L).isEmpty());
    }
}
