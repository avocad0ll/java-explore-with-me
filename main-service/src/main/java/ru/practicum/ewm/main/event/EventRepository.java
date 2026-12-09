package ru.practicum.ewm.main.event;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.catalog.CatalogDto.Category;
import ru.practicum.ewm.main.catalog.CatalogDto.UserShort;
import ru.practicum.ewm.main.event.EventDto.AdminSearch;
import ru.practicum.ewm.main.event.EventDto.Location;
import ru.practicum.ewm.main.event.EventDto.NewEvent;
import ru.practicum.ewm.main.event.EventDto.PublicSearch;
import ru.practicum.ewm.main.event.EventDto.State;
import ru.practicum.ewm.main.event.EventDto.UpdateEvent;
import ru.practicum.ewm.main.event.EventDto.ViewTarget;
import ru.practicum.ewm.main.location.LocationDto.SavedLocation;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class EventRepository {

    private static final String CONFIRMED_REQUESTS = """
            (SELECT COUNT(*) FROM participation_requests r WHERE r.event_id = e.id AND r.status = 'CONFIRMED')
            """;
    private static final String EVENT_COLUMNS = """
            e.*, c.name AS category_name, u.name AS initiator_name, %s AS confirmed_requests
            """.formatted(CONFIRMED_REQUESTS);
    private static final String FROM_EVENTS = """
            FROM events e
            JOIN categories c ON c.id = e.category_id
            JOIN users u ON u.id = e.initiator_id
            """;
    private static final String SELECT_EVENTS = "SELECT " + EVENT_COLUMNS + FROM_EVENTS;
    private static final String PAGE = " LIMIT :size OFFSET :from";

    private final NamedParameterJdbcTemplate jdbc;

    public EventRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(long userId, NewEvent request, LocalDateTime createdOn) {
        var params = new MapSqlParameterSource()
                .addValue("annotation", request.annotation())
                .addValue("category", request.category())
                .addValue("description", request.description())
                .addValue("eventDate", request.eventDate())
                .addValue("initiator", userId)
                .addValue("lat", request.location().lat())
                .addValue("lon", request.location().lon())
                .addValue("paid", Boolean.TRUE.equals(request.paid()))
                .addValue("participantLimit", Objects.requireNonNullElse(request.participantLimit(), 0))
                .addValue("requestModeration", Objects.requireNonNullElse(request.requestModeration(), true))
                .addValue("title", request.title())
                .addValue("createdOn", createdOn);
        return Objects.requireNonNull(jdbc.queryForObject("""
                INSERT INTO events (
                    annotation, category_id, description, event_date, initiator_id, lat, lon, paid,
                    participant_limit, request_moderation, state, title, created_on
                ) VALUES (
                    :annotation, :category, :description, :eventDate, :initiator, :lat, :lon, :paid,
                    :participantLimit, :requestModeration, 'PENDING', :title, :createdOn
                ) RETURNING id
                """, params, Long.class));
    }

    public void update(long id, UpdateEvent request, State state, LocalDateTime publishedOn) {
        Location location = request.location();
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("annotation", request.annotation())
                .addValue("category", request.category())
                .addValue("description", request.description())
                .addValue("eventDate", request.eventDate())
                .addValue("lat", location == null ? null : location.lat())
                .addValue("lon", location == null ? null : location.lon())
                .addValue("paid", request.paid())
                .addValue("participantLimit", request.participantLimit())
                .addValue("requestModeration", request.requestModeration())
                .addValue("state", state.name())
                .addValue("title", request.title())
                .addValue("publishedOn", publishedOn);
        jdbc.update("""
                UPDATE events
                SET annotation = COALESCE(:annotation, annotation),
                    category_id = COALESCE(:category, category_id),
                    description = COALESCE(:description, description),
                    event_date = COALESCE(:eventDate, event_date),
                    lat = COALESCE(:lat, lat),
                    lon = COALESCE(:lon, lon),
                    paid = COALESCE(:paid, paid),
                    participant_limit = COALESCE(:participantLimit, participant_limit),
                    request_moderation = COALESCE(:requestModeration, request_moderation),
                    state = :state,
                    title = COALESCE(:title, title),
                    published_on = :publishedOn
                WHERE id = :id
                """, params);
    }

    public Event find(long id) {
        return findOne(id, "WHERE e.id = :id", Map.of("id", id));
    }

    public Event findForUpdate(long id) {
        return findOne(id, "WHERE e.id = :id FOR UPDATE OF e", Map.of("id", id));
    }

    public Event findPublished(long id) {
        return findOne(id, "WHERE e.id = :id AND e.state = 'PUBLISHED'", Map.of("id", id));
    }

    public Event findOwned(long userId, long id) {
        return findOne(id, "WHERE e.id = :id AND e.initiator_id = :userId", Map.of("id", id, "userId", userId));
    }

    public Event findOwnedForUpdate(long userId, long id) {
        return findOne(id, "WHERE e.id = :id AND e.initiator_id = :userId FOR UPDATE OF e",
                Map.of("id", id, "userId", userId));
    }

    public List<Event> listOwned(long userId, int from, int size) {
        return jdbc.query(SELECT_EVENTS + "WHERE e.initiator_id = :userId ORDER BY e.id" + PAGE,
                Map.of("userId", userId, "from", from, "size", size), (row, rowNum) -> readEvent(row));
    }

    public List<Event> searchAdmin(AdminSearch search) {
        var sql = new StringBuilder(SELECT_EVENTS).append("WHERE TRUE");
        var params = new MapSqlParameterSource();
        filterByList(sql, params, "e.initiator_id", "users", search.users());
        if (search.states() != null) {
            filterByList(sql, params, "e.state", "states", search.states().stream().map(State::name).toList());
        }
        filterByList(sql, params, "e.category_id", "categories", search.categories());
        filterByDate(sql, params, search.rangeStart(), search.rangeEnd());
        return findPage(sql.append(" ORDER BY e.id"), params, search.from(), search.size());
    }

    public List<Event> searchPublic(PublicSearch search, LocalDateTime now) {
        var sql = new StringBuilder(SELECT_EVENTS);
        MapSqlParameterSource params = applyPublicFilters(sql, search, now);
        sql.append(" ORDER BY e.event_date, e.id");
        return findPage(sql, params, search.from(), search.size());
    }

    public List<ViewTarget> searchPublicViewTargets(PublicSearch search, LocalDateTime now) {
        var sql = new StringBuilder("SELECT e.id, e.created_on FROM events e ");
        MapSqlParameterSource params = applyPublicFilters(sql, search, now);
        sql.append(" ORDER BY e.event_date, e.id");
        return jdbc.query(sql.toString(), params, (row, rowNum) ->
                new ViewTarget(row.getLong("id"), row.getObject("created_on", LocalDateTime.class)));
    }

    public Map<Long, Event> findPublishedByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc.query(SELECT_EVENTS + "WHERE e.state = 'PUBLISHED' AND e.id IN (:ids)",
                        Map.of("ids", ids), (row, rowNum) -> readEvent(row))
                .stream().collect(Collectors.toMap(Event::id, Function.identity()));
    }

    public Map<Long, List<Event>> listForCompilations(List<Long> compilationIds) {
        if (compilationIds.isEmpty()) {
            return Map.of();
        }
        return Objects.requireNonNull(jdbc.query("SELECT ce.compilation_id, " + EVENT_COLUMNS + FROM_EVENTS + """
                JOIN compilation_events ce ON ce.event_id = e.id
                WHERE ce.compilation_id IN (:ids)
                ORDER BY ce.compilation_id, e.id
                """, Map.of("ids", compilationIds), rows -> {
            Map<Long, List<Event>> grouped = new HashMap<>();
            while (rows.next()) {
                grouped.computeIfAbsent(rows.getLong("compilation_id"), id -> new ArrayList<>()).add(readEvent(rows));
            }
            return grouped;
        }));
    }

    private MapSqlParameterSource applyPublicFilters(StringBuilder sql, PublicSearch search, LocalDateTime now) {
        sql.append("WHERE e.state = 'PUBLISHED'");
        var params = new MapSqlParameterSource();
        filterByList(sql, params, "e.category_id", "categories", search.categories());
        if (search.paid() != null) {
            sql.append(" AND e.paid = :paid");
            params.addValue("paid", search.paid());
        }
        if (search.text() != null) {
            sql.append(" AND (strpos(lower(e.annotation), lower(:text)) > 0"
                    + " OR strpos(lower(e.description), lower(:text)) > 0)");
            params.addValue("text", search.text());
        }
        if (search.rangeStart() == null && search.rangeEnd() == null) {
            sql.append(" AND e.event_date > :now");
            params.addValue("now", now);
        } else {
            filterByDate(sql, params, search.rangeStart(), search.rangeEnd());
        }
        if (search.onlyAvailable()) {
            sql.append(" AND (e.participant_limit = 0 OR ")
                    .append(CONFIRMED_REQUESTS).append(" < e.participant_limit)");
        }
        SavedLocation location = search.location();
        if (location != null) {
            sql.append(" AND distance(e.lat, e.lon, :locationLat, :locationLon) <= :locationRadius");
            params.addValue("locationLat", location.lat())
                    .addValue("locationLon", location.lon())
                    .addValue("locationRadius", location.radius());
        }
        return params;
    }

    private Event findOne(long id, String condition, Map<String, Long> params) {
        return jdbc.query(SELECT_EVENTS + condition, params, (row, rowNum) -> readEvent(row))
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event " + id + " was not found"));
    }

    private List<Event> findPage(StringBuilder sql, MapSqlParameterSource params, int from, int size) {
        return jdbc.query(sql.append(PAGE).toString(), params.addValue("from", from).addValue("size", size),
                (row, rowNum) -> readEvent(row));
    }

    private void filterByDate(StringBuilder sql, MapSqlParameterSource params, LocalDateTime start, LocalDateTime end) {
        if (start != null) {
            sql.append(" AND e.event_date >= :start");
            params.addValue("start", start);
        }
        if (end != null) {
            sql.append(" AND e.event_date <= :end");
            params.addValue("end", end);
        }
    }

    private void filterByList(StringBuilder sql, MapSqlParameterSource params, String column, String name,
                              List<?> values) {
        if (values != null && !values.isEmpty()) {
            sql.append(" AND ").append(column).append(" IN (:").append(name).append(')');
            params.addValue(name, values);
        }
    }

    private Event readEvent(ResultSet row) throws SQLException {
        return new Event(
                row.getLong("id"),
                row.getString("annotation"),
                new Category(row.getLong("category_id"), row.getString("category_name")),
                row.getLong("confirmed_requests"),
                row.getObject("created_on", LocalDateTime.class),
                row.getString("description"),
                row.getObject("event_date", LocalDateTime.class),
                new UserShort(row.getLong("initiator_id"), row.getString("initiator_name")),
                new Location(row.getDouble("lat"), row.getDouble("lon")),
                row.getBoolean("paid"),
                row.getInt("participant_limit"),
                row.getObject("published_on", LocalDateTime.class),
                row.getBoolean("request_moderation"),
                State.valueOf(row.getString("state")),
                row.getString("title")
        );
    }
}
