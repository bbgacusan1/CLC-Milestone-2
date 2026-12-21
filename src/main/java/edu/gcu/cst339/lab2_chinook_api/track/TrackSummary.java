package edu.gcu.cst339.lab2_chinook_api.track;

import java.math.BigDecimal;

/**
 * Read-only query message for the track catalog search. Combines data from
 * track, album, artist, genre and media_type; it is not a persistence entity.
 *
 * @param trackId       the track ID
 * @param trackName     the track name
 * @param albumTitle    the album title, or {@code null} if the track has no album
 * @param artistName    the artist name, or {@code null} if the track has no album
 * @param genreName     the genre name, or {@code null} if the track has no genre
 * @param mediaTypeName the media type (file format) name
 * @param milliseconds  the length of the track in milliseconds
 * @param unitPrice     the price of one purchase of the track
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