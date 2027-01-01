package com.aishwarya.seatbooking.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Getter
@Setter
@NoArgsConstructor
public class ShowRequest {

    @NotBlank(message = "Theatre name is required")
    private String theatreName;

    @NotBlank(message = "Screen name is required")
    private String screenName;

    @NotNull(message = "Show date is required")
    private LocalDate showDate;

    @NotNull(message = "Show start time is required")
    private LocalTime startTime;

    @NotNull(message = "Movie ID is required")
    @Positive(message = "Movie ID must be positive")
    private Long movieId;
}