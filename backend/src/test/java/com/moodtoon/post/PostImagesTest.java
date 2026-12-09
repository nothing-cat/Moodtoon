package com.moodtoon.post;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

class PostImagesTest {
    JdbcTemplate jdbc;
    PostImages images;
    TransactionTemplate tx;
    @BeforeEach void setup() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(source);
        tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        jdbc.execute("create table posts(id bigint primary key)");
        jdbc.execute("create table post_images(id uuid primary key, post_id bigint references posts(id) on delete cascade, position smallint, content_type varchar, data bytea)");
        jdbc.update("insert into posts values(1),(2)");
        images = new PostImages(jdbc);
    }
    MockMultipartFile png() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("images", "sample.png", "image/png", out.toByteArray());
    }
    @Test void storesReplacesAndDeletesWithParent() throws Exception {
        var prepared = images.prepare(List.of(png(), png()));
        tx.executeWithoutResult(s -> images.sync(1L, List.of(), prepared));
        var first = images.list(1L).getFirst().id();
        assertArrayEquals(prepared.getFirst().bytes(), images.get(1L, first).bytes());
        assertThrows(ResponseStatusException.class, () -> images.get(2L, first));
        tx.executeWithoutResult(s -> images.sync(1L, List.of(first), prepared.subList(0, 1)));
        assertEquals(2, images.list(1L).size());
        assertEquals(first, images.list(1L).getFirst().id());
        jdbc.update("delete from posts where id=1");
        assertTrue(images.list(1L).isEmpty());
    }
    @Test void transactionRollbackAndForeignAttachmentAreRejected() throws Exception {
        var prepared = images.prepare(List.of(png()));
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(s -> {
            images.sync(1L, List.of(), prepared);
            throw new IllegalStateException("simulate later failure");
        }));
        assertTrue(images.list(1L).isEmpty());
        tx.executeWithoutResult(s -> images.sync(2L, List.of(), prepared));
        var foreign = images.list(2L).getFirst().id();
        assertThrows(ResponseStatusException.class, () -> tx.executeWithoutResult(s -> images.sync(1L, List.of(foreign), List.of())));
        assertEquals(1, images.list(2L).size());
    }
    @Test void enforcesCombinedLimitAndLegacyRetention() throws Exception {
        var prepared = images.prepare(List.of(png(), png(), png()));
        tx.executeWithoutResult(s -> images.sync(1L, List.of(), prepared));
        tx.executeWithoutResult(s -> images.sync(1L, null, List.of()));
        assertThrows(ResponseStatusException.class, () -> tx.executeWithoutResult(s -> images.sync(1L, null, prepared.subList(0, 1))));
        assertEquals(3, images.list(1L).size());
    }
    @Test void rejectsDisguisedEmptyOversizeAndTooManyFiles() throws Exception {
        assertThrows(ResponseStatusException.class, () -> images.prepare(List.of(new MockMultipartFile("images", "fake.png", "image/png", "<svg/>".getBytes()))));
        assertThrows(ResponseStatusException.class, () -> images.prepare(List.of(new MockMultipartFile("images", new byte[0]))));
        assertThrows(ResponseStatusException.class, () -> images.prepare(List.of(new MockMultipartFile("images", new byte[PostImages.MAX_BYTES + 1]))));
        var file = png();
        assertThrows(ResponseStatusException.class, () -> images.prepare(List.of(file, file, file, file)));
    }
}
