package com.aishwarya.seatbooking.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class SeatResponse {

    private Long id;
    private String rowName;
    private Integer seatNumber;
    private String screenName;
    private String theatreName;
}