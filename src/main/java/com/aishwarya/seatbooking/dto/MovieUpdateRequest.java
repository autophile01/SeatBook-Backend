package com.aishwarya.seatbooking.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Getter
@Setter
@NoArgsConstructor
public class MovieUpdateRequest {

    @Pattern(regexp = ".*\\S.*", message = "Movie title cannot be blank")
    private String title;

    @Pattern(regexp = ".*\\S.*", message = "Movie genre cannot be blank")
    private String genre;

    @Positive(message = "Movie duration must be greater than zero")
    private Integer duration;
}