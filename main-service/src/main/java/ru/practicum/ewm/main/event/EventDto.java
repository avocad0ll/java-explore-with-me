package ru.practicum.ewm.main.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ru.practicum.ewm.main.catalog.CatalogDto.Category;
import ru.practicum.ewm.main.catalog.CatalogDto.UserShort;
import ru.practicum.ewm.main.location.LocationDto.SavedLocation;

import java.time.LocalDateTime;
import java.util.List;

public final class EventDto {

    private EventDto() {
    }

    public enum State {
        PENDING, PUBLISHED, CANCELED
    }

    public enum StateAction {
        SEND_TO_REVIEW, CANCEL_REVIEW, PUBLISH_EVENT, REJECT_EVENT
    }

    public enum Sort {
        EVENT_DATE, VIEWS
    }

    public record Location(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon
    ) {
    }

    public record NewEvent(
            @NotBlank @Size(min = 20, max = 2000) String annotation,
            @NotNull @Positive Long category,
            @NotBlank @Size(min = 20, max = 7000) String description,
            @NotNull @Future LocalDateTime eventDate,
            @NotNull @Valid Location location,
            Boolean paid,
            @PositiveOrZero Integer participantLimit,
            Boolean requestModeration,
            @NotBlank @Size(min = 3, max = 120) String title
    ) {
    }

    public record UpdateEvent(
            @Size(min = 20, max = 2000) String annotation,
            @Positive Long category,
            @Size(min = 20, max = 7000) String description,
            @Future LocalDateTime eventDate,
            @Valid Location location,
            Boolean paid,
            @PositiveOrZero Integer participantLimit,
            Boolean requestModeration,
            StateAction stateAction,
            @Size(min = 3, max = 120) String title
    ) {
    }

    public record ShortEvent(
            long id,
            String annotation,
            Category category,
            long confirmedRequests,
            LocalDateTime eventDate,
            UserShort initiator,
            boolean paid,
            String title,
            long views
    ) {
    }

    public record FullEvent(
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
            @JsonInclude(JsonInclude.Include.NON_NULL) LocalDateTime publishedOn,
            boolean requestModeration,
            State state,
            String title,
            long views
    ) {
    }

    public record ViewTarget(long id, LocalDateTime createdOn) {
    }

    public record AdminSearch(
            List<Long> users, List<State> states, List<Long> categories,
            LocalDateTime rangeStart, LocalDateTime rangeEnd, int from, int size
    ) {
    }

    public record PublicSearch(
            String text, List<Long> categories, Boolean paid, LocalDateTime rangeStart, LocalDateTime rangeEnd,
            boolean onlyAvailable, Sort sort, int from, int size, SavedLocation location
    ) {
    }
}
