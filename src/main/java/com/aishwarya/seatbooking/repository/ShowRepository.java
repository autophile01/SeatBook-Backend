package com.aishwarya.seatbooking.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.aishwarya.seatbooking.entity.Show;

public interface ShowRepository extends JpaRepository<Show, Long> {

    //Find all shows of a particular movie
    List<Show> findByMovieId(Long movieId);

    boolean existsByTheatreNameAndScreenName(
            String theatreName, String screenName);
}