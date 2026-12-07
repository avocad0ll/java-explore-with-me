package ru.practicum.ewm.main.compilation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.practicum.ewm.main.event.EventDto.ShortEvent;

import java.util.List;
import java.util.Set;

public final class CompilationDto {

    private CompilationDto() {
    }

    public record NewCompilation(
            Set<@NotNull @Positive Long> events,
            Boolean pinned,
            @NotBlank @Size(max = 50) String title
    ) {
    }

    public record UpdateCompilation(
            Set<@NotNull @Positive Long> events,
            Boolean pinned,
            @Size(min = 1, max = 50) String title
    ) {
    }

    public record Compilation(long id, boolean pinned, String title, List<ShortEvent> events) {
    }
}
