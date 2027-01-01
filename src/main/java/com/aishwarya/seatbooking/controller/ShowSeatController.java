package com.aishwarya.seatbooking.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.aishwarya.seatbooking.dto.ShowSeatRequest;
import com.aishwarya.seatbooking.dto.ShowSeatResponse;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.service.ShowSeatService;

import jakarta.validation.Valid;

@RestController
public class ShowSeatController {

    private final ShowSeatService showSeatService;

    public ShowSeatController(ShowSeatService showSeatService) {
        this.showSeatService = showSeatService;
    }

    @GetMapping("/api/show-seats")
    public List<ShowSeatResponse> getAllShowSeats() {

        return showSeatService.getAllShowSeats()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/show-seats")
    public ShowSeatResponse createShowSeat(
            @Valid @RequestBody ShowSeatRequest request) {

        ShowSeat showSeat = showSeatService.createShowSeat(request);

        return convertToResponse(showSeat);
    }

    @GetMapping("/api/show-seats/show/{showId}")
    public List<ShowSeatResponse> getShowSeatsByShowId(
            @PathVariable Long showId) {

        return showSeatService.getShowSeatsByShowId(showId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private ShowSeatResponse convertToResponse(ShowSeat showSeat) {

        ShowSeatResponse response = new ShowSeatResponse();

        response.setId(showSeat.getId());
        response.setShowId(showSeat.getShow().getId());
        response.setSeatId(showSeat.getSeat().getId());
        response.setStatus(showSeat.getStatus());
        response.setHoldExpiresAt(showSeat.getHoldExpiresAt());

        return response;
    }
}