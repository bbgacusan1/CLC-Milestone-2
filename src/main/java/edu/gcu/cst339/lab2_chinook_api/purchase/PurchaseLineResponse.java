package edu.gcu.cst339.lab2_chinook_api.purchase;

import java.math.BigDecimal;

/**
 * One saved line of a completed purchase.
 *
 * @param invoiceLineId the generated invoice line ID
 * @param trackId       the purchased track's ID
 * @param trackName     the purchased track's name
 * @param unitPrice     the price charged for one unit
 * @param quantity      the number of units purchased
 * @param extendedPrice unitPrice multiplied by quantity
 */
public record PurchaseLineResponse(
        Integer invoiceLineId,
        Integer trackId,
        String trackName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal extendedPrice) {
}
