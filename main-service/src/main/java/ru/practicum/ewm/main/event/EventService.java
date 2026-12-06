package ru.practicum.ewm.main.event;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.api.ApiTime;
import ru.practicum.ewm.main.catalog.CatalogRepository;
import ru.practicum.ewm.main.event.EventDto.NewEvent;
import ru.practicum.ewm.main.event.EventDto.State;
import ru.practicum.ewm.main.event.EventDto.StateAction;
import ru.practicum.ewm.main.event.EventDto.UpdateEvent;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class EventService {

    private final EventRepository events;
    private final CatalogRepository catalog;

    public EventService(EventRepository events, CatalogRepository catalog) {
        this.events = events;
        this.catalog = catalog;
    }

    @Transactional
    public Event create(long userId, NewEvent request) {
        catalog.requireUser(userId);
        catalog.getCategory(request.category());
        LocalDateTime now = ApiTime.now();
        checkDate(request.eventDate(), now.plusHours(2));
        return events.find(events.insert(userId, request, now));
    }

    @Transactional
    public Event updateOwned(long userId, long eventId, UpdateEvent request) {
        Event event = events.findOwnedForUpdate(userId, eventId);
        if (event.state() == State.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A published event cannot be edited by its initiator");
        }
        State state = switch (request.stateAction()) {
            case null -> event.state();
            case SEND_TO_REVIEW -> State.PENDING;
            case CANCEL_REVIEW -> State.CANCELED;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid initiator action");
        };
        if (request.eventDate() != null || request.stateAction() == StateAction.SEND_TO_REVIEW) {
            checkDate(Objects.requireNonNullElse(request.eventDate(), event.eventDate()), ApiTime.now().plusHours(2));
        }
        if (request.category() != null) {
            catalog.getCategory(request.category());
        }
        events.update(eventId, request, state, event.publishedOn());
        return events.find(eventId);
    }

    @Transactional
    public Event updateAdmin(long eventId, UpdateEvent request) {
        Event event = events.findForUpdate(eventId);
        LocalDateTime now = ApiTime.now();
        State state = switch (request.stateAction()) {
            case null -> event.state();
            case PUBLISH_EVENT -> {
                if (event.state() != State.PENDING) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending events may be published");
                }
                yield State.PUBLISHED;
            }
            case REJECT_EVENT -> {
                if (event.state() == State.PUBLISHED) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "A published event cannot be rejected");
                }
                yield State.CANCELED;
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid administrator action");
        };
        LocalDateTime publishedOn = request.stateAction() == StateAction.PUBLISH_EVENT ? now : event.publishedOn();
        if (request.eventDate() != null || request.stateAction() == StateAction.PUBLISH_EVENT) {
            LocalDateTime referenceDate = Objects.requireNonNullElse(publishedOn, now);
            checkDate(Objects.requireNonNullElse(request.eventDate(), event.eventDate()), referenceDate.plusHours(1));
        }
        if (request.category() != null) {
            catalog.getCategory(request.category());
        }
        events.update(eventId, request, state, publishedOn);
        return events.find(eventId);
    }

    private void checkDate(LocalDateTime eventDate, LocalDateTime earliest) {
        if (eventDate.isBefore(earliest)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The event must start at or after " + ApiTime.FORMATTER.format(earliest));
        }
    }
}
