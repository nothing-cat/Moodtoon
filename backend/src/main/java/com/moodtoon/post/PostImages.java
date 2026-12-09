package com.moodtoon.post;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PostImages {
    public static final int MAX_COUNT = 3;
    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final long MAX_PIXELS = 12_000_000;
    private final JdbcTemplate jdbc;

    public PostImages(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Attachment(UUID id, String url) {}
    public record Image(String contentType, byte[] bytes) {}

    public List<Image> prepare(List<MultipartFile> files) {
        if (files == null) return List.of();
        if (files.size() > MAX_COUNT) throw invalid("이미지는 최대 3장까지 첨부할 수 있습니다.");
        List<Image> result = new ArrayList<>();
        for (MultipartFile file : files) result.add(decode(file));
        return result;
    }

    private Image decode(MultipartFile file) {
        if (file.isEmpty()) throw invalid("빈 이미지 파일은 첨부할 수 없습니다.");
        if (file.getSize() > MAX_BYTES) throw tooLarge();
        // 파일 이름과 클라이언트 MIME을 신뢰하지 않고 실제 이미지 내용을 검사합니다.
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(file.getBytes()))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid("JPG 또는 PNG 이미지 파일을 선택해 주세요.");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png")) throw invalid("JPG 또는 PNG 이미지만 첨부할 수 있습니다.");
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > MAX_PIXELS) {
                    throw invalid("이미지 해상도는 1,200만 화소 이하여야 합니다.");
                }
                BufferedImage image = reader.read(0);
                var output = new ByteArrayOutputStream();
                // 재인코딩하여 메타데이터와 이미지 뒤에 덧붙은 내용을 저장하지 않습니다.
                if (!ImageIO.write(image, format, output)) throw invalid("이미지를 처리할 수 없습니다.");
                if (output.size() > MAX_BYTES) throw tooLarge();
                return new Image("image/" + format, output.toByteArray());
            } finally { reader.dispose(); }
        } catch (IOException | IllegalArgumentException e) {
            throw invalid("손상된 이미지이거나 지원하지 않는 파일입니다.");
        }
    }

    @Transactional(readOnly = true)
    public List<Attachment> list(Long postId) {
        return jdbc.query("select id from public.post_images where post_id=? order by position, id",
            (row, index) -> {
                UUID id = row.getObject(1, UUID.class);
                return new Attachment(id, "/api/posts/" + postId + "/images/" + id);
            }, postId);
    }

    // 게시글 저장·로그와 같은 트랜잭션에서만 실행합니다. 취소한 폼은 업로드하지 않습니다.
    @Transactional(propagation = Propagation.MANDATORY)
    public void sync(Long postId, List<UUID> retainedIds, List<Image> added) {
        jdbc.queryForObject("select id from public.posts where id=? for update", Long.class, postId);
        List<UUID> current = list(postId).stream().map(Attachment::id).toList();
        List<UUID> kept = retainedIds == null ? current : retainedIds;
        if (new HashSet<>(kept).size() != kept.size() || !current.containsAll(kept)) {
            throw invalid("첨부 이미지가 변경됐습니다. 글을 다시 열어 확인해 주세요.");
        }
        if (kept.size() + added.size() > MAX_COUNT) throw invalid("이미지는 최대 3장까지 첨부할 수 있습니다.");
        for (UUID id : current) {
            if (!kept.contains(id)) jdbc.update("delete from public.post_images where post_id=? and id=?", postId, id);
        }
        // 유지 이미지 다음에 새 이미지를 배치합니다.
        for (int i = 0; i < kept.size(); i++) {
            jdbc.update("update public.post_images set position=? where post_id=? and id=?", i, postId, kept.get(i));
        }
        for (int i = 0; i < added.size(); i++) {
            Image image = added.get(i);
            jdbc.update("insert into public.post_images(id,post_id,position,content_type,data) values (?,?,?,?,?)",
                UUID.randomUUID(), postId, kept.size() + i, image.contentType(), image.bytes());
        }
    }

    @Transactional(readOnly = true)
    public Image get(Long postId, UUID imageId) {
        return jdbc.query("select content_type,data from public.post_images where post_id=? and id=?",
            (row, index) -> new Image(row.getString(1), row.getBytes(2)), postId, imageId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "이미지가 없습니다."));
    }

    private static ResponseStatusException invalid(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException tooLarge() { return new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "이미지는 처리 후 크기를 포함해 장당 2MB 이하여야 합니다."); }
}
