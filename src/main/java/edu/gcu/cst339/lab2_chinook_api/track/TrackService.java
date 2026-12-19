package edu.gcu.cst339.lab2_chinook_api.track;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;


import java.math.BigDecimal;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/**
 * Business logic for Chinook tracks.
 *
 * <p>Converts between track entities and DTOs. Instead of throwing an
 * exception for an unknown ID, the read and update methods return an empty
 * {@code Optional} and the delete method returns {@code false}; the controller
 * turns those results into HTTP 404.</p>
 */
@Service  // tells Spring: "create one of these and manage it" (a Spring bean)
public class TrackService {

    // The service HAS a repository and calls it. It does not implement it.
    private final TrackRepository trackRepository;

    /**
     * Track fields that the catalog search may be sorted by. The search query
     * sorts on the track itself, so sorting by joined values such as the artist
     * name is not supported.
     */
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("trackId", "name", "milliseconds", "unitPrice");

    /**
     * Creates the service. Spring injects the generated repository through this constructor.
     *
     * @param trackRepository the repository used to read and write tracks
     */
    public TrackService(TrackRepository trackRepository) {
        this.trackRepository = trackRepository;
    }

    /**
     * Returns every track in the database.
     *
     * @return all tracks as DTOs; an empty list if the table is empty
     */
    public List<TrackDto> getAllTracks() {
        return trackRepository.findAll().stream()
                .map(TrackDto::fromEntity)      // run toDto() on each Track  
                .toList();
    }

    /**
     * Looks up a track by its ID.
     *
     * @param id the track ID to look up
     * @return the matching track, or an empty {@code Optional} if no track has that ID
     */
    public Optional<TrackDto> getTrackById(Integer id) {
        return trackRepository.findById(id).map(TrackDto::fromEntity);
    }

    /**
     * Returns the current catalog price of each requested track, keyed by track ID.
     *
     * <p>All tracks are loaded with a single query. IDs that do not match a track
     * are simply missing from the result, so callers can compare the key set with
     * the IDs they asked for to find unknown tracks.</p>
     *
     * @param trackIds the IDs of the tracks to look up
     * @return a map from track ID to its name and current price
     */
    @Transactional(readOnly = true)
    public Map<Integer, TrackPrice> findPrices(Collection<Integer> trackIds) {
        return trackRepository.findAllById(trackIds).stream()
                .collect(Collectors.toMap(
                        Track::getTrackId,
                        track -> new TrackPrice(track.getTrackId(), track.getName(), track.getUnitPrice())));
    }

    /**
     * Saves a new track. Any {@code trackId} in the DTO is ignored because the
     * database generates the ID.
     *
     * @param dto the details of the new track
     * @return the saved track, including its generated ID
     */
    public TrackDto createTrack(TrackDto dto) {
        Track track = new Track();
        copyFields(dto, track);        
        return TrackDto.fromEntity(trackRepository.save(track));
    }
    

    /**
     * Replaces every editable field of an existing track and saves it.
     *
     * @param id  the ID of the track to update
     * @param dto the new values; any {@code trackId} in the DTO is ignored
     * @return the updated track, or an empty {@code Optional} if no track has that ID
     */
    public Optional<TrackDto> updateTrack(Integer id, TrackDto dto) {
        return trackRepository.findById(id).map(track -> {
            copyFields(dto, track); 
            return TrackDto.fromEntity(trackRepository.save(track));
        });
    }

    /**
     * Deletes the track with the given ID.
     *
     * @param id the ID of the track to delete
     * @return {@code true} if the track was deleted, or {@code false} if no track has that ID
     */
    public boolean deleteTrack(Integer id) {
        if (!trackRepository.existsById(id)) {
            return false;
        }
        trackRepository.deleteById(id);
        return true;
    }

    /**
     * Returns one page of track summaries for the catalog search, optionally
     * filtered. Sorting is limited to the fields in {@link #SORTABLE_FIELDS};
     * the sort is validated before the database is queried.
     *
     * @param artist          case-insensitive text the artist name must contain, or {@code null}
     * @param genre           genre name to match, ignoring case, or {@code null}
     * @param minPrice        minimum unit price (inclusive), or {@code null}
     * @param maxPrice        maximum unit price (inclusive), or {@code null}
     * @param maxMilliseconds maximum track length in milliseconds (inclusive), or {@code null}
     * @param pageable        the requested page number, page size and sort
     * @return the requested page of track summaries, including the total number of matching tracks
     * @throws ResponseStatusException with HTTP 400 if the sort names an unsupported field
     */
    Page<TrackSummary> searchTracks(String artist, String genre, BigDecimal minPrice,
            BigDecimal maxPrice, Integer maxMilliseconds, Pageable pageable) {

        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unsupported sort field '" + order.getProperty()
                        + "'. Allowed: " + SORTABLE_FIELDS);
            }
        }

        return trackRepository.searchSummaries(artist, genre, minPrice, maxPrice,
                maxMilliseconds, pageable);
    }

    // Copies every editable field from the DTO onto the entity.
    // trackId is skipped because the database generates it.
    private void copyFields(TrackDto dto, Track track) {
        track.setName(dto.name());
        track.setAlbumId(dto.albumId());
        track.setMediaTypeId(dto.mediaTypeId());
        track.setGenreId(dto.genreId());
        track.setComposer(dto.composer());
        track.setMilliseconds(dto.milliseconds());
        track.setBytes(dto.bytes());
        track.setUnitPrice(dto.unitPrice());
    }
}
