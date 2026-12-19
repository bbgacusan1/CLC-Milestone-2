package edu.gcu.cst339.lab2_chinook_api.playlist;

import static org.hamcrest.Matchers.greaterThan;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;

/**
 * Integration tests for {@code GET /api/playlists/{id}/tracks}: joined names,
 * playlist totals, paging, 404 for an unknown playlist, sort validation and
 * the security policy.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PlaylistContentsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "USER")
    void returnsPlaylistNameTotalsAndPageOfTracksWithNames() throws Exception {
        mockMvc.perform(get("/api/playlists/1/tracks").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playlistId").value(1))
                .andExpect(jsonPath("$.playlistName").isNotEmpty())
                .andExpect(jsonPath("$.trackCount", greaterThan(5)))
                .andExpect(jsonPath("$.totalMilliseconds", greaterThan(0)))
                .andExpect(jsonPath("$.tracks.content.length()").value(5))
                .andExpect(jsonPath("$.tracks.content[0].trackName").isNotEmpty());
    }

    @Test
    @WithMockUser(authorities = "USER")
    void trackCountCoversWholePlaylistAndMatchesPageTotal() throws Exception {
        String json = mockMvc.perform(get("/api/playlists/1/tracks").param("size", "5"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        long trackCount = ((Number) JsonPath.read(json, "$.trackCount")).longValue();
        long totalElements = ((Number) JsonPath.read(json, "$.tracks.totalElements")).longValue();

        assertEquals(trackCount, totalElements);
    }

    @Test
    @WithMockUser(authorities = "USER")
    void secondPageIsDifferentSlice() throws Exception {
        mockMvc.perform(get("/api/playlists/1/tracks").param("size", "5").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks.number").value(1))
                .andExpect(jsonPath("$.tracks.content.length()").value(5));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void unknownPlaylistReturns404() throws Exception {
        mockMvc.perform(get("/api/playlists/999999/tracks"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "USER")
    void unsupportedSortFieldReturns400() throws Exception {
        mockMvc.perform(get("/api/playlists/1/tracks").param("sort", "banana"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anonymousIsDenied() throws Exception {
        mockMvc.perform(get("/api/playlists/1/tracks"))
                .andExpect(status().isUnauthorized());
    }
}