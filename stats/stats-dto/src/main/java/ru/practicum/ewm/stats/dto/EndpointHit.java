package ru.practicum.ewm.stats.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@JsonIgnoreProperties("id")
public record EndpointHit(
        @NotBlank String app,
        @NotBlank String uri,
        @NotBlank String ip,
        @NotNull @JsonFormat(pattern = EndpointHit.TIMESTAMP_PATTERN, lenient = OptBoolean.FALSE) LocalDateTime timestamp
) {
    public static final String TIMESTAMP_PATTERN = "uuuu-MM-dd HH:mm:ss";
}
