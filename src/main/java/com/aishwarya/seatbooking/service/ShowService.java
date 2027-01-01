package com.aishwarya.seatbooking.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.aishwarya.seatbooking.dto.ShowRequest;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.MovieRepository;

@Service
public class ShowService {

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;

    public ShowService(
            ShowRepository showRepository,
            MovieRepository movieRepository) {

        this.showRepository = showRepository;
        this.movieRepository = movieRepository;
    }

    public Show createShow(ShowRequest request) {

        Show show = new Show();

        show.setTheatreName(request.getTheatreName());
        show.setScreenName(request.getScreenName());
        show.setShowDate(request.getShowDate());
        show.setStartTime(request.getStartTime());

        var movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Movie not found"));

        show.setMovie(movie);

        return showRepository.save(show);
    }

    public List<Show> getAllShows() {
        return showRepository.findAll();
    }

    public List<Show> getShowsByMovieId(Long movieId) {
        return showRepository.findByMovieId(movieId);
    }
}