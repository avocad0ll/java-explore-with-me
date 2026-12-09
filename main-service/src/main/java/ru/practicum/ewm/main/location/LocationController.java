package ru.practicum.ewm.main.location;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.ewm.main.location.LocationDto.NewLocation;
import ru.practicum.ewm.main.location.LocationDto.SavedLocation;

import java.util.List;

@RestController
@Validated
public class LocationController {

    private final LocationRepository locations;

    public LocationController(LocationRepository locations) {
        this.locations = locations;
    }

    @PostMapping("/admin/locations")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedLocation createLocation(@Valid @RequestBody NewLocation request) {
        if (!Double.isFinite(request.radius())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Location radius must be finite");
        }
        return locations.create(request);
    }

    @GetMapping("/locations")
    public List<SavedLocation> listLocations(@Min(0) @RequestParam(defaultValue = "0") int from,
                                            @Positive @RequestParam(defaultValue = "10") int size) {
        return locations.list(from, size);
    }
}
