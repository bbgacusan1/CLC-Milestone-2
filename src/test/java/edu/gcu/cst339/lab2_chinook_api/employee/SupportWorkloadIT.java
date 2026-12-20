package edu.gcu.cst339.lab2_chinook_api.employee;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;

/**
 * Story 4 (Customer Support Workload): integration tests for
 * {@code GET /api/employees/support-workload}.
 *
 * <p>Requests run through the real Spring Security filter chain against the
 * real database. Expected values are calculated with plain SQL, so the tests
 * check the API's numbers independently of the JPQL query.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class SupportWorkloadIT {

    private static final String URL = "/api/employees/support-workload";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    // Calls the endpoint as the current mock user, expects 200 and returns every rep.
    private List<Map<String, Object>> fetchReps() throws Exception {
        String json = mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$");
    }

    private static int idOf(Map<String, Object> rep) {
        return ((Number) rep.get("employeeId")).intValue();
    }

    // JSON numbers come back as Integer or Double; convert them exactly.
    private static BigDecimal decimal(Object jsonNumber) {
        return new BigDecimal(jsonNumber.toString());
    }

    // ---------- Correct values ----------

    @Test
    @WithMockUser(authorities = "USER")
    void customerCountsMatchTheCustomerTable() throws Exception {
        List<Map<String, Object>> reps = fetchReps();

        assertThat(reps).isNotEmpty();
        for (Map<String, Object> rep : reps) {
            Long expected = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM customer WHERE support_rep_id = ?", Long.class, idOf(rep));
            assertThat(((Number) rep.get("customerCount")).longValue())
                    .as("customers assigned to employee %d", idOf(rep))
                    .isEqualTo(expected);
        }
    }

    @Test
    @WithMockUser(authorities = "USER")
    void invoiceCountsAndRevenueMatchSql() throws Exception {
        for (Map<String, Object> rep : fetchReps()) {
            Map<String, Object> expected = jdbc.queryForMap("""
                    SELECT COUNT(i.invoice_id) AS invoices, SUM(i.total) AS revenue
                    FROM customer c
                    JOIN invoice i ON i.customer_id = c.customer_id
                    WHERE c.support_rep_id = ?
                    """, idOf(rep));

            assertThat(((Number) rep.get("invoiceCount")).longValue())
                    .as("invoices for employee %d", idOf(rep))
                    .isEqualTo(((Number) expected.get("invoices")).longValue());
            assertThat(decimal(rep.get("totalRevenue")))
                    .as("revenue for employee %d", idOf(rep))
                    .isEqualByComparingTo((BigDecimal) expected.get("revenue"));
        }
    }

    @Test
    @WithMockUser(authorities = "USER")
    void includesExactlyTheEmployeesWithAssignedCustomers() throws Exception {
        Long repsWithCustomers = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT support_rep_id) FROM customer", Long.class);

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(repsWithCustomers));
    }

    @Test
    @WithMockUser(authorities = "USER")
    void sortedByRevenueHighestFirst() throws Exception {
        List<Map<String, Object>> reps = fetchReps();

        for (int i = 0; i < reps.size() - 1; i++) {
            assertThat(decimal(reps.get(i).get("totalRevenue")))
                    .isGreaterThanOrEqualTo(decimal(reps.get(i + 1).get("totalRevenue")));
        }
    }

    // ---------- Sensitive data ----------

    @Test
    @WithMockUser(authorities = "USER")
    void responseContainsOnlyWorkloadFieldsAndNoContactDetails() throws Exception {
        for (Map<String, Object> rep : fetchReps()) {
            assertThat(rep.keySet()).containsExactlyInAnyOrder(
                    "employeeId", "firstName", "lastName", "title",
                    "customerCount", "invoiceCount", "totalRevenue");
        }
    }

    // ---------- Security ----------

    @Test
    @WithMockUser(authorities = "ADMIN")
    void adminCanReadTheReport() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isOk());
    }

    @Test
    void anonymousIsDenied() throws Exception {
        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }
}