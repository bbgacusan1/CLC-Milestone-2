package edu.gcu.cst339.lab2_chinook_api.track;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests for {@code GET /api/tracks/search}: paging, filtering,
 * sort validation and the security policy.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TrackSearchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "USER")
    void returnsOnePageWithNamesAndFullTotal() throws Exception {
        mockMvc.perform(get("/api/tracks/search").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements", greaterThan(5)))
                .andExpect(jsonPath("$.content[0].trackName").isNotEmpty())
                .andExpect(jsonPath("$.content[0].mediaTypeName").isNotEmpty());
    }

    @Test
    @WithMockUser(authorities = "USER")
    void artistFilterReturnsOnlyThatArtist() throws Exception {
        mockMvc.perform(get("/api/tracks/search").param("artist", "AC/DC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThan(0)))
                .andExpect(jsonPath("$.content[*].artistName", everyItem(is("AC/DC"))));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void minPriceFilterExcludesCheaperTracks() throws Exception {
        mockMvc.perform(get("/api/tracks/search").param("minPrice", "1.99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].unitPrice", everyItem(greaterThanOrEqualTo(1.99))));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void noMatchReturnsEmptyPageNotError() throws Exception {
        mockMvc.perform(get("/api/tracks/search").param("artist", "zzzzzzzz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void unsupportedSortFieldReturns400() throws Exception {
        mockMvc.perform(get("/api/tracks/search").param("sort", "banana"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anonymousIsDenied() throws Exception {
        mockMvc.perform(get("/api/tracks/search"))
                .andExpect(result -> assertThat(result.getResponse().getStatus())
                        .isIn(401, 302));
    }
}