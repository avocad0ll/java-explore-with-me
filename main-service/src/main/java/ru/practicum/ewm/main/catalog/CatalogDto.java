package ru.practicum.ewm.main.catalog;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CatalogDto {

    private CatalogDto() {
    }

    public record NewUser(
            @NotBlank @Email @Size(min = 6, max = 254) String email,
            @NotBlank @Size(min = 2, max = 250) String name
    ) {
    }

    public record User(long id, String email, String name) {
    }

    public record UserShort(long id, String name) {
    }

    public record CategoryName(@NotBlank @Size(max = 50) String name) {
    }

    public record Category(long id, String name) {
    }
}
