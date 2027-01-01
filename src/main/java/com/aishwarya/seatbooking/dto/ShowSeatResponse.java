package com.aishwarya.seatbooking.dto;

import java.time.LocalDateTime;

import com.aishwarya.seatbooking.entity.SeatStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ShowSeatResponse {

    private Long id;

    private Long showId;

    private Long seatId;

    private SeatStatus status;

    private LocalDateTime holdExpiresAt;

}