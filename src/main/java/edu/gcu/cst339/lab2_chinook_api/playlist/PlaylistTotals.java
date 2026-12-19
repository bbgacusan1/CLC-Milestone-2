package edu.gcu.cst339.lab2_chinook_api.playlist;

/**
 * Aggregate figures for one whole playlist, calculated by the database.
 *
 * @param trackCount        the number of tracks on the playlist
 * @param totalMilliseconds the combined length of all tracks in milliseconds,
 *                          or 0 for an empty playlist
 */
public record PlaylistTotals(Long trackCount, Long totalMilliseconds) {
}