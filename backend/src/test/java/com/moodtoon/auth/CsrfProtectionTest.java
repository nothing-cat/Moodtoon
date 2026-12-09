package com.moodtoon.auth;

import com.moodtoon.common.ApiErrorHandler;
import com.moodtoon.common.AccessService;
import com.moodtoon.config.SecurityConfig;
import com.moodtoon.config.WebConfig;
import com.moodtoon.user.UserRepository;
import com.moodtoon.user.User;
import java.util.Optional;
import java.util.UUID;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(CsrfProtectionTest.TestConfig.class)
@ActiveProfiles("csrf-test")
class CsrfProtectionTest {
    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy securityFilter;
    @Autowired private UserRepository users;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
    }

    @Test
    void writeRequiresTokenFromTheSameSession() throws Exception {
        mvc.perform(post("/api/test-write"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        var tokenResponse = mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = JsonPath.read(tokenResponse.getResponse().getContentAsString(), "$.token");

        mvc.perform(post("/api/test-write").header("X-CSRF-TOKEN", token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/test-write").session(session).header("X-CSRF-TOKEN", token))
                .andExpect(status().isOk());
    }

    @Test
    void passwordChangeRequiresSessionTokenAndCurrentPassword() throws Exception {
        var encoder = new BCryptPasswordEncoder();
        UUID userId = UUID.randomUUID();
        String oldHash = encoder.encode("current-password");
        User user = new User();
        user.setUsername("password_test");
        user.setPasswordHash(oldHash);
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(users.updatePasswordHash(eq(userId), eq(oldHash), anyString())).thenAnswer(call -> {
            String hash = call.getArgument(2);
            assertTrue(encoder.matches("updated-password", hash));
            assertFalse(encoder.matches("current-password", hash));
            return 1;
        });

        var tokenResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        MockHttpSession session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = JsonPath.read(tokenResponse.getResponse().getContentAsString(), "$.token");
        String body = """
                {"currentPassword":"current-password","newPassword":"updated-password"}
                """;
        mvc.perform(put("/api/users/me/password").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content(body)).andExpect(status().isUnauthorized());

        session.setAttribute("moodtoon.userId", userId);
        mvc.perform(put("/api/users/me/password").session(session)
                .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(put("/api/users/me/password").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content(body.replace("current-password", "wrong-password")))
                .andExpect(status().isBadRequest());
        assertFalse(session.isInvalid());

        mvc.perform(put("/api/users/me/password").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content(body)).andExpect(status().isNoContent());
        verify(users).updatePasswordHash(eq(userId), eq(oldHash), anyString());
        assertTrue(session.isInvalid());
    }

    @Test
    void nicknameChangeRequiresLoginEvenWithValidCsrfToken() throws Exception {
        var tokenResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        MockHttpSession session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = JsonPath.read(tokenResponse.getResponse().getContentAsString(), "$.token");

        mvc.perform(put("/api/users/me/nickname").session(session).header("X-CSRF-TOKEN", token)
                .contentType("application/json").content("{\"nickname\":\"테스트\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }

    @Test
    void serverErrorHidesInternalReason() throws Exception {
        mvc.perform(get("/api/test-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("서버에서 요청을 처리하지 못했습니다."));
    }

    @Test
    void multipartPostsRequireCsrfAndLoginAndAcceptPut() throws Exception {
        var part = new org.springframework.mock.web.MockMultipartFile("post", "post.json", "application/json",
            "{\"category\":\"REVIEW\",\"title\":\"Review\",\"content\":\"Body\",\"webtoonId\":\"work1\",\"retainedImageIds\":[]}".getBytes());
        var image = new org.springframework.mock.web.MockMultipartFile("images", "image.png", "image/png", new byte[]{1,2,3});
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/posts").file(part).file(image))
            .andExpect(status().isForbidden());
        var tokenResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        var session = (MockHttpSession) tokenResponse.getRequest().getSession(false);
        String token = JsonPath.read(tokenResponse.getResponse().getContentAsString(), "$.token");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/posts").file(part).file(image)
            .session(session).header("X-CSRF-TOKEN", token)).andExpect(status().isUnauthorized());
        UUID actor = UUID.randomUUID();
        session.setAttribute("moodtoon.userId", actor);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/posts").file(part).file(image)
            .session(session).header("X-CSRF-TOKEN", token)).andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(org.springframework.http.HttpMethod.PUT, "/api/posts/1").file(part).file(image)
            .session(session).header("X-CSRF-TOKEN", token)).andExpect(status().isOk());
        var service = context.getBean(com.moodtoon.post.PostService.class);
        verify(service).create(org.mockito.ArgumentMatchers.argThat(input -> "work1".equals(input.webtoonId())),
            org.mockito.ArgumentMatchers.argThat(files -> files.size() == 1), eq(actor));
        verify(service).update(eq(1L), org.mockito.ArgumentMatchers.argThat(input -> input.retainedImageIds().isEmpty()),
            org.mockito.ArgumentMatchers.argThat(files -> files.size() == 1), eq(actor));
    }

    @TestConfiguration
    // Multipart requests use the same CSRF/session protection as JSON requests.
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, WebConfig.class, ApiErrorHandler.class, CsrfController.class,
            WriteController.class, AuthController.class, AuthService.class, LoginAttemptService.class, AccessService.class,
            com.moodtoon.post.PostController.class})
    static class TestConfig {
        @Bean com.moodtoon.post.PostService postService() { return mock(com.moodtoon.post.PostService.class); }
        @Bean com.moodtoon.post.PostImages postImages() { return mock(com.moodtoon.post.PostImages.class); }
        @Bean
        UserRepository users() {
            return mock(UserRepository.class);
        }
    }

    @RestController
    @Profile("csrf-test")
    static class WriteController {
        @PostMapping("/api/test-write")
        void write() {}

        @GetMapping("/api/test-error")
        void fail() {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "internal detail");
        }
    }
}
