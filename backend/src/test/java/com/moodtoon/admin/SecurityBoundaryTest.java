package com.moodtoon.admin;

import com.jayway.jsonpath.JsonPath;
import com.moodtoon.activity.ActivityLog;
import com.moodtoon.admin.AdminRepository;
import com.moodtoon.admin.AdminUserController;
import com.moodtoon.admin.AdminUserService;
import com.moodtoon.auth.CsrfController;
import com.moodtoon.common.AccessService;
import com.moodtoon.common.ApiErrorHandler;
import com.moodtoon.config.SecurityConfig;
import com.moodtoon.config.WebConfig;
import com.moodtoon.user.ProfileController;
import com.moodtoon.user.User;
import com.moodtoon.user.UserRepository;
import com.moodtoon.user.UserRole;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(SecurityBoundaryTest.Config.class)
class SecurityBoundaryTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UserRepository users;
    @Autowired AdminRepository adminData;
    @Autowired ActivityLog logs;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;
    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final UUID admin = UUID.randomUUID();
    private boolean favoritesPublic;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        reset(users, adminData, logs, jdbc);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        for (UUID id : List.of(owner, other, admin)) {
            User user = new User();
            user.setId(id);
            user.setRole(id.equals(admin) ? UserRole.ADMIN : UserRole.USER);
            when(users.findById(id)).thenReturn(Optional.of(user));
        }
        // 실제 DB 대신 행 데이터만 대체하고 실제 RowMapper와 공개 범위 판단을 실행합니다.
        when(jdbc.query(anyString(), any(RowMapper.class), eq(owner))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            RowMapper<?> mapper = call.getArgument(1);
            ResultSet row = mock(ResultSet.class);
            if (sql.contains("select nickname")) {
                when(row.getString(1)).thenReturn(null);
                when(row.getBoolean(2)).thenReturn(favoritesPublic);
            } else {
                when(row.getString(1)).thenReturn("1");
                when(row.getString(2)).thenReturn("테스트 활동");
                when(row.getString(3)).thenReturn("내용");
            }
            return List.of(mapper.mapRow(row, 0));
        });
    }

    @Test
    void anonymousCannotReadMemberManagement() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        verifyNoInteractions(adminData);
    }

    @Test
    void ordinaryUserCannotReadMemberManagement() throws Exception {
        mvc.perform(get("/api/admin/users").session(session(other)))
            .andExpect(status().isForbidden());
        verifyNoInteractions(adminData);
    }

    @Test
    void csrfTokenDoesNotGrantAdministratorPrivileges() throws Exception {
        var result = mvc.perform(get("/api/auth/csrf").session(session(other))).andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        mvc.perform(put("/api/admin/users/" + owner + "/block")
            .session((MockHttpSession) result.getRequest().getSession()).header("X-CSRF-TOKEN", token)
            .contentType("application/json").content("{\"blocked\":true,\"hours\":1}"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(adminData, logs);
    }

    @Test
    void administratorCanReadMemberManagement() throws Exception {
        mvc.perform(get("/api/admin/users").session(session(admin))).andExpect(status().isOk());
        verify(adminData).members(eq(""), eq(false), eq(0L), anyInt());
    }

    @Test
    void privateActivitiesAreHiddenFromAnonymousAndOtherMembers() throws Exception {
        for (MockHttpSession viewer : List.of(new MockHttpSession(), session(other))) {
            mvc.perform(get("/api/profiles/" + owner).session(viewer))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(jsonPath("$.favorites").value(nullValue()))
                .andExpect(jsonPath("$.posts").value(nullValue()))
                .andExpect(jsonPath("$.webtoonComments").value(nullValue()))
                .andExpect(jsonPath("$.postComments").value(nullValue()))
                .andExpect(jsonPath("$.name").value(User.displayName(owner, null)));
        }
        // 비공개 활동은 응답에서 감추는 것뿐 아니라 DB 조회도 하지 않습니다.
        verify(jdbc, times(2)).query(contains("select nickname"), any(RowMapper.class), eq(owner));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void ownerAndAdministratorCanReadPrivateActivities() throws Exception {
        for (UUID viewer : List.of(owner, admin)) {
            mvc.perform(get("/api/profiles/" + owner).session(session(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorites.length()").value(1))
                .andExpect(jsonPath("$.posts.length()").value(1))
                .andExpect(jsonPath("$.webtoonComments.length()").value(1))
                .andExpect(jsonPath("$.postComments.length()").value(1));
        }
    }

    @Test
    void onlyPublicCategoriesAreReturned() throws Exception {
        favoritesPublic = true;
        mvc.perform(get("/api/profiles/" + owner).session(session(other)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.favorites.length()").value(1))
            .andExpect(jsonPath("$.posts").value(nullValue()))
            .andExpect(jsonPath("$.webtoonComments").value(nullValue()))
            .andExpect(jsonPath("$.postComments").value(nullValue()));
    }

    private MockHttpSession session(UUID user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("moodtoon.userId", user);
        return session;
    }

    @TestConfiguration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, WebConfig.class, ApiErrorHandler.class, CsrfController.class,
        AccessService.class, AdminUserController.class, AdminUserService.class, ProfileController.class})
    static class Config {
        @Bean UserRepository users() { return mock(UserRepository.class); }
        @Bean AdminRepository adminData() { return mock(AdminRepository.class); }
        @Bean ActivityLog logs() { return mock(ActivityLog.class); }
        @Bean JdbcTemplate jdbc() { return mock(JdbcTemplate.class); }
    }
}
