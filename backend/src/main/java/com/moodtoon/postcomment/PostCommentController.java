package com.moodtoon.postcomment;

import com.moodtoon.auth.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PostCommentController {
    private final PostCommentService comments;

    public PostCommentController(PostCommentService comments) {
        this.comments = comments;
    }

    public record Input(String content) {
    }

    @GetMapping("/posts/{id}/comments")
    public List<PostCommentService.Dto> list(@PathVariable Long id) {
        return comments.list(id);
    }

    @GetMapping("/users/me/post-comments")
    public List<PostCommentService.Dto> mine(HttpServletRequest request) {
        return comments.mine(SessionUser.id(request));
    }

    @PostMapping("/posts/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public PostCommentService.Dto create(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        return comments.create(id, input.content(), SessionUser.id(request));
    }

    @PutMapping("/post-comments/{id}")
    public PostCommentService.Dto update(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        return comments.update(id, input.content(), SessionUser.id(request));
    }

    @DeleteMapping("/post-comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        comments.delete(id, SessionUser.id(request));
    }
}
