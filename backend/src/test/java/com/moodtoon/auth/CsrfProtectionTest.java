package com.moodtoon.auth;

import com.moodtoon.common.ApiErrorHandler;
import com.moodtoon.config.SecurityConfig;
import com.moodtoon.config.WebConfig;
import com.moodtoon.user.UserRepository;
import java.lang.reflect.Proxy;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(CsrfProtectionTest.TestConfig.class)
@ActiveProfiles("csrf-test")
class CsrfProtectionTest {
    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy securityFilter;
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
    void serverErrorHidesInternalReason() throws Exception {
        mvc.perform(get("/api/test-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("서버에서 요청을 처리하지 못했습니다."));
    }

    @TestConfiguration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, WebConfig.class, ApiErrorHandler.class, CsrfController.class, WriteController.class})
    static class TestConfig {
        @Bean
        UserRepository users() {
            // 이 테스트는 회원 조회 없이 쓰기 요청의 세션 토큰만 확인합니다.
            return (UserRepository) Proxy.newProxyInstance(
                    UserRepository.class.getClassLoader(), new Class<?>[]{UserRepository.class},
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() != Object.class) {
                            throw new UnsupportedOperationException(method.getName());
                        }
                        return switch (method.getName()) {
                            case "toString" -> "Unused test user repository";
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> throw new UnsupportedOperationException(method.getName());
                        };
                    });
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
