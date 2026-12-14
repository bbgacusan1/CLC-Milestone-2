package edu.gcu.cst339.lab2_chinook_api.purchase;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story 1 (Record a Complete Purchase): HTTP-level tests for
 * {@code POST /api/invoices/purchase}.
 *
 * <p>Requests run through the real Spring Security filter chain and the real
 * database. The class is {@code @Transactional}, so purchases created here are
 * rolled back after each test. Rollback of the service's own transaction is
 * proved separately in {@link PurchaseTransactionIT}.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PurchaseControllerIT {

    private static final String URL = "/api/invoices/purchase";

    // Existing Chinook rows used by the tests.
    private static final int CUSTOMER_ID = 12;
    private static final int TRACK_A = 42;
    private static final int TRACK_B = 57;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    // A logged-in caller holding exactly one authority ("USER" or "ADMIN").
    private static RequestPostProcessor caller(String authority) {
        return user("purchase-test-" + authority.toLowerCase())
                .authorities(new SimpleGrantedAuthority(authority));
    }

    private BigDecimal priceOf(int trackId) {
        return jdbc.queryForObject("SELECT unit_price FROM track WHERE track_id = ?", BigDecimal.class, trackId);
    }

    private static String validBody() {
        return """
                { "customerId": %d,
                  "items": [ { "trackId": %d, "quantity": 1 },
                             { "trackId": %d, "quantity": 2 } ] }
                """.formatted(CUSTOMER_ID, TRACK_A, TRACK_B);
    }

    // ---------- Success ----------

    @Test
    void adminPurchase_returns201WithServerCalculatedPricesAndTotal() throws Exception {
        BigDecimal priceA = priceOf(TRACK_A);
        BigDecimal priceB = priceOf(TRACK_B);
        BigDecimal expectedTotal = priceA.add(priceB.multiply(BigDecimal.valueOf(2)));

        mockMvc.perform(post(URL).with(caller("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/invoices/")))
                .andExpect(jsonPath("$.invoiceId").isNumber())
                .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
                .andExpect(jsonPath("$.total").value(expectedTotal.doubleValue()))
                .andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.lines[0].trackId").value(TRACK_A))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(priceA.doubleValue()))
                .andExpect(jsonPath("$.lines[1].trackId").value(TRACK_B))
                .andExpect(jsonPath("$.lines[1].quantity").value(2))
                .andExpect(jsonPath("$.lines[1].extendedPrice")
                        .value(priceB.multiply(BigDecimal.valueOf(2)).doubleValue()));
    }

    @Test
    void clientSuppliedPriceFieldsAreIgnored() throws Exception {
        String body = """
                { "customerId": %d, "total": 0.01,
                  "items": [ { "trackId": %d, "quantity": 1, "unitPrice": 0.01 } ] }
                """.formatted(CUSTOMER_ID, TRACK_A);

        mockMvc.perform(post(URL).with(caller("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(priceOf(TRACK_A).doubleValue()));
    }

    // ---------- Validation: 400 ----------

    @Test
    void emptyItems_returns400() throws Exception {
        postAsAdmin("{ \"customerId\": 12, \"items\": [] }").andExpect(status().isBadRequest());
    }

    @Test
    void missingCustomerId_returns400() throws Exception {
        postAsAdmin("{ \"items\": [ { \"trackId\": 42, \"quantity\": 1 } ] }").andExpect(status().isBadRequest());
    }

    @Test
    void zeroQuantity_returns400() throws Exception {
        postAsAdmin("{ \"customerId\": 12, \"items\": [ { \"trackId\": 42, \"quantity\": 0 } ] }")
                .andExpect(status().isBadRequest());
    }

    @Test
    void negativeQuantity_returns400() throws Exception {
        postAsAdmin("{ \"customerId\": 12, \"items\": [ { \"trackId\": 42, \"quantity\": -1 } ] }")
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateTrack_returns400() throws Exception {
        postAsAdmin("""
                { "customerId": 12, "items": [ { "trackId": 42, "quantity": 1 },
                                               { "trackId": 42, "quantity": 1 } ] }
                """).andExpect(status().isBadRequest());
    }

    // ---------- Unknown references: 404 ----------

    @Test
    void unknownCustomer_returns404() throws Exception {
        postAsAdmin("{ \"customerId\": 999999, \"items\": [ { \"trackId\": 42, \"quantity\": 1 } ] }")
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownTrack_returns404() throws Exception {
        postAsAdmin("{ \"customerId\": 12, \"items\": [ { \"trackId\": 999999, \"quantity\": 1 } ] }")
                .andExpect(status().isNotFound());
    }

    // ---------- Security ----------

    @Test
    void anonymous_returns401() throws Exception {
        mockMvc.perform(post(URL).accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void user_returns403() throws Exception {
        mockMvc.perform(post(URL).with(caller("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions postAsAdmin(String body) throws Exception {
        return mockMvc.perform(post(URL).with(caller("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
