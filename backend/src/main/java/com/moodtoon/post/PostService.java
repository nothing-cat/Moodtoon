package com.moodtoon.post;
import com.moodtoon.common.AccessService;
import com.moodtoon.activity.ActivityLog;
import com.moodtoon.user.*;
import com.moodtoon.webtoon.WebtoonService;
import com.moodtoon.postcomment.PostCommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
@Service
@Transactional
public class PostService {
    private final PostRepository posts;
    private final PostLikeRepository likes;
    private final PostCommentRepository comments;
    private final AccessService access;
    private final WebtoonService webtoons;
    private final JdbcTemplate jdbc;
    private final ActivityLog activityLog;
    private final PostImages images;
    private final PostReviewWebtoons reviewWebtoons;

    public PostService(PostRepository posts, PostLikeRepository likes, PostCommentRepository comments,
                       AccessService access, WebtoonService webtoons, JdbcTemplate jdbc, ActivityLog activityLog, PostImages images, PostReviewWebtoons reviewWebtoons) {
        this.posts = posts;
        this.likes = likes;
        this.comments = comments;
        this.access = access;
        this.webtoons = webtoons;
        this.jdbc = jdbc;
        this.activityLog = activityLog;
        this.images = images;
        this.reviewWebtoons = reviewWebtoons;
    }

    public record PostDto(Long id, UUID userId, String username, String webtoonId, String webtoonTitle,
                          PostCategory category,
                          String title, String content, long viewCount, long likeCount, long commentCount,
                          boolean isLiked, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                          String webtoonThumbnailUrl, List<PostImages.Attachment> images, List<PostReviewWebtoons.Work> webtoons) {}
    public record Input(PostCategory category, String title, String content, String webtoonId, List<UUID> retainedImageIds, List<String> webtoonIds) {
        public Input(PostCategory category, String title, String content, String webtoonId) {
            this(category, title, content, webtoonId, null, null);
        }
    }
    public record PostPage(List<PostDto> items, int page, boolean hasNext) {}

    public Post require(Long id) {
        return posts.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글이 없습니다."));
    }

    public PostDto dto(Post post, UUID viewer) {
        Long id = post.getId();
        var webtoon = post.getWebtoon();
        return new PostDto(id, post.getUser().getId(), post.getUser().getDisplayName(),
            webtoon == null ? null : webtoon.getId(), webtoon == null ? null : webtoon.getTitle(),
            post.getCategory(),
            post.getTitle(), post.getContent(), post.getViewCount(), likes.countByPost_Id(id),
            comments.countByPost_Id(id), viewer != null && likes.existsByPost_IdAndUser_Id(id, viewer),
            post.getCreatedAt(), post.getUpdatedAt(), webtoon == null ? null : webtoon.getThumbnailUrl(), images.list(id), reviewWebtoons.list(id));
    }

    @Transactional(readOnly = true)
    public PostDto get(Long id, UUID viewer) {
        return dto(require(id), viewer);
    }

    @Transactional(readOnly = true)
    public List<PostDto> list(PostCategory category, boolean popular, UUID viewer) {
        return queryList(category, popular, false, viewer, null, 0);
    }

    @Transactional(readOnly = true)
    public PostPage page(PostCategory category, boolean popular, boolean excludeNotices,
                         UUID viewer, int page, int size) {
        if (page < 1 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 또는 글 개수를 확인해 주세요.");
        }
        // Read one extra row to decide whether the next page exists without a separate COUNT query.
        List<PostDto> rows = queryList(category, popular, excludeNotices, viewer, size + 1,
            (page - 1L) * size);
        boolean hasNext = rows.size() > size;
        return new PostPage(hasNext ? List.copyOf(rows.subList(0, size)) : rows, page, hasNext);
    }

    private List<PostDto> queryList(PostCategory category, boolean popular, boolean excludeNotices,
                                    UUID viewer, Integer limit, long offset) {
        String categoryName = category == null ? null : category.name();
        // Only popular ordering needs like counts before selecting a page.
        String rank = popular
            ? "(select count(*) from public.post_likes where post_id = p.id)"
            : "case when p.category = 'NOTICE' then 1 else 0 end";
        String likesColumn = popular ? "p.rank" :
            "(select count(*) from public.post_likes where post_id = p.id)";
        return jdbc.query("""
            with selected as (
                select p.*, %s as rank
                from public.posts p
                where (?::text is null or p.category = ?)
                  and (not ? or p.category <> 'NOTICE')
                order by rank desc, p.id desc
                limit ? offset ?
            )
            select p.id, p.user_id, u.nickname,
                   p.webtoon_id, w.title as webtoon_title, p.category, p.title, p.content, p.view_count,
                   %s as like_count,
                   (select count(*) from public.post_comments where post_id = p.id) as comment_count,
                   exists(select 1 from public.post_likes where post_id = p.id and user_id = ?) as liked,
                   p.created_at, p.updated_at
            from selected p join public.users u on u.id = p.user_id
            left join public.webtoons w on w.id = p.webtoon_id
            order by p.rank desc, p.id desc
            """.formatted(rank, likesColumn), POST_ROW, categoryName, categoryName, excludeNotices,
            limit, offset, viewer);
    }

    private static final RowMapper<PostDto> POST_ROW = (row, index) -> {
        UUID authorId = row.getObject("user_id", UUID.class);
        return new PostDto(row.getLong("id"), authorId, User.displayName(authorId, row.getString("nickname")),
            row.getString("webtoon_id"), row.getString("webtoon_title"),
            PostCategory.valueOf(row.getString("category")),
            row.getString("title"), row.getString("content"), row.getLong("view_count"),
            row.getLong("like_count"), row.getLong("comment_count"), row.getBoolean("liked"),
            row.getObject("created_at", OffsetDateTime.class), row.getObject("updated_at", OffsetDateTime.class), null, List.of(), List.of());
    };

    @Transactional(readOnly = true)
    public List<PostDto> reviews(String webtoonId, UUID viewer) {
        return posts.findReviewsForWebtoon(webtoonId)
            .stream().map(post -> dto(post, viewer)).toList();
    }

    @Transactional(readOnly = true)
    public List<PostDto> mine(UUID viewer) {
        access.require(viewer);
        return posts.findByUser_IdOrderByCreatedAtDesc(viewer, Pageable.unpaged()).stream()
            .map(post -> dto(post, viewer)).toList();
    }

    private List<String> apply(Post post, Input input, User user) {
        if (input.category() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "게시판을 선택하세요.");
        }
        if (input.category() == PostCategory.NOTICE && user.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 공지를 작성할 수 있습니다.");
        }
        post.setCategory(input.category());
        post.setTitle(AccessService.nonblank(input.title()));
        post.setContent(AccessService.nonblank(input.content()));
        List<String> ids = input.webtoonIds();
        if (input.category() != PostCategory.REVIEW) ids = List.of();
        else if (ids == null) {
            String single = input.webtoonId() == null ? "" : input.webtoonId().trim();
            ids = single.isEmpty() ? List.of() : List.of(single);
            // Old clients updating the original first work must not erase other links.
            if (post.getId() != null && post.getWebtoon() != null && post.getWebtoon().getId().equals(single)) {
                var linked = reviewWebtoons.list(post.getId());
                if (!linked.isEmpty()) ids = linked.stream().map(PostReviewWebtoons.Work::id).toList();
            }
        }
        if (ids.size() > 10 || ids.stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "리뷰 작품은 최대 10개까지 선택해 주세요.");
        }
        ids = ids.stream().map(String::trim).distinct().toList();
        var works = ids.stream().map(webtoons::require).toList();
        post.setWebtoon(works.isEmpty() ? null : works.getFirst());
        return ids;
    }

    public PostDto create(Input input, UUID actor) {
        return create(input, List.of(), actor);
    }

    public PostDto create(Input input, List<org.springframework.web.multipart.MultipartFile> files, UUID actor) {
        User user = access.requireContentWriter(actor);
        if (input.retainedImageIds() != null && !input.retainedImageIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "새 글에 기존 이미지를 연결할 수 없습니다.");
        }
        var prepared = images.prepare(files);
        Post post = new Post();
        post.setUser(user);
        var workIds = apply(post, input, user);
        posts.saveAndFlush(post);
        images.sync(post.getId(), List.of(), prepared);
        reviewWebtoons.sync(post.getId(), workIds);
        activityLog.record(user, ActivityLog.Action.CREATE_POST, post.getId());
        return dto(post, actor);
    }

    public PostDto update(Long id, Input input, UUID actor) {
        return update(id, input, List.of(), actor);
    }

    public PostDto update(Long id, Input input, List<org.springframework.web.multipart.MultipartFile> files, UUID actor) {
        User user = access.requireContentWriter(actor);
        Post post = require(id);
        access.owner(user, post.getUser(), false);
        var prepared = images.prepare(files);
        var workIds = apply(post, input, user);
        posts.saveAndFlush(post);
        images.sync(post.getId(), input.retainedImageIds(), prepared);
        reviewWebtoons.sync(post.getId(), workIds);
        activityLog.record(user, ActivityLog.Action.UPDATE_POST, post.getId());
        return dto(post, actor);
    }

    public void delete(Long id, UUID actor) {
        Post post = require(id);
        var user = access.require(actor);
        access.owner(user, post.getUser(), true);
        posts.delete(post);
        activityLog.record(user, ActivityLog.Action.DELETE_POST, post.getId());
    }

    public void like(Long id, UUID actor, boolean add) {
        access.require(actor);
        require(id);
        if (add) {
            jdbc.update("insert into public.post_likes(post_id,user_id) values (?,?) on conflict do nothing", id, actor);
        } else {
            jdbc.update("delete from public.post_likes where post_id=? and user_id=?", id, actor);
        }
    }

    public void visit(Long id) {
        if (posts.incrementViewCount(id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글이 없습니다.");
        }
    }
}
