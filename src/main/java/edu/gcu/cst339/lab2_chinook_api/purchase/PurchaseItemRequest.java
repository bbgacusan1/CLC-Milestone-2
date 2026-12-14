package edu.gcu.cst339.lab2_chinook_api.purchase;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * One item in a purchase request: which track and how many.
 *
 * @param trackId  the ID of the track to buy; required
 * @param quantity the number of units to buy; required, greater than zero
 */
public record PurchaseItemRequest(
        @NotNull Integer trackId,
        @NotNull @Positive Integer quantity) {
}
