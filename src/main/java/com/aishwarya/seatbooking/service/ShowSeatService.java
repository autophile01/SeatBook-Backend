package com.aishwarya.seatbooking.service;

import org.springframework.stereotype.Service;
import java.util.List;

import com.aishwarya.seatbooking.dto.ShowSeatRequest;
import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.repository.SeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Objects;

@Service
public class ShowSeatService {

    private final ShowSeatRepository showSeatRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;

    public ShowSeatService(
            ShowSeatRepository showSeatRepository,
            ShowRepository showRepository,
            SeatRepository seatRepository) {

        this.showSeatRepository = showSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
    }

    public List<ShowSeat> getAllShowSeats() {
        return showSeatRepository.findAll();
    }

    public ShowSeat createShowSeat(ShowSeatRequest request) {

        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Show not found"));

        Seat seat = seatRepository.findById(request.getSeatId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seat not found"));

        if (!Objects.equals(show.getTheatreName(), seat.getTheatreName())
                || !Objects.equals(show.getScreenName(), seat.getScreenName())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seat does not belong to the show's theatre and screen");
        }

        ShowSeat showSeat = new ShowSeat();
        showSeat.setShow(show);
        showSeat.setSeat(seat);
        showSeat.setStatus(SeatStatus.AVAILABLE);

        return showSeatRepository.save(showSeat);
    }

    public List<ShowSeat> getShowSeatsByShowId(Long showId) {
        return showSeatRepository.findByShowId(showId);
    }
}