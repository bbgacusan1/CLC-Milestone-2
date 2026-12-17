package edu.gcu.cst339.lab2_chinook_api.track;

import java.math.BigDecimal;

/**
 * Read-only query message for the track catalog search. Combines data from
 * track, album, artist, genre and media_type; it is not a persistence entity.
 */
record TrackSummary(
        Integer trackId,
        String trackName,
        String albumTitle,
        String artistName,
        String genreName,
        String mediaTypeName,
        Integer milliseconds,
        BigDecimal unitPrice) {
}