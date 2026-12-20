package edu.gcu.cst339.lab2_chinook_api.artist;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Spring Data JPA repository for {@link Artist} entities, keyed by the
 * {@code Integer} artist ID.
 *
 * <p>Spring generates the implementation at runtime. The inherited CRUD methods
 * support the artist CRUD API, and {@link #findSalesRanking(Pageable)} supports
 * the artist sales ranking report.</p>
 */
interface ArtistRepository extends JpaRepository<Artist, Integer> {

    /**
     * Returns one page of artists ranked by total sales revenue, highest first.
     *
     * <p>The joins, sums and sorting all run in PostgreSQL. Revenue is
     * {@code InvoiceLine.unitPrice * quantity}, the price paid at the time of
     * sale. Ties are broken by artist ID so that paging is stable. Only artists
     * with at least one sale are included, and the count query counts those
     * artists rather than invoice lines.</p>
     *
     * @param pageable the page number and size; must be unsorted because the
     *                 query sets its own order
     * @return one page of artist sales summaries
     */
    @Query(value = """
            SELECT new edu.gcu.cst339.lab2_chinook_api.artist.ArtistSalesSummary(
                ar.artistId, ar.name, SUM(il.quantity), SUM(il.unitPrice * il.quantity))
            FROM InvoiceLine il
            JOIN Track t   ON t.trackId = il.trackId
            JOIN Album al  ON al.albumId = t.albumId
            JOIN Artist ar ON ar.artistId = al.artistId
            GROUP BY ar.artistId, ar.name
            ORDER BY SUM(il.unitPrice * il.quantity) DESC, ar.artistId
            """,
            countQuery = """
            SELECT COUNT(DISTINCT al.artistId)
            FROM InvoiceLine il
            JOIN Track t  ON t.trackId = il.trackId
            JOIN Album al ON al.albumId = t.albumId
            """)
    Page<ArtistSalesSummary> findSalesRanking(Pageable pageable);
}