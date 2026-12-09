package ru.practicum.ewm.main.location;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class LocationDto {

    private LocationDto() {
    }

    public record NewLocation(
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon,
            @NotNull @Positive Double radius
    ) {
    }

    public record SavedLocation(long id, String name, double lat, double lon, double radius) {
    }
}
