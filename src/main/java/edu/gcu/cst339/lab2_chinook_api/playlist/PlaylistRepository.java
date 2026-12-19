package edu.gcu.cst339.lab2_chinook_api.playlist;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Playlist} entities, keyed by the
 * {@code Integer} playlist ID.
 *
 * <p>Spring generates the implementation at runtime. The inherited CRUD
 * methods support the playlist CRUD API, and the query methods below support
 * the playlist contents endpoint.</p>
 */
interface PlaylistRepository extends JpaRepository<Playlist, Integer> {
    /**
     * Returns one page of the tracks on a playlist, with album, artist and
     * genre names joined in by a single query.
     *
     * <p>The query starts from {@code Track} so a requested sort applies to
     * track fields. Album, artist and genre use {@code LEFT JOIN} because a
     * track may have no album or genre. The count query counts the tracks on
     * this playlist, so the page total is a track count.</p>
     *
     * @param playlistId the playlist whose tracks are requested
     * @param pageable   the requested page number, page size and sort
     * @return the requested page of track summaries; empty if the playlist has no tracks
     */
    @Query(value = """
            SELECT new edu.gcu.cst339.lab2_chinook_api.playlist.PlaylistTrackSummary(
                t.trackId, t.name, al.title, ar.name, g.name, t.milliseconds)
            FROM Track t
            JOIN PlaylistTrack pt ON pt.trackId = t.trackId
            LEFT JOIN Album al ON t.albumId = al.albumId
            LEFT JOIN Artist ar ON al.artistId = ar.artistId
            LEFT JOIN Genre g ON t.genreId = g.genreId
            WHERE pt.playlistId = :playlistId
            """,
            countQuery = """
            SELECT COUNT(t)
            FROM Track t
            JOIN PlaylistTrack pt ON pt.trackId = t.trackId
            WHERE pt.playlistId = :playlistId
            """)
    Page<PlaylistTrackSummary> findTrackSummaries(
            @Param("playlistId") Integer playlistId, Pageable pageable);

    /**
     * Calculates the track count and total length of a whole playlist in the
     * database. An empty playlist returns a count of 0 and a total of 0.
     *
     * @param playlistId the playlist to summarize
     * @return the totals for the playlist
     */
    @Query("""
            SELECT new edu.gcu.cst339.lab2_chinook_api.playlist.PlaylistTotals(
                COUNT(t), COALESCE(SUM(t.milliseconds), 0L))
            FROM Track t
            JOIN PlaylistTrack pt ON pt.trackId = t.trackId
            WHERE pt.playlistId = :playlistId
            """)
    PlaylistTotals findTotals(@Param("playlistId") Integer playlistId);
}
