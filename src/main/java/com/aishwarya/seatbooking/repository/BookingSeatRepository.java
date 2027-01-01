package com.aishwarya.seatbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.aishwarya.seatbooking.entity.BookingSeat;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    long countByShowSeat_Id(Long showSeatId);

}