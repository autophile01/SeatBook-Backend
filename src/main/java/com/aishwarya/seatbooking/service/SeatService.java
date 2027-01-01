package com.aishwarya.seatbooking.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.repository.SeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;

@Service
public class SeatService {

    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;

    public SeatService(
            SeatRepository seatRepository,
            ShowRepository showRepository) {
        this.seatRepository = seatRepository;
        this.showRepository = showRepository;
    }

    public Seat createSeat(Seat seat) {

        boolean screenExists = showRepository.existsByTheatreNameAndScreenName(
                seat.getTheatreName(),
                seat.getScreenName());

        if (!screenExists) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Theatre and screen combination is not registered");
        }

        boolean seatExists = seatRepository
                .existsByTheatreNameAndScreenNameAndRowNameAndSeatNumber(
                        seat.getTheatreName(),
                        seat.getScreenName(),
                        seat.getRowName(),
                        seat.getSeatNumber());

        if (seatExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This seat is already registered for the theatre and screen");
        }

        return seatRepository.save(seat);
    }

    public List<Seat> getAllSeats() {
        return seatRepository.findAll();
    }
}