package com.moodtoon.comment;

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
public class CommentController {
    private final CommentService comments;

    public CommentController(CommentService comments) {
        this.comments = comments;
    }

    public record Input(String text) {
    }

    @GetMapping("/webtoons/{id}/comments")
    public List<CommentService.Dto> list(@PathVariable String id, HttpServletRequest request) {
        return comments.list(id, SessionUser.id(request));
    }

    @GetMapping("/users/me/comments")
    public List<CommentService.Dto> mine(HttpServletRequest request) {
        return comments.mine(SessionUser.id(request));
    }

    @PostMapping("/webtoons/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentService.Dto create(@PathVariable String id, @RequestBody Input input, HttpServletRequest request) {
        return comments.create(id, input.text(), SessionUser.id(request));
    }

    @PutMapping("/comments/{id}")
    public CommentService.Dto update(@PathVariable Long id, @RequestBody Input input, HttpServletRequest request) {
        return comments.update(id, input.text(), SessionUser.id(request));
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        comments.delete(id, SessionUser.id(request));
    }

    @PostMapping("/comments/{id}/like")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void like(@PathVariable Long id, HttpServletRequest request) {
        comments.setLiked(id, SessionUser.id(request), true);
    }

    @DeleteMapping("/comments/{id}/like")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlike(@PathVariable Long id, HttpServletRequest request) {
        comments.setLiked(id, SessionUser.id(request), false);
    }
}
