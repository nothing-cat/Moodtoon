package com.moodtoon.postcomment;

import com.moodtoon.activity.ActivityLog;
import com.moodtoon.common.AccessService;
import com.moodtoon.post.PostService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PostCommentService {
    private final PostCommentRepository comments;
    private final AccessService access;
    private final PostService posts;
    private final ActivityLog activityLog;

    public PostCommentService(PostCommentRepository comments, AccessService access, PostService posts, ActivityLog activityLog) {
        this.comments = comments;
        this.access = access;
        this.posts = posts;
        this.activityLog = activityLog;
    }

    public record Dto(
        Long id,
        Long postId,
        UUID userId,
        String username,
        String content,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {
    }

    private PostComment require(Long id) {
        return comments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글이 없습니다."));
    }

    private Dto toDto(PostComment comment) {
        return new Dto(
            comment.getId(),
            comment.getPost().getId(),
            comment.getUser().getId(),
            comment.getUser().getDisplayName(),
            comment.getContent(),
            comment.getCreatedAt(),
            comment.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<Dto> list(Long id) {
        return comments.findByPost_IdOrderByCreatedAtDesc(id, Pageable.unpaged())
            .stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Dto> mine(UUID viewerId) {
        var user = access.require(viewerId);
        return comments.findByUser_IdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged())
            .stream()
            .map(this::toDto)
            .toList();
    }

    public Dto create(Long id, String content, UUID viewerId) {
        var user = access.requireContentWriter(viewerId);
        var comment = new PostComment();
        comment.setUser(user);
        comment.setPost(posts.require(id));
        comment.setContent(AccessService.nonblank(content));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.CREATE_POST_COMMENT, comment.getId());
        return toDto(comment);
    }

    public Dto update(Long id, String content, UUID viewerId) {
        var user = access.requireContentWriter(viewerId);
        var comment = require(id);
        access.owner(user, comment.getUser(), false);
        comment.setContent(AccessService.nonblank(content));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.UPDATE_POST_COMMENT, comment.getId());
        return toDto(comment);
    }

    public void delete(Long id, UUID viewerId) {
        var comment = require(id);
        var user = access.require(viewerId);
        access.owner(user, comment.getUser(), true);
        comments.delete(comment);
        activityLog.record(user, ActivityLog.Action.DELETE_POST_COMMENT, comment.getId());
    }
}
