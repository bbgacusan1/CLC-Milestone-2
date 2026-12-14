package edu.gcu.cst339.lab2_chinook_api.purchase;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for recording a complete purchase.
 *
 * <p>The client names the customer and the items only. Prices and the invoice
 * total are calculated by the server, so they are not part of the request.</p>
 *
 * @param customerId the ID of the customer making the purchase; required
 * @param items      the tracks being purchased; at least one
 */
public record PurchaseRequest(
        @NotNull Integer customerId,
        @NotEmpty List<@NotNull @Valid PurchaseItemRequest> items) {
}
