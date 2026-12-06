package ru.practicum.ewm.main.compilation;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Repository
public class CompilationRepository {

    private static final String SELECT = "SELECT id, pinned, title FROM compilations";
    private static final RowMapper<Entry> MAPPER =
            (row, rowNum) -> new Entry(row.getLong("id"), row.getBoolean("pinned"), row.getString("title"));

    private final NamedParameterJdbcTemplate jdbc;

    public CompilationRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Entry create(boolean pinned, String title) {
        return Objects.requireNonNull(jdbc.queryForObject(
                "INSERT INTO compilations (pinned, title) VALUES (:pinned, :title) RETURNING id, pinned, title",
                Map.of("pinned", pinned, "title", title), MAPPER));
    }

    public Entry update(long id, Boolean pinned, String title) {
        var params = new MapSqlParameterSource().addValue("id", id).addValue("pinned", pinned).addValue("title", title);
        return jdbc.query("""
                        UPDATE compilations SET pinned = COALESCE(:pinned, pinned), title = COALESCE(:title, title)
                        WHERE id = :id RETURNING id, pinned, title
                        """, params, MAPPER)
                .stream().findFirst().orElseThrow(() -> notFound(id));
    }

    public Entry find(long id) {
        return jdbc.query(SELECT + " WHERE id = :id", Map.of("id", id), MAPPER)
                .stream().findFirst().orElseThrow(() -> notFound(id));
    }

    public List<Entry> list(Boolean pinned, int from, int size) {
        var params = new MapSqlParameterSource().addValue("from", from).addValue("size", size);
        String sql = SELECT;
        if (pinned != null) {
            sql += " WHERE pinned = :pinned";
            params.addValue("pinned", pinned);
        }
        return jdbc.query(sql + " ORDER BY id LIMIT :size OFFSET :from", params, MAPPER);
    }

    public void delete(long id) {
        if (jdbc.update("DELETE FROM compilations WHERE id = :id", Map.of("id", id)) == 0) {
            throw notFound(id);
        }
    }

    public int replaceEvents(long id, Set<Long> events) {
        jdbc.update("DELETE FROM compilation_events WHERE compilation_id = :id", Map.of("id", id));
        if (events.isEmpty()) {
            return 0;
        }
        return jdbc.update("""
                INSERT INTO compilation_events (compilation_id, event_id)
                SELECT :id, id FROM events WHERE id IN (:events)
                """, Map.of("id", id, "events", events));
    }

    private ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Compilation " + id + " was not found");
    }

    public record Entry(long id, boolean pinned, String title) {
    }
}
