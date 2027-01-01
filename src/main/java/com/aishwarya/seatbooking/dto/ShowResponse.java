package com.aishwarya.seatbooking.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ShowResponse {

    private Long id;
    private String theatreName;
    private String screenName;
    private LocalDate showDate;
    private LocalTime startTime;
    private Long movieId;
}