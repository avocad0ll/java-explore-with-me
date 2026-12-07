package ru.practicum.ewm.main.event;

import ru.practicum.ewm.main.catalog.CatalogDto.Category;
import ru.practicum.ewm.main.catalog.CatalogDto.UserShort;
import ru.practicum.ewm.main.event.EventDto.FullEvent;
import ru.practicum.ewm.main.event.EventDto.Location;
import ru.practicum.ewm.main.event.EventDto.ShortEvent;
import ru.practicum.ewm.main.event.EventDto.State;

import java.time.LocalDateTime;

public record Event(
        long id,
        String annotation,
        Category category,
        long confirmedRequests,
        LocalDateTime createdOn,
        String description,
        LocalDateTime eventDate,
        UserShort initiator,
        Location location,
        boolean paid,
        int participantLimit,
        LocalDateTime publishedOn,
        boolean requestModeration,
        State state,
        String title
) {
    public ShortEvent toShortDto(long views) {
        return new ShortEvent(id, annotation, category, confirmedRequests, eventDate, initiator, paid, title, views);
    }

    public FullEvent toFullDto(long views) {
        return new FullEvent(id, annotation, category, confirmedRequests, createdOn, description, eventDate,
                initiator, location, paid, participantLimit, publishedOn, requestModeration, state, title, views);
    }
}
