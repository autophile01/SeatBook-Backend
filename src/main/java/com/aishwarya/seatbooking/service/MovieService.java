package com.aishwarya.seatbooking.service;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.aishwarya.seatbooking.repository.MovieRepository;
import com.aishwarya.seatbooking.dto.MovieUpdateRequest;
import com.aishwarya.seatbooking.entity.Movie;
import java.util.List;

@Service
public class MovieService {

    private final MovieRepository movieRepository;

    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public Movie addMovie(Movie movie) {
        return movieRepository.save(movie);
    }

    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    public Movie getMovieById(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Movie not found"));
    }

    public boolean deleteMovie(Long id) {
         if (!movieRepository.existsById(id)) {
                return false;
            }

            movieRepository.deleteById(id);
            return true;
    }

    public Movie updateMovie(Long id, Movie updatedMovie) {

        Movie existingMovie = movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Movie not found"));

        existingMovie.setTitle(updatedMovie.getTitle());
        existingMovie.setGenre(updatedMovie.getGenre());
        existingMovie.setDuration(updatedMovie.getDuration());

        return movieRepository.save(existingMovie);
    }

    public Movie patchMovie(Long id, MovieUpdateRequest request) {

        Movie existingMovie = movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Movie not found"));

        if (request.getTitle() != null) {
            existingMovie.setTitle(request.getTitle());
        }

        if (request.getGenre() != null) {
            existingMovie.setGenre(request.getGenre());
        }

        if (request.getDuration() != null) {
            existingMovie.setDuration(request.getDuration());
        }

        return movieRepository.save(existingMovie);
    }

}