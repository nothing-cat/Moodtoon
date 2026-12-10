package com.moodtoon.comment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CommentLikeRepository extends JpaRepository<CommentLike, CommentLikeId> {
    long countByComment_Id(Long commentId);
    boolean existsByComment_IdAndUser_Id(Long commentId, UUID userId);

    interface Summary {
        Long getCommentId();
        long getTotal();
        long getViewerCount();
    }

    @Query("""
        select likeEntry.id.commentId as commentId, count(likeEntry) as total,
            sum(case when likeEntry.id.userId = :viewerId then 1 else 0 end) as viewerCount
        from CommentLike likeEntry
        where likeEntry.comment.webtoon.id = :webtoonId
        group by likeEntry.id.commentId
        """)
    List<Summary> summarizeForWebtoon(@Param("webtoonId") String webtoonId, @Param("viewerId") UUID viewerId);

    @Query("""
        select likeEntry.id.commentId as commentId, count(likeEntry) as total,
            sum(case when likeEntry.id.userId = :viewerId then 1 else 0 end) as viewerCount
        from CommentLike likeEntry
        where likeEntry.comment.user.id = :authorId
        group by likeEntry.id.commentId
        """)
    List<Summary> summarizeForAuthor(@Param("authorId") UUID authorId, @Param("viewerId") UUID viewerId);

    @Modifying
    @Query(value = """
        insert into public.comment_likes (comment_id, user_id)
        values (:commentId, :userId) on conflict do nothing
        """, nativeQuery = true)
    void addIfAbsent(@Param("commentId") Long commentId, @Param("userId") UUID userId);

    @Modifying
    @Query(value = """
        delete from public.comment_likes where comment_id = :commentId and user_id = :userId
        """, nativeQuery = true)
    void remove(@Param("commentId") Long commentId, @Param("userId") UUID userId);
}
