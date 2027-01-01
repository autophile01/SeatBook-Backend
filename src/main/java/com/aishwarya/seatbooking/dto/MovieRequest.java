package com.aishwarya.seatbooking.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Getter
@Setter
@NoArgsConstructor
public class MovieRequest {

    @NotBlank(message = "Movie title is required")
    private String title;

    @NotBlank(message = "Movie genre is required")
    private String genre;

    @NotNull(message = "Movie duration is required")
    @Positive(message = "Movie duration must be greater than zero")
    private Integer duration;
}