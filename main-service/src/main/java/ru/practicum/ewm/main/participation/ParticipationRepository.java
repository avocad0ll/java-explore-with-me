package ru.practicum.ewm.main.participation;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.participation.ParticipationDto.Request;
import ru.practicum.ewm.main.participation.ParticipationDto.Status;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
public class ParticipationRepository {

    private static final String SELECT = "SELECT id, event_id, requester_id, created, status FROM participation_requests";
    private static final String RETURNING = " RETURNING id, event_id, requester_id, created, status";
    private static final RowMapper<Request> MAPPER = (row, rowNum) -> new Request(
            row.getLong("id"),
            row.getLong("event_id"),
            row.getLong("requester_id"),
            row.getObject("created", LocalDateTime.class),
            Status.valueOf(row.getString("status"))
    );

    private final NamedParameterJdbcTemplate jdbc;

    public ParticipationRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Request create(long eventId, long requesterId, LocalDateTime created, Status status) {
        return Objects.requireNonNull(jdbc.queryForObject("""
                INSERT INTO participation_requests (event_id, requester_id, created, status)
                VALUES (:event, :requester, :created, :status)
                """ + RETURNING, Map.of("event", eventId, "requester", requesterId,
                "created", created, "status", status.name()), MAPPER));
    }

    public Request findOwned(long userId, long requestId) {
        return jdbc.query(SELECT + " WHERE id = :id AND requester_id = :requester",
                        Map.of("id", requestId, "requester", userId), MAPPER)
                .stream().findFirst().orElseThrow(() -> notFound(requestId));
    }

    public Request cancel(long userId, long requestId) {
        return jdbc.query("""
                        UPDATE participation_requests SET status = 'CANCELED'
                        WHERE id = :id AND requester_id = :requester
                        """ + RETURNING, Map.of("id", requestId, "requester", userId), MAPPER)
                .stream().findFirst().orElseThrow(() -> notFound(requestId));
    }

    public List<Request> listOwn(long userId) {
        return jdbc.query(SELECT + " WHERE requester_id = :requester ORDER BY id", Map.of("requester", userId), MAPPER);
    }

    public List<Request> listEvent(long eventId) {
        return jdbc.query(SELECT + " WHERE event_id = :event ORDER BY id", Map.of("event", eventId), MAPPER);
    }

    public List<Request> listSelected(long eventId, Collection<Long> ids) {
        return jdbc.query(SELECT + " WHERE event_id = :event AND id IN (:ids) ORDER BY id",
                Map.of("event", eventId, "ids", ids), MAPPER);
    }

    public long countConfirmed(long eventId) {
        return Objects.requireNonNull(jdbc.queryForObject("""
                SELECT COUNT(*) FROM participation_requests WHERE event_id = :event AND status = 'CONFIRMED'
                """, Map.of("event", eventId), Long.class));
    }

    public List<Request> updatePending(long eventId, Status status, Collection<Long> ids) {
        if (ids != null && ids.isEmpty()) {
            return List.of();
        }
        var params = new MapSqlParameterSource().addValue("event", eventId).addValue("status", status.name());
        String sql = """
                UPDATE participation_requests SET status = :status
                WHERE event_id = :event AND status = 'PENDING'
                """;
        if (ids != null) {
            sql += " AND id IN (:ids)";
            params.addValue("ids", ids);
        }
        return jdbc.query(sql + RETURNING, params, MAPPER).stream()
                .sorted(Comparator.comparingLong(Request::id)).toList();
    }

    private ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Request " + id + " was not found");
    }
}
