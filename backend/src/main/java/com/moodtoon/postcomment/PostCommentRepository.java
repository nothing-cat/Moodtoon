package com.moodtoon.postcomment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {
    @EntityGraph(attributePaths = "user")
    Page<PostComment> findByPost_IdOrderByCreatedAtDesc(Long postId, Pageable pageable);
    @EntityGraph(attributePaths = "user")
    Page<PostComment> findByUser_IdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    long countByPost_Id(Long postId);
}
