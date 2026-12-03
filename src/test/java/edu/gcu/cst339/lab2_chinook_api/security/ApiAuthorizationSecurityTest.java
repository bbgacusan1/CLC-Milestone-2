package edu.gcu.cst339.lab2_chinook_api.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/**
 * User Story 6: REST operations under /api/** and the Swagger/OpenAPI pages
 * are authorized by authority and HTTP method. Anonymous requests are
 * rejected, USER may only read, and ADMIN may do everything. Requests run
 * through the real Spring Security filter chain. Denied cases are tested as
 * carefully as allowed ones, because an ADMIN success alone would not prove
 * that other users are blocked.
 *
 * <p>Failed authentication gives 401 (or a redirect to the login page for a
 * browser); a logged-in user without the needed authority gives 403.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional // data created by ADMIN tests is rolled back after each test
class ApiAuthorizationSecurityTest {

    private static final String JSON_BODY = "{\"name\": \"Security Test\"}";

    @Autowired
    private MockMvc mockMvc; // sends fake HTTP requests through the security filter chain

    // Helper: a logged-in caller holding exactly one authority ("USER" or "ADMIN")
    private static RequestPostProcessor caller(String authority) {
        return user("api-test-" + authority.toLowerCase())
                .authorities(new SimpleGrantedAuthority(authority));
    }

    // ---------- Anonymous API client: authentication fails, so 401 ----------

    @Test
    void anonymousCannotReadApi() throws Exception {
        mockMvc.perform(get("/api/artists").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCannotWriteApi() throws Exception {
        mockMvc.perform(post("/api/artists").accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isUnauthorized());
    }

    // ---------- USER: authenticated but only allowed to read, so writes get 403 ----------

    @Test
    void userCanGetCollection() throws Exception {
        mockMvc.perform(get("/api/artists").with(caller("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void userCanGetSingleItem() throws Exception {
        mockMvc.perform(get("/api/artists/1").with(caller("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void userCannotPost() throws Exception {
        mockMvc.perform(post("/api/artists").with(caller("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotPut() throws Exception {
        mockMvc.perform(put("/api/artists/1").with(caller("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotPatch() throws Exception {
        mockMvc.perform(patch("/api/artists/1").with(caller("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotDelete() throws Exception {
        mockMvc.perform(delete("/api/artists/1").with(caller("USER")))
                .andExpect(status().isForbidden());
    }

    // ---------- Playlists live under /api, so the same rules apply ----------

    @Test
    void userCanReadPlaylistsButNotWriteThem() throws Exception {
        mockMvc.perform(get("/api/playlists").with(caller("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/playlists").with(caller("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotReadPlaylists() throws Exception {
        mockMvc.perform(get("/api/playlists").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    // ---------- ADMIN: full CRUD ----------

    @Test
    void adminCanGet() throws Exception {
        mockMvc.perform(get("/api/artists").with(caller("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanPostPutAndDelete() throws Exception {
        // CREATE
        String body = mockMvc.perform(post("/api/artists").with(caller("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Security Test"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.artistId");

        // UPDATE
        mockMvc.perform(put("/api/artists/" + id).with(caller("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Security Test (Renamed)\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Security Test (Renamed)"));

        // DELETE
        mockMvc.perform(delete("/api/artists/" + id).with(caller("ADMIN")))
                .andExpect(status().isNoContent());
    }

    // ---------- Swagger / OpenAPI: login required; USER and ADMIN allowed ----------

    @Test
    void anonymousBrowserIsSentToLoginFromSwagger() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousCannotReadOpenApiDescription() throws Exception {
        mockMvc.perform(get("/v3/api-docs").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCanReadOpenApiDescription() throws Exception {
        mockMvc.perform(get("/v3/api-docs").with(caller("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanReadOpenApiDescription() throws Exception {
        mockMvc.perform(get("/v3/api-docs").with(caller("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void loggedInUsersAreNotBlockedFromSwaggerPage() throws Exception {
        // Whatever the page itself returns, security must not stop USER or ADMIN
        for (String authority : new String[] {"USER", "ADMIN"}) {
            int httpStatus = mockMvc.perform(get("/swagger-ui/index.html").with(caller(authority)))
                    .andReturn().getResponse().getStatus();
            assertThat(httpStatus).isNotIn(401, 403);
        }
    }
}
