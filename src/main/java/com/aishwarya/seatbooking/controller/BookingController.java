package com.aishwarya.seatbooking.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.aishwarya.seatbooking.dto.BookingRequest;
import com.aishwarya.seatbooking.dto.BookingResponse;

import com.aishwarya.seatbooking.entity.Booking;
import com.aishwarya.seatbooking.service.BookingService;

import jakarta.validation.Valid;

@RestController
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/api/bookings")
    public BookingResponse createBooking(
            @Valid @RequestBody BookingRequest bookingRequest,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @AuthenticationPrincipal Jwt jwt) {

        String email = jwt.getSubject();

        Booking booking = bookingService.createBooking(
                bookingRequest, idempotencyKey, email);

        return new BookingResponse(
                booking.getId(),
                booking.getShow().getId(),
                booking.getBookingTime(),
                booking.getStatus()
        );
    }
}