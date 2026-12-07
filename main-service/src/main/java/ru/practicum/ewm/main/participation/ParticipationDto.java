package ru.practicum.ewm.main.participation;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public final class ParticipationDto {

    private ParticipationDto() {
    }

    public enum Status {
        PENDING, CONFIRMED, REJECTED, CANCELED
    }

    public enum Decision {
        CONFIRMED, REJECTED
    }

    public record Request(long id, long event, long requester, LocalDateTime created, Status status) {
    }

    public record StatusUpdate(@NotEmpty Set<@NotNull @Positive Long> requestIds, @NotNull Decision status) {
    }

    public record StatusResult(List<Request> confirmedRequests, List<Request> rejectedRequests) {
    }
}
