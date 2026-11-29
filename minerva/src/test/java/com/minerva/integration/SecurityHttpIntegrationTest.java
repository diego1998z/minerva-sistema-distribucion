package com.minerva.integration;

import com.minerva.integration.support.IntegrationFixtures;
import com.minerva.integration.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class SecurityHttpIntegrationTest extends IntegrationTest {

    private static final String ADMIN_ENDPOINT = "/api/v1/admin/customer-accounts";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validLoginReturnsBearerJwt() throws Exception {
        IntegrationFixtures.UserFixture admin = fixtures.admin();

        api.loginAttempt(admin.username(), admin.password())
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.username").value(admin.username()))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void invalidLoginReturnsUnauthorized() throws Exception {
        IntegrationFixtures.UserFixture admin = fixtures.admin();

        api.loginAttempt(admin.username(), "wrong-password")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithoutTokenReturnsUnauthorized() throws Exception {
        api.get(ADMIN_ENDPOINT)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithWrongRoleReturnsForbidden() throws Exception {
        IntegrationFixtures.UserFixture seller = fixtures.seller();
        String jwt = api.login(seller);

        api.get(ADMIN_ENDPOINT, jwt)
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpointWithInvalidTokenReturnsUnauthorized() throws Exception {
        api.get(ADMIN_ENDPOINT, "not-a-valid-jwt")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cookieOnlyRequestCannotAuthenticate() throws Exception {
        mockMvc.perform(get(ADMIN_ENDPOINT)
                        .cookie(new Cookie("JSESSIONID", "attacker-controlled"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bearerAuthenticatedWriteDoesNotDependOnAmbientCsrfToken() throws Exception {
        IntegrationFixtures.UserFixture admin = fixtures.admin();
        String jwt = api.login(admin);

        api.post("/api/v1/users", jwt, Map.of())
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedEndpointWithAllowedRoleSucceedsUsingRealLogin() throws Exception {
        IntegrationFixtures.UserFixture admin = fixtures.admin();
        String jwt = api.login(admin);

        api.get(ADMIN_ENDPOINT, jwt)
                .andExpect(status().isOk());
    }
}
