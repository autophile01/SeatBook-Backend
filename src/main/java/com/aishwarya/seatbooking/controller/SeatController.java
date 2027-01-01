package com.aishwarya.seatbooking.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import java.util.stream.Collectors;

import com.aishwarya.seatbooking.dto.SeatRequest;
import com.aishwarya.seatbooking.dto.SeatResponse;
import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.service.SeatService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeatController {

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/seats")
    public SeatResponse createSeat(@Valid @RequestBody SeatRequest request) {

        Seat seat = new Seat();

        seat.setRowName(request.getRowName());
        seat.setSeatNumber(request.getSeatNumber());
        seat.setScreenName(request.getScreenName());
        seat.setTheatreName(request.getTheatreName());

        Seat savedSeat = seatService.createSeat(seat);

        return convertToResponse(savedSeat);
    }

    @GetMapping("/api/seats")
    public List<SeatResponse> getAllSeats() {

        return seatService.getAllSeats()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Converts Seat entity into SeatResponse DTO
    private SeatResponse convertToResponse(Seat seat) {

        SeatResponse response = new SeatResponse();

        response.setId(seat.getId());
        response.setRowName(seat.getRowName());
        response.setSeatNumber(seat.getSeatNumber());
        response.setScreenName(seat.getScreenName());
        response.setTheatreName(seat.getTheatreName());

        return response;
    }
}