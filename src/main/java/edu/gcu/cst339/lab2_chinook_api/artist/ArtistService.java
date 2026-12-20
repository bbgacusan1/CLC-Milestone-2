package edu.gcu.cst339.lab2_chinook_api.artist;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic for Chinook artists.
 *
 * <p>Converts between {@link Artist} entities and {@link ArtistDto} objects,
 * throws {@link ArtistNotFoundException} for unknown IDs, and runs each
 * operation in a transaction. It also returns the artist sales ranking, which
 * is calculated in the database.</p>
 */
@Service
class ArtistService {
    private final ArtistRepository artistRepository; 

    /**
     * Creates the service. Spring injects the repository through this constructor.
     *
     * @param artistRepository the repository used to read and write artists
     */
    ArtistService(ArtistRepository artistRepository) {
        this.artistRepository = artistRepository;
    }
    
    /**
     * Returns every artist in the database.
     *
     * @return all artists as DTOs; an empty list if the table is empty
     */
    @Transactional(readOnly = true)
    List<ArtistDto> findAll() {
        return artistRepository.findAll().stream()
            .map(ArtistDto::fromEntity)
            .toList();
    }

    /**
     * Returns the artist with the given ID.
     *
     * @param id the artist ID to look up
     * @return the matching artist as a DTO
     * @throws ArtistNotFoundException if no artist has the given ID
     */
    @Transactional(readOnly = true)
    ArtistDto findById(Integer id) {
        return artistRepository.findById(id)
            .map(ArtistDto::fromEntity)
            .orElseThrow(() -> new ArtistNotFoundException(id));
    }

    /**
     * Saves a new artist. Any {@code artistId} in the DTO is ignored because the
     * database generates the ID.
     *
     * @param dto the name of the new artist
     * @return the saved artist, including its generated ID
     */
    @Transactional
    ArtistDto create(ArtistDto dto) {
        Artist saved = artistRepository.save(new Artist(dto.name()));
        return ArtistDto.fromEntity(saved);
    }

    /**
     * Replaces the name of an existing artist.
     *
     * <p>The entity is changed inside the transaction and JPA writes the change
     * when the transaction commits, so no explicit {@code save} call is needed.</p>
     *
     * @param id  the ID of the artist to update
     * @param dto the new name; any {@code artistId} in the DTO is ignored
     * @return the updated artist
     * @throws ArtistNotFoundException if no artist has the given ID
     */
    @Transactional
    ArtistDto update(Integer id, ArtistDto dto) {
        Artist artist = artistRepository.findById(id)
            .orElseThrow(() -> new ArtistNotFoundException(id));
        artist.setName(dto.name());
        return ArtistDto.fromEntity(artist);
    }

    /**
     * Deletes the artist with the given ID.
     *
     * @param id the ID of the artist to delete
     * @throws ArtistNotFoundException if no artist has the given ID
     */
    @Transactional
    void delete(Integer id) {
        if (!artistRepository.existsById(id)) {
            throw new ArtistNotFoundException(id);
        }
        artistRepository.deleteById(id);
    }

    /**
     * Returns one page of artists ranked by total sales revenue, highest first.
     *
     * <p>The ranking always sorts by revenue, so a client-supplied sort is
     * rejected rather than silently ignored or combined with the query's own
     * order.</p>
     *
     * @param pageable the requested page number and size
     * @return one page of artist sales summaries, including the total number of
     *         artists with sales
     * @throws ResponseStatusException with HTTP 400 if a sort was requested
     */
    @Transactional(readOnly = true)
    Page<ArtistSalesSummary> getSalesRanking(Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The sales ranking is always sorted by revenue; the sort parameter is not supported.");
        }
        return artistRepository.findSalesRanking(pageable);
    }
}
