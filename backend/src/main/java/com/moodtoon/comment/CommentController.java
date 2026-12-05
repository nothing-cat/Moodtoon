package com.moodtoon.comment;

import com.moodtoon.auth.SessionUser;
import com.moodtoon.common.AccessService;
import com.moodtoon.activity.ActivityLog;
import com.moodtoon.webtoon.WebtoonService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@Transactional
@RequestMapping("/api")
public class CommentController {
    private final CommentRepository comments;
    private final CommentLikeRepository likes;
    private final AccessService access;
    private final WebtoonService webtoons;
    private final JdbcTemplate jdbc;
    private final ActivityLog activityLog;

    public CommentController(
        CommentRepository comments,
        CommentLikeRepository likes,
        AccessService access,
        WebtoonService webtoons,
        JdbcTemplate jdbc, ActivityLog activityLog
    ) {
        this.comments = comments;
        this.likes = likes;
        this.access = access;
        this.webtoons = webtoons;
        this.jdbc = jdbc;
        this.activityLog = activityLog;
    }

    public record Input(String text) {
    }

    public record Dto(
        Long id,
        String webtoonId,
        UUID userId,
        String username,
        String text,
        long empathyCount,
        boolean isLiked,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {
    }

    private Comment require(Long id) {
        return comments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글이 없습니다."));
    }

    private Dto toDto(Comment comment, UUID viewerId) {
        return new Dto(
            comment.getId(),
            comment.getWebtoon().getId(),
            comment.getUser().getId(),
            comment.getUser().getDisplayName(),
            comment.getText(),
            likes.countByComment_Id(comment.getId()),
            viewerId != null && likes.existsByComment_IdAndUser_Id(comment.getId(), viewerId),
            comment.getCreatedAt(),
            comment.getUpdatedAt()
        );
    }

    @GetMapping("/webtoons/{id}/comments")
    @Transactional(readOnly = true)
    public List<Dto> list(@PathVariable String id, HttpServletRequest request) {
        return comments.findByWebtoon_IdOrderByCreatedAtDesc(id, Pageable.unpaged())
            .stream()
            .map(comment -> toDto(comment, SessionUser.id(request)))
            .toList();
    }

    @GetMapping("/users/me/comments")
    @Transactional(readOnly = true)
    public List<Dto> mine(HttpServletRequest request) {
        var user = access.require(SessionUser.require(request));
        return comments.findByUser_IdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged())
            .stream()
            .map(comment -> toDto(comment, user.getId()))
            .toList();
    }

    @PostMapping("/webtoons/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Dto create(@PathVariable String id, @RequestBody Input input, HttpServletRequest request) {
        var user = access.requireContentWriter(SessionUser.require(request));
        Comment comment = new Comment();
        comment.setUser(user);
        comment.setWebtoon(webtoons.require(id));
        comment.setText(AccessService.nonblank(input.text()));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.CREATE_WEBTOON_COMMENT, comment.getId());
        return toDto(comment, user.getId());
    }

    @PutMapping("/comments/{id}")
    public Dto update(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        var user = access.requireContentWriter(SessionUser.require(request));
        var comment = require(id);
        access.owner(user, comment.getUser(), false);
        comment.setText(AccessService.nonblank(input.text()));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.UPDATE_WEBTOON_COMMENT, comment.getId());
        return toDto(comment, user.getId());
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        var comment = require(id);
        var user = access.require(SessionUser.require(request));
        access.owner(user, comment.getUser(), true);
        comments.delete(comment);
        activityLog.record(user, ActivityLog.Action.DELETE_WEBTOON_COMMENT, comment.getId());
    }

    private void toggle(Long id, HttpServletRequest request, boolean add) {
        var user = access.require(SessionUser.require(request));
        require(id);
        if (add) {
            jdbc.update("insert into public.comment_likes(comment_id,user_id) values (?,?) on conflict do nothing", id, user.getId());
        } else {
            jdbc.update("delete from public.comment_likes where comment_id=? and user_id=?", id, user.getId());
        }
    }

    @PostMapping("/comments/{id}/like")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void like(@PathVariable Long id, HttpServletRequest request) {
        toggle(id, request, true);
    }

    @DeleteMapping("/comments/{id}/like")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlike(@PathVariable Long id, HttpServletRequest request) {
        toggle(id, request, false);
    }
}
