package com.moodtoon.post;

import com.moodtoon.activity.ActivityLog;
import com.moodtoon.common.AccessService;
import com.moodtoon.postcomment.PostCommentRepository;
import com.moodtoon.user.User;
import com.moodtoon.user.UserRepository;
import com.moodtoon.user.UserRole;
import com.moodtoon.webtoon.WebtoonService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PostAuthorizationTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PostRepository posts = mock(PostRepository.class);
    private final ActivityLog logs = mock(ActivityLog.class);
    private final PostService service = new PostService(posts, mock(PostLikeRepository.class),
        mock(PostCommentRepository.class), new AccessService(users), mock(WebtoonService.class),
        mock(JdbcTemplate.class), logs, mock(PostImages.class));
    private final User owner = user(UserRole.USER);
    private final User stranger = user(UserRole.USER);
    private final User admin = user(UserRole.ADMIN);
    private final Post post = new Post();

    @BeforeEach
    void setUp() {
        for (User user : new User[] {owner, stranger, admin}) {
            when(users.findById(user.getId())).thenReturn(Optional.of(user));
        }
        post.setId(1L);
        post.setUser(owner);
        post.setTitle("기존 제목");
        post.setContent("기존 본문");
        post.setCategory(PostCategory.GENERAL);
        when(posts.findById(1L)).thenReturn(Optional.of(post));
        when(posts.saveAndFlush(any(Post.class))).thenAnswer(call -> {
            Post saved = call.getArgument(0);
            saved.setId(1L);
            return saved;
        });
    }

    @Test
    void anonymousCannotWrite() {
        reject(401, () -> service.create(input(PostCategory.GENERAL), null));
        verifyNoInteractions(posts, logs);
    }

    @Test
    void normalUserCannotCreateNotice() {
        reject(403, () -> service.create(input(PostCategory.NOTICE), owner.getId()));
        verify(posts, never()).saveAndFlush(any());
        verifyNoInteractions(logs);
    }

    @Test
    void administratorCanCreateNotice() {
        var result = service.create(input(PostCategory.NOTICE), admin.getId());
        assertEquals(PostCategory.NOTICE, result.category());
        verify(logs).record(admin, ActivityLog.Action.CREATE_POST, 1L);
    }

    @Test
    void strangerCannotEditOrDelete() {
        reject(403, () -> service.update(1L, input(PostCategory.GENERAL), stranger.getId()));
        reject(403, () -> service.delete(1L, stranger.getId()));
        assertEquals("기존 제목", post.getTitle());
        verify(posts, never()).saveAndFlush(any());
        verify(posts, never()).delete(any());
        verifyNoInteractions(logs);
    }

    @Test
    void administratorMayDeleteButCannotRewriteAnotherUsersPost() {
        reject(403, () -> service.update(1L, input(PostCategory.GENERAL), admin.getId()));
        assertEquals("기존 제목", post.getTitle());
        service.delete(1L, admin.getId());
        verify(posts).delete(post);
        verify(logs).record(admin, ActivityLog.Action.DELETE_POST, 1L);
    }

    @Test
    void blockedAuthorCannotWriteOrEditButCanDeleteOwnPost() {
        ReflectionTestUtils.setField(owner, "blocked", true);
        reject(403, () -> service.create(input(PostCategory.GENERAL), owner.getId()));
        reject(403, () -> service.update(1L, input(PostCategory.GENERAL), owner.getId()));
        service.delete(1L, owner.getId());
        verify(posts, never()).saveAndFlush(any());
        verify(posts).delete(post);
        verify(logs).record(owner, ActivityLog.Action.DELETE_POST, 1L);
    }

    @Test
    void authorCanEditOwnPostAndLogIt() {
        var result = service.update(1L, input(PostCategory.GENERAL), owner.getId());
        assertEquals("새 제목", result.title());
        verify(logs).record(owner, ActivityLog.Action.UPDATE_POST, 1L);
    }

    @Test
    void reviewDoesNotRequireLinkedWebtoon() {
        var result = service.create(input(PostCategory.REVIEW), owner.getId());
        assertNull(result.webtoonId());
        assertEquals(PostCategory.REVIEW, result.category());
    }

    private static PostService.Input input(PostCategory category) {
        return new PostService.Input(category, "새 제목", "본문", null);
    }

    private static User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setRole(role);
        return user;
    }

    private static void reject(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
}
