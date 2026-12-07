package ru.practicum.ewm.main.compilation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.main.compilation.CompilationDto.Compilation;
import ru.practicum.ewm.main.compilation.CompilationDto.NewCompilation;
import ru.practicum.ewm.main.compilation.CompilationDto.UpdateCompilation;
import ru.practicum.ewm.main.compilation.CompilationService.Selection;
import ru.practicum.ewm.main.event.Event;
import ru.practicum.ewm.main.event.EventViews;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@RestController
@Validated
public class CompilationController {

    private final CompilationService compilations;
    private final EventViews eventViews;

    public CompilationController(CompilationService compilations, EventViews eventViews) {
        this.compilations = compilations;
        this.eventViews = eventViews;
    }

    @PostMapping("/admin/compilations")
    @ResponseStatus(HttpStatus.CREATED)
    public Compilation createCompilation(@Valid @RequestBody NewCompilation request) {
        return toDtos(compilations.create(request)).getFirst();
    }

    @PatchMapping("/admin/compilations/{compId}")
    public Compilation updateCompilation(@PathVariable long compId, @Valid @RequestBody UpdateCompilation request) {
        return toDtos(compilations.update(compId, request)).getFirst();
    }

    @DeleteMapping("/admin/compilations/{compId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCompilation(@PathVariable long compId) {
        compilations.delete(compId);
    }

    @GetMapping("/compilations")
    public List<Compilation> listCompilations(@RequestParam(required = false) Boolean pinned,
                                             @Min(0) @RequestParam(defaultValue = "0") int from,
                                             @Positive @RequestParam(defaultValue = "10") int size) {
        return toDtos(compilations.list(pinned, from, size));
    }

    @GetMapping("/compilations/{compId}")
    public Compilation getCompilation(@PathVariable long compId) {
        return toDtos(compilations.find(compId)).getFirst();
    }

    private List<Compilation> toDtos(Selection selection) {
        List<Event> allEvents = selection.events().values().stream().flatMap(Collection::stream).toList();
        Map<String, Long> views = eventViews.counts(allEvents);
        return selection.entries().stream().map(entry -> new Compilation(entry.id(), entry.pinned(), entry.title(),
                        selection.events().getOrDefault(entry.id(), List.of()).stream()
                                .map(event -> event.toShortDto(eventViews.count(event.id(), views)))
                                .toList()))
                .toList();
    }
}
