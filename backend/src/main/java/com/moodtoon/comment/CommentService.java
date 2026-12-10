package com.moodtoon.comment;

import com.moodtoon.activity.ActivityLog;
import com.moodtoon.common.AccessService;
import com.moodtoon.webtoon.WebtoonService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CommentService {
    private final CommentRepository comments;
    private final CommentLikeRepository likes;
    private final AccessService access;
    private final WebtoonService webtoons;
    private final ActivityLog activityLog;

    public CommentService(
        CommentRepository comments,
        CommentLikeRepository likes,
        AccessService access,
        WebtoonService webtoons,
        ActivityLog activityLog
    ) {
        this.comments = comments;
        this.likes = likes;
        this.access = access;
        this.webtoons = webtoons;
        this.activityLog = activityLog;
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
        Long commentId = comment.getId();
        return toDto(comment, likes.countByComment_Id(commentId),
            viewerId != null && likes.existsByComment_IdAndUser_Id(commentId, viewerId));
    }

    private Dto toDto(Comment comment, long likeCount, boolean liked) {
        return new Dto(
            comment.getId(),
            comment.getWebtoon().getId(),
            comment.getUser().getId(),
            comment.getUser().getDisplayName(),
            comment.getText(),
            likeCount,
            liked,
            comment.getCreatedAt(),
            comment.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<Dto> list(String id, UUID viewerId) {
        List<Comment> entries = comments.findByWebtoon_IdOrderByCreatedAtDesc(id, Pageable.unpaged()).getContent();
        return withLikeSummaries(entries, () -> likes.summarizeForWebtoon(id, viewerId));
    }

    @Transactional(readOnly = true)
    public List<Dto> mine(UUID viewerId) {
        var user = access.require(viewerId);
        List<Comment> entries = comments.findByUser_IdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged()).getContent();
        return withLikeSummaries(entries, () -> likes.summarizeForAuthor(user.getId(), user.getId()));
    }

    private List<Dto> withLikeSummaries(List<Comment> entries, Supplier<List<CommentLikeRepository.Summary>> loadSummaries) {
        if (entries.isEmpty()) {
            return List.of();
        }
        Map<Long, CommentLikeRepository.Summary> summaries = loadSummaries.get().stream()
            .collect(Collectors.toMap(CommentLikeRepository.Summary::getCommentId, Function.identity()));
        return entries.stream().map(comment -> {
            var summary = summaries.get(comment.getId());
            return toDto(comment, summary == null ? 0 : summary.getTotal(),
                summary != null && summary.getViewerCount() > 0);
        }).toList();
    }

    public Dto create(String id, String text, UUID viewerId) {
        var user = access.requireContentWriter(viewerId);
        Comment comment = new Comment();
        comment.setUser(user);
        comment.setWebtoon(webtoons.require(id));
        comment.setText(AccessService.nonblank(text));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.CREATE_WEBTOON_COMMENT, comment.getId());
        return toDto(comment, user.getId());
    }

    public Dto update(Long id, String text, UUID viewerId) {
        var user = access.requireContentWriter(viewerId);
        var comment = require(id);
        access.owner(user, comment.getUser(), false);
        comment.setText(AccessService.nonblank(text));
        comments.saveAndFlush(comment);
        activityLog.record(user, ActivityLog.Action.UPDATE_WEBTOON_COMMENT, comment.getId());
        return toDto(comment, user.getId());
    }

    public void delete(Long id, UUID viewerId) {
        var comment = require(id);
        var user = access.require(viewerId);
        access.owner(user, comment.getUser(), true);
        comments.delete(comment);
        activityLog.record(user, ActivityLog.Action.DELETE_WEBTOON_COMMENT, comment.getId());
    }

    public void setLiked(Long id, UUID viewerId, boolean add) {
        var user = access.require(viewerId);
        require(id);
        if (add) {
            likes.addIfAbsent(id, user.getId());
        } else {
            likes.remove(id, user.getId());
        }
    }
}
