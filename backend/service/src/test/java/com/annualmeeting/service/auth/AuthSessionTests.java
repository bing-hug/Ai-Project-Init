package com.annualmeeting.service.auth;

import com.annualmeeting.service.config.AppProps;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthSessionTests {

    private static final String USERNAME = "admin";
    private static final String PASSWORD = "password";

    private AdminUserRepo repo;
    private JwtService jwt;
    private AuthService authService;
    private AdminUserDoc user;

    @BeforeEach
    void setUp() {
        repo = mock(AdminUserRepo.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC);
        AppProps props = new AppProps("test-secret-key-for-admin-session-32", 8,
                "./data/uploads", "http://localhost:5170", "seed-password");
        jwt = new JwtService(props, clock);
        authService = new AuthService(repo, jwt, clock);
        user = account(USERNAME);
        when(repo.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(repo.save(any(AdminUserDoc.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void loginRotatesCurrentSessionId() {
        String firstToken = login(USERNAME);
        String firstSessionId = user.currentSessionId;
        String secondToken = login(USERNAME);

        assertNotNull(firstSessionId);
        assertNotEquals(firstSessionId, user.currentSessionId);
        assertEquals(firstSessionId, jwt.parse(firstToken).sessionId());
        assertEquals(user.currentSessionId, jwt.parse(secondToken).sessionId());
    }

    @Test
    void newLoginInvalidatesOldTokenAndKeepsNewToken() throws Exception {
        String oldToken = login(USERNAME);
        String newToken = login(USERNAME);
        AuthInterceptor interceptor = new AuthInterceptor(jwt, repo, new ObjectMapper());

        MockHttpServletRequest oldRequest = request(oldToken);
        MockHttpServletResponse oldResponse = new MockHttpServletResponse();
        boolean oldAllowed = interceptor.preHandle(oldRequest, oldResponse, new Object());

        assertFalse(oldAllowed);
        assertEquals(401, oldResponse.getStatus());
        assertTrue(oldResponse.getContentAsString().contains("被迫下线"));

        MockHttpServletRequest newRequest = request(newToken);
        MockHttpServletResponse newResponse = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(newRequest, newResponse, new Object()));
    }

    @Test
    void anotherAccountSessionIsNotAffected() throws Exception {
        AdminUserDoc manager = account("manager");
        when(repo.findByUsername("manager")).thenReturn(Optional.of(manager));
        String managerToken = login("manager");
        login(USERNAME);
        AuthInterceptor interceptor = new AuthInterceptor(jwt, repo, new ObjectMapper());

        MockHttpServletRequest request = request(managerToken);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    private String login(String username) {
        return (String) authService.login(username, PASSWORD).get("token");
    }

    private AdminUserDoc account(String username) {
        AdminUserDoc account = new AdminUserDoc();
        account.username = username;
        account.passwordHash = AuthService.hash(PASSWORD);
        account.role = AdminUserDoc.ROLE_ADMIN;
        account.enabled = true;
        return account;
    }

    private MockHttpServletRequest request(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("cmd", "auth");
        request.setParameter("mode", "me");
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
