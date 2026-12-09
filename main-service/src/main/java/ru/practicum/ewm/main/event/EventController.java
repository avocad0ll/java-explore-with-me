package ru.practicum.ewm.main.event;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.api.ApiTime;
import ru.practicum.ewm.main.event.EventDto.AdminSearch;
import ru.practicum.ewm.main.event.EventDto.FullEvent;
import ru.practicum.ewm.main.event.EventDto.NewEvent;
import ru.practicum.ewm.main.event.EventDto.PublicSearch;
import ru.practicum.ewm.main.event.EventDto.ShortEvent;
import ru.practicum.ewm.main.event.EventDto.Sort;
import ru.practicum.ewm.main.event.EventDto.State;
import ru.practicum.ewm.main.event.EventDto.UpdateEvent;
import ru.practicum.ewm.main.event.EventDto.ViewTarget;
import ru.practicum.ewm.main.location.LocationDto.SavedLocation;
import ru.practicum.ewm.main.location.LocationRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@Validated
public class EventController {

    private final EventRepository events;
    private final EventService service;
    private final EventViews eventViews;
    private final LocationRepository locations;

    public EventController(EventRepository events, EventService service, EventViews eventViews,
                           LocationRepository locations) {
        this.events = events;
        this.service = service;
        this.eventViews = eventViews;
        this.locations = locations;
    }

    @PostMapping("/users/{userId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public FullEvent createEvent(@PathVariable long userId, @Valid @RequestBody NewEvent request) {
        return service.create(userId, request).toFullDto(0);
    }

    @GetMapping("/users/{userId}/events")
    public List<ShortEvent> listOwnedEvents(@PathVariable long userId,
                                            @Min(0) @RequestParam(defaultValue = "0") int from,
                                            @Positive @RequestParam(defaultValue = "10") int size) {
        return eventViews.shortList(events.listOwned(userId, from, size));
    }

    @GetMapping("/users/{userId}/events/{eventId}")
    public FullEvent getOwnedEvent(@PathVariable long userId, @PathVariable long eventId) {
        return eventViews.full(events.findOwned(userId, eventId));
    }

    @PatchMapping("/users/{userId}/events/{eventId}")
    public FullEvent updateOwnedEvent(@PathVariable long userId, @PathVariable long eventId,
                                      @Valid @RequestBody UpdateEvent request) {
        return service.updateOwned(userId, eventId, request).toFullDto(0);
    }

    @GetMapping("/admin/events")
    public List<FullEvent> listAdminEvents(
            @RequestParam(required = false) List<Long> users,
            @RequestParam(required = false) List<State> states,
            @RequestParam(required = false) List<Long> categories,
            @RequestParam(required = false) @DateTimeFormat(pattern = ApiTime.PATTERN) LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = ApiTime.PATTERN) LocalDateTime rangeEnd,
            @Min(0) @RequestParam(defaultValue = "0") int from,
            @Positive @RequestParam(defaultValue = "10") int size
    ) {
        checkRange(rangeStart, rangeEnd);
        return eventViews.fullList(events.searchAdmin(new AdminSearch(users, states, categories, rangeStart, rangeEnd, from, size)));
    }

    @PatchMapping("/admin/events/{eventId}")
    public FullEvent updateAdminEvent(@PathVariable long eventId, @Valid @RequestBody UpdateEvent request) {
        return eventViews.full(service.updateAdmin(eventId, request));
    }

    @GetMapping("/events")
    public List<ShortEvent> listPublicEvents(
            @Size(min = 1, max = 7000) @RequestParam(required = false) String text,
            @RequestParam(required = false) List<Long> categories,
            @RequestParam(required = false) Boolean paid,
            @Positive @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) @DateTimeFormat(pattern = ApiTime.PATTERN) LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = ApiTime.PATTERN) LocalDateTime rangeEnd,
            @RequestParam(defaultValue = "false") boolean onlyAvailable,
            @RequestParam(defaultValue = "EVENT_DATE") Sort sort,
            @Min(0) @RequestParam(defaultValue = "0") int from,
            @Positive @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request
    ) {
        checkRange(rangeStart, rangeEnd);
        SavedLocation location = locationId == null ? null : locations.get(locationId);
        var search = new PublicSearch(text, categories, paid, rangeStart, rangeEnd, onlyAvailable, sort, from, size, location);
        LocalDateTime now = ApiTime.now();
        eventViews.record(request);
        if (sort == Sort.EVENT_DATE) {
            return eventViews.shortList(events.searchPublic(search, now));
        }

        List<ViewTarget> matches = events.searchPublicViewTargets(search, now);
        Map<String, Long> views = eventViews.countsForTargets(matches);
        List<Long> pageIds = matches.stream()
                .sorted(Comparator.comparingLong((ViewTarget event) -> eventViews.count(event.id(), views)).reversed())
                .skip(from)
                .limit(size)
                .map(ViewTarget::id)
                .toList();
        Map<Long, Event> page = events.findPublishedByIds(pageIds);
        return pageIds.stream()
                .map(page::get)
                .filter(Objects::nonNull)
                .map(event -> event.toShortDto(eventViews.count(event.id(), views)))
                .toList();
    }

    @GetMapping("/events/{id}")
    public FullEvent getPublicEvent(@PathVariable long id, HttpServletRequest request) {
        Event event = events.findPublished(id);
        eventViews.record(request);
        return eventViews.full(event);
    }

    private void checkRange(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Range start must not be after range end");
        }
    }
}
