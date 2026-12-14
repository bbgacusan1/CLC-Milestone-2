package edu.gcu.cst339.lab2_chinook_api.track;

import java.math.BigDecimal;

/**
 * Read-only view of a track's current catalog price, shared with other features
 * (such as recording a purchase) without exposing the {@link Track} entity.
 *
 * @param trackId   the track ID
 * @param name      the track name
 * @param unitPrice the current catalog price of one unit of the track
 */
public record TrackPrice(Integer trackId, String name, BigDecimal unitPrice) {
}
