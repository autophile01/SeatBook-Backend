package com.aishwarya.seatbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.aishwarya.seatbooking.entity.Seat;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    boolean existsByTheatreNameAndScreenNameAndRowNameAndSeatNumber(
            String theatreName,
            String screenName,
            String rowName,
            Integer seatNumber);
}