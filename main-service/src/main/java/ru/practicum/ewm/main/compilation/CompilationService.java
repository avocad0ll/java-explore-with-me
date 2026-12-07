package ru.practicum.ewm.main.compilation;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.compilation.CompilationDto.NewCompilation;
import ru.practicum.ewm.main.compilation.CompilationDto.UpdateCompilation;
import ru.practicum.ewm.main.compilation.CompilationRepository.Entry;
import ru.practicum.ewm.main.event.Event;
import ru.practicum.ewm.main.event.EventRepository;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CompilationService {

    private final CompilationRepository compilations;
    private final EventRepository events;

    public CompilationService(CompilationRepository compilations, EventRepository events) {
        this.compilations = compilations;
        this.events = events;
    }

    @Transactional
    public Selection create(NewCompilation request) {
        Entry entry = compilations.create(Boolean.TRUE.equals(request.pinned()), request.title());
        replaceEvents(entry.id(), request.events(), HttpStatus.CONFLICT);
        return collect(List.of(entry));
    }

    @Transactional
    public Selection update(long id, UpdateCompilation request) {
        Entry entry = compilations.update(id, request.pinned(), request.title());
        replaceEvents(id, request.events(), HttpStatus.NOT_FOUND);
        return collect(List.of(entry));
    }

    public Selection list(Boolean pinned, int from, int size) {
        return collect(compilations.list(pinned, from, size));
    }

    public Selection find(long id) {
        return collect(List.of(compilations.find(id)));
    }

    public void delete(long id) {
        compilations.delete(id);
    }

    private Selection collect(List<Entry> entries) {
        return new Selection(entries, events.listForCompilations(entries.stream().map(Entry::id).toList()));
    }

    private void replaceEvents(long id, Set<Long> eventIds, HttpStatus missingEventStatus) {
        if (eventIds != null && compilations.replaceEvents(id, eventIds) != eventIds.size()) {
            throw new ResponseStatusException(missingEventStatus, "One or more compilation events were not found");
        }
    }

    record Selection(List<Entry> entries, Map<Long, List<Event>> events) {
    }
}
