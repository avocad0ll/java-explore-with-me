package ru.practicum.ewm.main.event;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.api.ApiTime;
import ru.practicum.ewm.main.event.EventDto.FullEvent;
import ru.practicum.ewm.main.event.EventDto.ShortEvent;
import ru.practicum.ewm.main.event.EventDto.State;
import ru.practicum.ewm.main.event.EventDto.ViewTarget;
import ru.practicum.ewm.stats.client.StatsClient;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EventViews {

    private static final Logger LOG = LoggerFactory.getLogger(EventViews.class);
    private static final int BATCH_SIZE = 100;

    private final StatsClient client;
    private final String application;

    public EventViews(StatsClient client, @Value("${spring.application.name}") String application) {
        this.client = client;
        this.application = application;
    }

    public void record(HttpServletRequest request) {
        try {
            client.saveHit(new EndpointHit(application, request.getRequestURI(), request.getRemoteAddr(), ApiTime.now()));
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cannot record the event view", exception);
        }
    }

    public Map<String, Long> counts(List<Event> events) {
        List<ViewTarget> targets = events.stream()
                .filter(event -> event.state() == State.PUBLISHED)
                .map(event -> new ViewTarget(event.id(), event.createdOn()))
                .toList();
        return countsForTargets(targets);
    }

    public Map<String, Long> countsForTargets(List<ViewTarget> targets) {
        if (targets.isEmpty()) {
            return Map.of();
        }

        LocalDateTime start = targets.stream()
                .map(ViewTarget::createdOn).min(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime end = ApiTime.now();
        List<String> uris = targets.stream().map(target -> uri(target.id())).distinct().toList();
        Map<String, Long> views = new HashMap<>();
        try {
            for (int from = 0; from < uris.size(); from += BATCH_SIZE) {
                int to = Math.min(from + BATCH_SIZE, uris.size());
                for (ViewStats stats : client.getStats(start, end, uris.subList(from, to), true)) {
                    if (application.equals(stats.app())) {
                        views.put(stats.uri(), stats.hits());
                    }
                }
            }
        } catch (RestClientException exception) {
            LOG.warn("Could not read event views from the statistics service", exception);
            return Map.of();
        }
        return views;
    }

    public long count(long eventId, Map<String, Long> views) {
        return views.getOrDefault(uri(eventId), 0L);
    }

    public FullEvent full(Event event) {
        return event.toFullDto(count(event.id(), counts(List.of(event))));
    }

    public List<FullEvent> fullList(List<Event> events) {
        Map<String, Long> views = counts(events);
        return events.stream().map(event -> event.toFullDto(count(event.id(), views))).toList();
    }

    public List<ShortEvent> shortList(List<Event> events) {
        Map<String, Long> views = counts(events);
        return events.stream().map(event -> event.toShortDto(count(event.id(), views))).toList();
    }

    private String uri(long eventId) {
        return "/events/" + eventId;
    }
}
