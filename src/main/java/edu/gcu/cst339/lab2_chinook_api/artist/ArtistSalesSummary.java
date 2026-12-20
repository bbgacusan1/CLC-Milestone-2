package edu.gcu.cst339.lab2_chinook_api.artist;

import java.math.BigDecimal;

/**
 * One artist's sales totals in the artist sales ranking.
 *
 * <p>This is a query DTO, not a CRUD DTO: it is built by one database query
 * that joins {@code InvoiceLine}, {@code Track}, {@code Album} and
 * {@code Artist}. Revenue uses the price stored on each invoice line (the
 * price actually paid), not the track's current catalog price.</p>
 *
 * @param artistId          the artist ID
 * @param artistName        the artist's name
 * @param totalUnitsSold    the total quantity of the artist's tracks sold
 * @param totalSalesRevenue the sum of unit price times quantity over all of
 *                          the artist's invoice lines
 */
public record ArtistSalesSummary(
        Integer artistId,
        String artistName,
        Long totalUnitsSold,
        BigDecimal totalSalesRevenue) {
}