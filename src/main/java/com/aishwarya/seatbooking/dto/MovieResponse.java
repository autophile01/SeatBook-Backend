package com.aishwarya.seatbooking.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class MovieResponse {

    private Long id;
    private String title;
    private String genre;
    private Integer duration;
}