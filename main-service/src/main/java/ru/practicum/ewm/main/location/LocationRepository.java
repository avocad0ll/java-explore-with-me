package ru.practicum.ewm.main.location;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.location.LocationDto.NewLocation;
import ru.practicum.ewm.main.location.LocationDto.SavedLocation;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
public class LocationRepository {

    private static final String SELECT = "SELECT id, name, lat, lon, radius FROM locations";
    private static final RowMapper<SavedLocation> MAPPER = (row, rowNum) -> new SavedLocation(
            row.getLong("id"), row.getString("name"), row.getDouble("lat"), row.getDouble("lon"),
            row.getDouble("radius"));

    private final NamedParameterJdbcTemplate jdbc;

    public LocationRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SavedLocation create(NewLocation location) {
        return Objects.requireNonNull(jdbc.queryForObject("""
                INSERT INTO locations (name, lat, lon, radius)
                VALUES (:name, :lat, :lon, :radius)
                RETURNING id, name, lat, lon, radius
                """, Map.of("name", location.name(), "lat", location.lat(), "lon", location.lon(),
                "radius", location.radius()), MAPPER));
    }

    public List<SavedLocation> list(int from, int size) {
        return jdbc.query(SELECT + " ORDER BY id LIMIT :size OFFSET :from",
                Map.of("from", from, "size", size), MAPPER);
    }

    public SavedLocation get(long id) {
        return jdbc.query(SELECT + " WHERE id = :id", Map.of("id", id), MAPPER).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Location " + id + " was not found"));
    }
}
