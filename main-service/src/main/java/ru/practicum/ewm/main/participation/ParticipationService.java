package ru.practicum.ewm.main.participation;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.api.ApiTime;
import ru.practicum.ewm.main.catalog.CatalogRepository;
import ru.practicum.ewm.main.event.Event;
import ru.practicum.ewm.main.event.EventDto.State;
import ru.practicum.ewm.main.event.EventRepository;
import ru.practicum.ewm.main.participation.ParticipationDto.Decision;
import ru.practicum.ewm.main.participation.ParticipationDto.Request;
import ru.practicum.ewm.main.participation.ParticipationDto.Status;
import ru.practicum.ewm.main.participation.ParticipationDto.StatusResult;
import ru.practicum.ewm.main.participation.ParticipationDto.StatusUpdate;

import java.util.List;

@Service
public class ParticipationService {

    private final CatalogRepository catalog;
    private final EventRepository events;
    private final ParticipationRepository requests;

    public ParticipationService(CatalogRepository catalog, EventRepository events, ParticipationRepository requests) {
        this.catalog = catalog;
        this.events = events;
        this.requests = requests;
    }

    public List<Request> listOwn(long userId) {
        catalog.requireUser(userId);
        return requests.listOwn(userId);
    }

    public List<Request> listEvent(long userId, long eventId) {
        events.findOwned(userId, eventId);
        return requests.listEvent(eventId);
    }

    @Transactional
    public Request create(long userId, long eventId) {
        catalog.requireUser(userId);
        Event event = events.findForUpdate(eventId);
        if (event.initiator().id() == userId) {
            throw conflict("An event initiator cannot request participation in their own event");
        }
        if (event.state() != State.PUBLISHED) {
            throw conflict("Participation requires a published event");
        }

        int limit = event.participantLimit();
        long confirmed = limit == 0 ? 0 : requests.countConfirmed(eventId);
        if (limit > 0 && confirmed >= limit) {
            throw conflict("The participant limit has been reached");
        }
        Status status = limit == 0 || !event.requestModeration() ? Status.CONFIRMED : Status.PENDING;
        Request request = requests.create(eventId, userId, ApiTime.now(), status);
        if (status == Status.CONFIRMED && limit > 0 && confirmed + 1 == limit) {
            requests.updatePending(eventId, Status.REJECTED, null);
        }
        return request;
    }

    @Transactional
    public Request cancel(long userId, long requestId) {
        Request request = requests.findOwned(userId, requestId);
        events.findForUpdate(request.event());
        return requests.cancel(userId, requestId);
    }

    @Transactional
    public StatusResult moderate(long userId, long eventId, StatusUpdate update) {
        Event event = events.findOwnedForUpdate(userId, eventId);
        List<Request> selected = requests.listSelected(eventId, update.requestIds());
        if (selected.size() != update.requestIds().size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more requests were not found for this event");
        }
        if (selected.stream().anyMatch(request -> request.status() != Status.PENDING)) {
            throw conflict("Only pending requests can be moderated");
        }
        if (update.status() == Decision.REJECTED) {
            return new StatusResult(List.of(), requests.updatePending(eventId, Status.REJECTED, update.requestIds()));
        }

        int limit = event.participantLimit();
        long remaining = limit == 0 ? selected.size() : limit - requests.countConfirmed(eventId);
        if (remaining <= 0) {
            throw conflict("The participant limit has been reached");
        }
        List<Long> approved = selected.stream().limit(remaining).map(Request::id).toList();
        List<Request> confirmed = requests.updatePending(eventId, Status.CONFIRMED, approved);
        List<Request> rejected = List.of();
        if (limit > 0 && confirmed.size() == remaining) {
            rejected = requests.updatePending(eventId, Status.REJECTED, null);
        }
        return new StatusResult(confirmed, rejected);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
