package com.aishwarya.seatbooking.controller;

import java.util.List;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.aishwarya.seatbooking.dto.ShowRequest;
import com.aishwarya.seatbooking.dto.ShowResponse;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.service.ShowService;

import jakarta.validation.Valid;

@RestController
public class ShowController {

    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/shows")
    public ShowResponse createShow(@Valid @RequestBody ShowRequest request) {

        Show show = showService.createShow(request);

        return convertToResponse(show);
    }

    @GetMapping("/api/shows")
    public List<ShowResponse> getAllShows() {

        return showService.getAllShows()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @GetMapping("/api/shows/movie/{movieId}")
    public List<ShowResponse> getShowsByMovieId(
            @PathVariable Long movieId) {

        return showService.getShowsByMovieId(movieId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private ShowResponse convertToResponse(Show show) {

        ShowResponse response = new ShowResponse();

        response.setId(show.getId());
        response.setTheatreName(show.getTheatreName());
        response.setScreenName(show.getScreenName());
        response.setShowDate(show.getShowDate());
        response.setStartTime(show.getStartTime());
        response.setMovieId(show.getMovie().getId());

        return response;
    }
}