package edu.gcu.cst339.lab2_chinook_api.playlist;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic for Chinook playlists.
 *
 * <p>Converts between playlist entities and DTOs. Instead of throwing an
 * exception for an unknown ID, the read and update methods return an empty
 * {@code Optional} and the delete method returns {@code false}; the controller
 * turns those results into HTTP 404. The one exception is an unsupported sort
 * field on the playlist contents, which is rejected with HTTP 400.</p>
 */
@Service  // tells Spring: "create one of these and manage it" (a Spring bean)
public class PlaylistService {

    /**
     * Track fields that the playlist contents may be sorted by. The query sorts
     * on the track itself, so joined values such as the artist name are not supported.
     */
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("trackId", "name", "milliseconds");

    // The service HAS a repository and calls it. It does not implement it.
    private final PlaylistRepository playlistRepository;

    /**
     * Creates the service. Spring injects the generated repository through this constructor.
     *
     * @param playlistRepository the repository used to read and write playlists
     */
    public PlaylistService(PlaylistRepository playlistRepository) {
        this.playlistRepository = playlistRepository;
    }

    /**
     * Returns every playlist in the database.
     *
     * @return all playlists as DTOs; an empty list if the table is empty
     */
    public List<PlaylistDto> getAllPlaylists() {
        return playlistRepository.findAll().stream()
                .map(PlaylistDto::fromEntity)      // run toDto() on each Playlist  
                .toList();
    }

    /**
     * Looks up a playlist by its ID.
     *
     * @param id the playlist ID to look up
     * @return the matching playlist, or an empty {@code Optional} if no playlist has that ID
     */
    public Optional<PlaylistDto> getPlaylistById(Integer id) {
        return playlistRepository.findById(id).map(PlaylistDto::fromEntity);
    }

    /**
     * Returns the contents of a playlist: its name, totals for the whole
     * playlist, and one page of its tracks.
     *
     * @param playlistId the ID of the playlist
     * @param pageable   the requested page number, page size and sort
     * @return the playlist contents, or an empty {@code Optional} if no playlist has that ID
     * @throws ResponseStatusException with HTTP 400 if the sort names an unsupported field
     */
    public Optional<PlaylistContents> getPlaylistContents(Integer playlistId, Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unsupported sort field '" + order.getProperty()
                        + "'. Allowed: " + SORTABLE_FIELDS);
            }
        }

        return playlistRepository.findById(playlistId).map(playlist -> {
            PlaylistTotals totals = playlistRepository.findTotals(playlistId);
            Page<PlaylistTrackSummary> tracks =
                    playlistRepository.findTrackSummaries(playlistId, pageable);
            return new PlaylistContents(playlist.getPlaylistId(), playlist.getName(),
                    totals.trackCount(), totals.totalMilliseconds(), tracks);
        });
    }


    /**
     * Saves a new playlist. Any {@code playlistId} in the DTO is ignored because
     * the database generates the ID.
     *
     * @param dto the name of the new playlist
     * @return the saved playlist, including its generated ID
     */
    public PlaylistDto createPlaylist(PlaylistDto dto) {
        Playlist playlist = new Playlist();
        playlist.setName(dto.name());          // dto.name(), not getName(): it's a record
        return PlaylistDto.fromEntity(playlistRepository.save(playlist));
    }

    /**
     * Replaces the name of an existing playlist and saves it.
     *
     * @param id  the ID of the playlist to update
     * @param dto the new name; any {@code playlistId} in the DTO is ignored
     * @return the updated playlist, or an empty {@code Optional} if no playlist has that ID
     */
    public Optional<PlaylistDto> updatePlaylist(Integer id, PlaylistDto dto) {
        return playlistRepository.findById(id).map(playlist -> {
            playlist.setName(dto.name());
            return PlaylistDto.fromEntity(playlistRepository.save(playlist));
        });
    }

    /**
     * Deletes the playlist with the given ID.
     *
     * @param id the ID of the playlist to delete
     * @return {@code true} if the playlist was deleted, or {@code false} if no
     *         playlist has that ID
     */
    public boolean deletePlaylist(Integer id) {
        if (!playlistRepository.existsById(id)) {
            return false;
        }
        playlistRepository.deleteById(id);
        return true;
    }

 
}
