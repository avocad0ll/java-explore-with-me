package ru.practicum.ewm.stats.server;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class StatsRepository {

    private static final String INSERT_HIT = """
            INSERT INTO endpoint_hits (app, uri, ip, hit_time)
            VALUES (:app, :uri, :ip, :hitTime)
            """;
    private static final String SELECT_STATS = """
            SELECT app, uri, %s AS hits
            FROM endpoint_hits
            WHERE hit_time BETWEEN :startTime AND :endTime
            %s
            GROUP BY app, uri
            ORDER BY hits DESC, app, uri
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public StatsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void saveHit(EndpointHit hit) {
        var parameters = new MapSqlParameterSource()
                .addValue("app", hit.app())
                .addValue("uri", hit.uri())
                .addValue("ip", hit.ip())
                .addValue("hitTime", hit.timestamp());
        jdbc.update(INSERT_HIT, parameters);
    }

    public List<ViewStats> getStats(LocalDateTime start, LocalDateTime end, List<String> uris, boolean unique) {
        var parameters = new MapSqlParameterSource()
                .addValue("startTime", start)
                .addValue("endTime", end);
        String uriFilter = "";
        if (!uris.isEmpty()) {
            uriFilter = "AND uri IN (:uris)";
            parameters.addValue("uris", uris);
        }

        String count = unique ? "COUNT(DISTINCT ip)" : "COUNT(*)";
        String sql = SELECT_STATS.formatted(count, uriFilter);
        return jdbc.query(sql, parameters, (row, rowNum) ->
                new ViewStats(row.getString("app"), row.getString("uri"), row.getLong("hits")));
    }
}
