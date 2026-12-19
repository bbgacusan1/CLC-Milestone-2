package edu.gcu.cst339.lab2_chinook_api.playlist;

import org.springframework.data.domain.Page;

/**
 * Response message for the playlist contents endpoint: the playlist's name,
 * totals for the whole playlist, and one page of its tracks.
 *
 * @param playlistId        the playlist ID
 * @param playlistName      the playlist name
 * @param trackCount        the number of tracks on the whole playlist, not just this page
 * @param totalMilliseconds the combined length of the whole playlist in milliseconds
 * @param tracks            the requested page of track summaries
 */
public record PlaylistContents(
        Integer playlistId,
        String playlistName,
        Long trackCount,
        Long totalMilliseconds,
        Page<PlaylistTrackSummary> tracks) {
}
