package com.aishwarya.seatbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.aishwarya.seatbooking.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

}