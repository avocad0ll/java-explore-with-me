package ru.practicum.ewm.main.participation;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.participation.ParticipationDto.Request;
import ru.practicum.ewm.main.participation.ParticipationDto.StatusResult;
import ru.practicum.ewm.main.participation.ParticipationDto.StatusUpdate;

import java.util.List;

@RestController
@RequestMapping("/users/{userId}")
public class ParticipationController {

    private final ParticipationService service;

    public ParticipationController(ParticipationService service) {
        this.service = service;
    }

    @GetMapping("/requests")
    public List<Request> listOwn(@PathVariable long userId) {
        return service.listOwn(userId);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public Request create(@PathVariable long userId, @RequestParam long eventId) {
        return service.create(userId, eventId);
    }

    @PatchMapping("/requests/{requestId}/cancel")
    public Request cancel(@PathVariable long userId, @PathVariable long requestId) {
        return service.cancel(userId, requestId);
    }

    @GetMapping("/events/{eventId}/requests")
    public List<Request> listEvent(@PathVariable long userId, @PathVariable long eventId) {
        return service.listEvent(userId, eventId);
    }

    @PatchMapping("/events/{eventId}/requests")
    public StatusResult moderate(@PathVariable long userId, @PathVariable long eventId,
                                 @Valid @RequestBody StatusUpdate update) {
        return service.moderate(userId, eventId, update);
    }
}
