package edu.gcu.cst339.lab2_chinook_api.track;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Track} entities, keyed by the
 * {@code Integer} track ID.
 *
 * <p>Spring generates the implementation at runtime. The inherited CRUD
 * methods support the track CRUD API, and {@link #searchSummaries(Pageable)}
 * supports the catalog search.</p>
 */
interface TrackRepository extends JpaRepository<Track, Integer> {

    /**
     * Returns one page of track summaries for the catalog search, optionally
     * filtered. A single query joins track to album, artist, genre and media
     * type, so the names are returned without extra requests.
     *
     * <p>Every filter is optional: a {@code null} filter is ignored. Album,
     * artist and genre use {@code LEFT JOIN} because a track may have no album
     * or genre; an inner join would silently drop those tracks. Media type is
     * required, so it uses an inner join. The count query applies the same
     * filters, so the page total is the number of matching tracks.</p>
     *
     * @param artist          case-insensitive text the artist name must contain, or {@code null}
     * @param genre           genre name to match exactly (ignoring case), or {@code null}
     * @param minPrice        minimum unit price (inclusive), or {@code null}
     * @param maxPrice        maximum unit price (inclusive), or {@code null}
     * @param maxMilliseconds maximum track length in milliseconds (inclusive), or {@code null}
     * @param pageable        the requested page number, page size and sort
     * @return the requested page of {@link TrackSummary} records, including the
     *         total number of matching tracks
     */
    @Query(value = """
        SELECT new edu.gcu.cst339.lab2_chinook_api.track.TrackSummary(
            t.trackId, t.name, al.title, ar.name, g.name, mt.name,
            t.milliseconds, t.unitPrice)
        FROM Track t
        LEFT JOIN Album al ON t.albumId = al.albumId
        LEFT JOIN Artist ar ON al.artistId = ar.artistId
        LEFT JOIN Genre g ON t.genreId = g.genreId
        JOIN MediaType mt ON t.mediaTypeId = mt.mediaTypeId
        WHERE (CAST(:artist AS string) IS NULL
                OR LOWER(ar.name) LIKE LOWER(CONCAT('%', CAST(:artist AS string), '%')))
          AND (CAST(:genre AS string) IS NULL
                OR LOWER(g.name) = LOWER(CAST(:genre AS string)))
          AND (CAST(:minPrice AS bigdecimal) IS NULL OR t.unitPrice >= :minPrice)
          AND (CAST(:maxPrice AS bigdecimal) IS NULL OR t.unitPrice <= :maxPrice)
          AND (CAST(:maxMilliseconds AS integer) IS NULL OR t.milliseconds <= :maxMilliseconds)
        """,
        countQuery = """
        SELECT COUNT(t)
        FROM Track t
        LEFT JOIN Album al ON t.albumId = al.albumId
        LEFT JOIN Artist ar ON al.artistId = ar.artistId
        LEFT JOIN Genre g ON t.genreId = g.genreId
        WHERE (CAST(:artist AS string) IS NULL
                OR LOWER(ar.name) LIKE LOWER(CONCAT('%', CAST(:artist AS string), '%')))
          AND (CAST(:genre AS string) IS NULL
                OR LOWER(g.name) = LOWER(CAST(:genre AS string)))
          AND (CAST(:minPrice AS bigdecimal) IS NULL OR t.unitPrice >= :minPrice)
          AND (CAST(:maxPrice AS bigdecimal) IS NULL OR t.unitPrice <= :maxPrice)
          AND (CAST(:maxMilliseconds AS integer) IS NULL OR t.milliseconds <= :maxMilliseconds)
        """)
        Page<TrackSummary> searchSummaries(
                @Param("artist") String artist,
                @Param("genre") String genre,
                @Param("minPrice") BigDecimal minPrice,
                @Param("maxPrice") BigDecimal maxPrice,
                @Param("maxMilliseconds") Integer maxMilliseconds,
                Pageable pageable);
}
