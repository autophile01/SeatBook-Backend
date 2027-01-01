package com.aishwarya.seatbooking.controller;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import com.aishwarya.seatbooking.service.MovieService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;

import com.aishwarya.seatbooking.dto.MovieRequest;
import com.aishwarya.seatbooking.dto.MovieUpdateRequest;
import com.aishwarya.seatbooking.dto.MovieResponse;
import com.aishwarya.seatbooking.entity.Movie;

@RestController
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/movies")
    public MovieResponse addMovie(@Valid @RequestBody MovieRequest request) {

        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setGenre(request.getGenre());
        movie.setDuration(request.getDuration());

        Movie savedMovie = movieService.addMovie(movie);

        return convertToResponse(savedMovie);
    }

    @GetMapping("/api/movies")
    public List<MovieResponse> getAllMovies() {

        return movieService.getAllMovies()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/api/movies/{id}")
    public MovieResponse getMovieById(@PathVariable Long id) {

        Movie movie = movieService.getMovieById(id);

        return convertToResponse(movie);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/movies/{id}")
    public ResponseEntity<String> deleteMovie(@PathVariable Long id) {

        boolean deleted = movieService.deleteMovie(id);

        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Movie not found with id: " + id);
        }

        return ResponseEntity.ok("Movie deleted successfully");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/movies/{id}")
    public MovieResponse updateMovie(
            @PathVariable Long id,
            @Valid @RequestBody MovieRequest request) {

        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setGenre(request.getGenre());
        movie.setDuration(request.getDuration());

        Movie updatedMovie = movieService.updateMovie(id, movie);

        return convertToResponse(updatedMovie);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/api/movies/{id}")
    public MovieResponse patchMovie(
            @PathVariable Long id,
            @Valid @RequestBody MovieUpdateRequest request) {

        Movie updatedMovie = movieService.patchMovie(id, request);

        return convertToResponse(updatedMovie);
    }

    // Converts Movie entity into MovieResponse DTO
    private MovieResponse convertToResponse(Movie movie) {

        MovieResponse response = new MovieResponse();

        response.setId(movie.getId());
        response.setTitle(movie.getTitle());
        response.setGenre(movie.getGenre());
        response.setDuration(movie.getDuration());

        return response;
    }
}