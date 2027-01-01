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
public class SeatRequest {

    @NotBlank(message = "Row name is required")
    private String rowName;

    @NotNull(message = "Seat number is required")
    @Positive(message = "Seat number must be positive")
    private Integer seatNumber;

    @NotBlank(message = "Screen name is required")
    private String screenName;

    @NotBlank(message = "Theatre name is required")
    private String theatreName;
}