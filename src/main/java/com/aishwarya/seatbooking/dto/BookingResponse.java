package com.aishwarya.seatbooking.dto;

import java.time.LocalDateTime;

public class BookingResponse {

    private Long bookingId;
    private Long showId;
    private LocalDateTime bookingTime;
    private String status;

    public BookingResponse(
            Long bookingId,
            Long showId,
            LocalDateTime bookingTime,
            String status) {

        this.bookingId = bookingId;
        this.showId = showId;
        this.bookingTime = bookingTime;
        this.status = status;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Long getShowId() {
        return showId;
    }

    public LocalDateTime getBookingTime() {
        return bookingTime;
    }

    public String getStatus() {
        return status;
    }
}