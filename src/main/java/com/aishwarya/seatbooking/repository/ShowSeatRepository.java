package com.aishwarya.seatbooking.repository;

import java.util.List;
import com.aishwarya.seatbooking.entity.SeatStatus;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.entity.ShowSeat;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {
       List<ShowSeat> findByShowId(Long showId);

       //THIS LOCKS ONE SEAT AT A TIME
       @Lock(LockModeType.PESSIMISTIC_WRITE)
       @Query("SELECT ss FROM ShowSeat ss WHERE ss.id = :id")
       Optional<ShowSeat> findByIdForUpdate(@Param("id") Long id);

       //BUT TO PREVENT DEADLOCK, WE NEED TO LOCK MULTIPLE SEATS AT A TIME IN ASCENDING ORDER

       //TO AUTOMATICALLY MAKE SEAT AVAILABLE SEAT HELD EXPIRES
       @Modifying
       @Query("""
              UPDATE ShowSeat ss
              SET ss.status = 'AVAILABLE',
                  ss.heldBy = NULL,
                  ss.holdExpiresAt = NULL
              WHERE ss.status = 'HELD'
              AND (ss.holdExpiresAt IS NULL OR ss.holdExpiresAt <= :now)
              """)
       int releaseExpiredHolds(@Param("now") LocalDateTime now);

       //Counts how many seats a user holds
       long countByHeldByAndStatusAndHoldExpiresAtAfter(
               AppUser user,
               SeatStatus status,
               LocalDateTime now
       );
}
