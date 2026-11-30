package com.example.demo.postcomment;

import com.example.demo.auth.SessionUser;
import com.example.demo.common.AccessService;
import com.example.demo.post.PostService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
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
public class PostCommentController {
    private final PostCommentRepository comments;
    private final AccessService access;
    private final PostService posts;

    public PostCommentController(PostCommentRepository comments, AccessService access, PostService posts) {
        this.comments = comments;
        this.access = access;
        this.posts = posts;
    }

    public record Input(String content) {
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

    @GetMapping("/posts/{id}/comments")
    @Transactional(readOnly = true)
    public List<Dto> list(@PathVariable Long id) {
        return comments.findByPost_IdOrderByCreatedAtDesc(id, Pageable.unpaged())
            .stream()
            .map(this::toDto)
            .toList();
    }

    @GetMapping("/users/me/post-comments")
    @Transactional(readOnly = true)
    public List<Dto> mine(HttpServletRequest request) {
        var user = access.require(SessionUser.require(request));
        return comments.findByUser_IdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged())
            .stream()
            .map(this::toDto)
            .toList();
    }

    @PostMapping("/posts/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Dto create(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        var user = access.requireContentWriter(SessionUser.require(request));
        var comment = new PostComment();
        comment.setUser(user);
        comment.setPost(posts.require(id));
        comment.setContent(AccessService.nonblank(input.content()));
        return toDto(comments.saveAndFlush(comment));
    }

    @PutMapping("/post-comments/{id}")
    public Dto update(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        var user = access.requireContentWriter(SessionUser.require(request));
        var comment = require(id);
        access.owner(user, comment.getUser(), false);
        comment.setContent(AccessService.nonblank(input.content()));
        return toDto(comments.saveAndFlush(comment));
    }

    @DeleteMapping("/post-comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        var comment = require(id);
        access.owner(access.require(SessionUser.require(request)), comment.getUser(), true);
        comments.delete(comment);
    }
}
