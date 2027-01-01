package com.aishwarya.seatbooking.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aishwarya.seatbooking.dto.SeatHoldResponse;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.service.SeatHoldService;

@RestController
public class SeatHoldController {

    private final SeatHoldService seatHoldService;

    public SeatHoldController(SeatHoldService seatHoldService) {
        this.seatHoldService = seatHoldService;
    }

    @PostMapping("/api/seat-holds/{showSeatId}")
    public SeatHoldResponse holdSeat(
            @PathVariable Long showSeatId,
            @AuthenticationPrincipal Jwt jwt) {

        String email = jwt.getSubject();

        ShowSeat showSeat = seatHoldService.holdSeat(showSeatId, email);

        return convertToResponse(showSeat);
    }

    // Converts ShowSeat entity into SeatHoldResponse DTO
    private SeatHoldResponse convertToResponse(ShowSeat showSeat) {

        SeatHoldResponse response = new SeatHoldResponse();

        response.setId(showSeat.getId());
        response.setShowId(showSeat.getShow().getId());
        response.setSeatId(showSeat.getSeat().getId());
        response.setStatus(showSeat.getStatus());
        response.setHoldExpiresAt(showSeat.getHoldExpiresAt());

        return response;
    }
}