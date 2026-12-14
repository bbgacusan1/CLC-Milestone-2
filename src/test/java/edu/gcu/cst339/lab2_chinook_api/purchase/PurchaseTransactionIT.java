package edu.gcu.cst339.lab2_chinook_api.purchase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import edu.gcu.cst339.lab2_chinook_api.invoiceline.InvoiceLineService;

/**
 * Story 1 (Record a Complete Purchase): proves that {@link PurchaseService}
 * commits a complete purchase and rolls back a failed one.
 *
 * <p>This class is deliberately <strong>not</strong> {@code @Transactional}.
 * If it were, the test framework would roll back every change itself and the
 * rollback test would prove nothing about the service. Each call therefore
 * really commits or really rolls back in the database, and the success test
 * deletes the rows it created.</p>
 */
@SpringBootTest
class PurchaseTransactionIT {

    private static final int CUSTOMER_ID = 12;
    private static final int TRACK_A = 42;
    private static final int TRACK_B = 57;

    @Autowired
    private PurchaseService purchaseService;

    // A real InvoiceLineService that the rollback test can tell to fail.
    @MockitoSpyBean
    private InvoiceLineService invoiceLineService;

    @Autowired
    private JdbcTemplate jdbc;

    private static PurchaseRequest twoItemPurchase() {
        return new PurchaseRequest(CUSTOMER_ID, List.of(
                new PurchaseItemRequest(TRACK_A, 1),
                new PurchaseItemRequest(TRACK_B, 2)));
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void failureAfterPersistenceBegan_leavesNoPartialPurchase() {
        int invoicesBefore = count("invoice");
        int linesBefore = count("invoice_line");

        // First line saves normally; the second line throws. By then the invoice
        // and the first line have already been inserted inside the transaction.
        doCallRealMethod()
                .doThrow(new IllegalStateException("Simulated failure while saving the second line"))
                .when(invoiceLineService).createForPurchase(any(), any(), any(), any());

        assertThatThrownBy(() -> purchaseService.purchase(twoItemPurchase()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Simulated failure");

        // The service's transaction rolled back: no invoice and no lines remain.
        assertThat(count("invoice")).isEqualTo(invoicesBefore);
        assertThat(count("invoice_line")).isEqualTo(linesBefore);
    }

    @Test
    void successfulPurchase_commitsInvoiceAndLinesWithMatchingTotal() {
        PurchaseResponse response = purchaseService.purchase(twoItemPurchase());
        Integer invoiceId = response.invoiceId();
        try {
            BigDecimal savedTotal = jdbc.queryForObject(
                    "SELECT total FROM invoice WHERE invoice_id = ?", BigDecimal.class, invoiceId);
            BigDecimal sumOfLines = jdbc.queryForObject(
                    "SELECT SUM(unit_price * quantity) FROM invoice_line WHERE invoice_id = ?",
                    BigDecimal.class, invoiceId);
            Integer lineCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM invoice_line WHERE invoice_id = ?", Integer.class, invoiceId);
            Integer linesWithCatalogPrice = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM invoice_line il JOIN track t ON t.track_id = il.track_id
                    WHERE il.invoice_id = ? AND il.unit_price = t.unit_price
                    """, Integer.class, invoiceId);

            assertThat(lineCount).isEqualTo(2);
            assertThat(linesWithCatalogPrice).isEqualTo(2);
            assertThat(savedTotal).isEqualByComparingTo(sumOfLines);
            assertThat(response.total()).isEqualByComparingTo(savedTotal);
        } finally {
            // Committed for real, so clean up.
            jdbc.update("DELETE FROM invoice_line WHERE invoice_id = ?", invoiceId);
            jdbc.update("DELETE FROM invoice WHERE invoice_id = ?", invoiceId);
        }
    }
}
