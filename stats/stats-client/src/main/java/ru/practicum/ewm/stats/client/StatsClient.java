package ru.practicum.ewm.stats.client;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

public class StatsClient {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern(EndpointHit.TIMESTAMP_PATTERN);
    private static final ParameterizedTypeReference<List<ViewStats>> VIEW_STATS_LIST = new ParameterizedTypeReference<>() {
    };

    private final String baseUrl;
    private final RestTemplate restTemplate;

    public StatsClient(String baseUrl) {
        this.baseUrl = baseUrl;
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restTemplate = new RestTemplate(requestFactory);
    }

    public void saveHit(EndpointHit hit) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl).pathSegment("hit").build().toUri();
        restTemplate.postForEntity(uri, hit, Void.class);
    }

    public List<ViewStats> getStats(LocalDateTime start, LocalDateTime end, List<String> uris, boolean unique) {
        var builder = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("stats")
                .queryParam("start", "{start}")
                .queryParam("end", "{end}")
                .queryParam("unique", unique);
        var variables = new LinkedHashMap<String, String>();
        variables.put("start", TIMESTAMP_FORMAT.format(start));
        variables.put("end", TIMESTAMP_FORMAT.format(end));

        if (uris != null) {
            int uriIndex = 0;
            for (String uri : uris) {
                String variable = "uri" + uriIndex++;
                builder.queryParam("uris", "{" + variable + "}");
                variables.put(variable, uri);
            }
        }

        URI uri = builder.encode().buildAndExpand(variables).toUri();
        var response = restTemplate.exchange(uri, HttpMethod.GET, null, VIEW_STATS_LIST);
        return Objects.requireNonNull(response.getBody(), "Statistics response is missing a body");
    }
}
