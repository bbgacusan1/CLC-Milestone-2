package edu.gcu.cst339.lab2_chinook_api.purchase;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response body describing a completed purchase.
 *
 * @param invoiceId      the generated invoice ID
 * @param customerId     the customer who made the purchase
 * @param invoiceDate    the date and time the purchase was recorded
 * @param billingCity    the billing city copied from the customer
 * @param billingCountry the billing country copied from the customer
 * @param total          the invoice total, equal to the sum of the line extended prices
 * @param lines          the saved invoice lines
 */
public record PurchaseResponse(
        Integer invoiceId,
        Integer customerId,
        LocalDateTime invoiceDate,
        String billingCity,
        String billingCountry,
        BigDecimal total,
        List<PurchaseLineResponse> lines) {
}
