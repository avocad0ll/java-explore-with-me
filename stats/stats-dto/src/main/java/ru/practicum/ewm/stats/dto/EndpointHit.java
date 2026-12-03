package ru.practicum.ewm.stats.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@JsonIgnoreProperties("id")
public record EndpointHit(
        @NotBlank @Size(max = 100) String app,
        @NotBlank @Size(max = 2048) String uri,
        @NotBlank @Size(max = 45) String ip,
        @NotNull @JsonFormat(pattern = EndpointHit.TIMESTAMP_PATTERN, lenient = OptBoolean.FALSE) LocalDateTime timestamp
) {
    public static final String TIMESTAMP_PATTERN = "uuuu-MM-dd HH:mm:ss";
}
