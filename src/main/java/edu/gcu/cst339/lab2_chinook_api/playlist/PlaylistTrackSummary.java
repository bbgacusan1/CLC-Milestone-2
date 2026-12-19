package edu.gcu.cst339.lab2_chinook_api.playlist;

/**
 * Read-only query message describing one track on a playlist, with the album,
 * artist and genre names already joined in. It is not a persistence entity.
 *
 * @param trackId      the track ID
 * @param trackName    the track name
 * @param albumTitle   the album title, or {@code null} if the track has no album
 * @param artistName   the artist name, or {@code null} if the track has no album
 * @param genreName    the genre name, or {@code null} if the track has no genre
 * @param milliseconds the length of the track in milliseconds
 */
public record PlaylistTrackSummary(
        Integer trackId,
        String trackName,
        String albumTitle,
        String artistName,
        String genreName,
        Integer milliseconds) {
}