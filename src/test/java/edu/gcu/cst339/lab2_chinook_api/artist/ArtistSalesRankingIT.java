package edu.gcu.cst339.lab2_chinook_api.artist;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/**
 * Story 3 (Artist Sales Ranking): integration tests for
 * {@code GET /api/artists/sales-ranking}.
 *
 * <p>Requests run through the real Spring Security filter chain against the
 * real database. Expected values are calculated with plain SQL, so the tests
 * check the API's numbers independently of the JPQL query.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class ArtistSalesRankingIT {

    private static final String URL = "/api/artists/sales-ranking";

    // The same ranking as the repository query, written in plain SQL.
    private static final String TOP_ARTIST_SQL = """
            SELECT ar.artist_id AS artist_id,
                   SUM(il.quantity) AS units,
                   SUM(il.unit_price * il.quantity) AS revenue
            FROM invoice_line il
            JOIN track t   ON t.track_id = il.track_id
            JOIN album al  ON al.album_id = t.album_id
            JOIN artist ar ON ar.artist_id = al.artist_id
            GROUP BY ar.artist_id
            ORDER BY revenue DESC, ar.artist_id
            LIMIT 1
            """;

    private static final String ARTISTS_WITH_SALES_SQL = """
            SELECT COUNT(DISTINCT al.artist_id)
            FROM invoice_line il
            JOIN track t  ON t.track_id = il.track_id
            JOIN album al ON al.album_id = t.album_id
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    // Performs the request, expects 200 and returns the JSON body.
    private String okBody(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    // JSON numbers come back as Integer or Double; convert them exactly.
    private static BigDecimal decimal(Object jsonNumber) {
        return new BigDecimal(jsonNumber.toString());
    }

    // ---------- Correct values ----------

    @Test
    @WithMockUser(authorities = "USER")
    void topArtistMatchesTotalsCalculatedInSql() throws Exception {
        Map<String, Object> expected = jdbc.queryForMap(TOP_ARTIST_SQL);

        String json = okBody(get(URL).param("size", "1"));

        Number artistId = JsonPath.read(json, "$.content[0].artistId");
        Number units = JsonPath.read(json, "$.content[0].totalUnitsSold");
        Object revenue = JsonPath.read(json, "$.content[0].totalSalesRevenue");

        assertThat(artistId.intValue()).isEqualTo(((Number) expected.get("artist_id")).intValue());
        assertThat(units.longValue()).isEqualTo(((Number) expected.get("units")).longValue());
        assertThat(decimal(revenue)).isEqualByComparingTo((BigDecimal) expected.get("revenue"));
    }

    @Test
    @Transactional
    @WithMockUser(authorities = "USER")
    void revenueUsesPricePaidNotCurrentCatalogPrice() throws Exception {
        String before = okBody(get(URL).param("size", "1"));
        Number artistId = JsonPath.read(before, "$.content[0].artistId");
        BigDecimal revenueBefore = decimal(JsonPath.read(before, "$.content[0].totalSalesRevenue"));

        // Raise the catalog price of every track by this artist. Rolled back after the test.
        jdbc.update("""
                UPDATE track SET unit_price = unit_price + 100
                WHERE album_id IN (SELECT album_id FROM album WHERE artist_id = ?)
                """, artistId.intValue());

        String after = okBody(get(URL).param("size", "1"));
        BigDecimal revenueAfter = decimal(JsonPath.read(after, "$.content[0].totalSalesRevenue"));

        assertThat(revenueAfter).isEqualByComparingTo(revenueBefore);
    }

    // ---------- Sorting and paging ----------

    @Test
    @WithMockUser(authorities = "USER")
    void resultsAreSortedByRevenueHighestFirst() throws Exception {
        String json = okBody(get(URL).param("size", "20"));
        List<Object> revenues = JsonPath.read(json, "$.content[*].totalSalesRevenue");

        assertThat(revenues).hasSizeGreaterThan(1);
        for (int i = 0; i < revenues.size() - 1; i++) {
            assertThat(decimal(revenues.get(i))).isGreaterThanOrEqualTo(decimal(revenues.get(i + 1)));
        }
    }

    @Test
    @WithMockUser(authorities = "USER")
    void totalElementsCountsArtistsWithSales() throws Exception {
        Long artistsWithSales = jdbc.queryForObject(ARTISTS_WITH_SALES_SQL, Long.class);

        mockMvc.perform(get(URL).param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(artistsWithSales));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void consecutivePagesDoNotOverlap() throws Exception {
        List<Integer> page0 = JsonPath.read(okBody(get(URL).param("size", "5").param("page", "0")),
                "$.content[*].artistId");
        List<Integer> page1 = JsonPath.read(okBody(get(URL).param("size", "5").param("page", "1")),
                "$.content[*].artistId");

        assertThat(page0).hasSize(5);
        assertThat(page1).hasSize(5);
        assertThat(page1).doesNotContainAnyElementsOf(page0);
    }

    @Test
    @WithMockUser(authorities = "USER")
    void oversizedPageIsCappedAt100() throws Exception {
        mockMvc.perform(get(URL).param("size", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void sortParameterReturns400() throws Exception {
        mockMvc.perform(get(URL).param("sort", "artistName"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Security ---------- 

    @Test
    @WithMockUser(authorities = "ADMIN")
    void adminCanReadTheRanking() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isOk());
    }

    @Test
    void anonymousIsDenied() throws Exception {
        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }
}