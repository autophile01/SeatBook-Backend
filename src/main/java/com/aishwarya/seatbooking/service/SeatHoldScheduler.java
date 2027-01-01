package com.aishwarya.seatbooking.service;

import java.time.LocalDateTime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aishwarya.seatbooking.repository.ShowSeatRepository;

@Service
public class SeatHoldScheduler {

    private final ShowSeatRepository showSeatRepository;

    public SeatHoldScheduler(ShowSeatRepository showSeatRepository) {
        this.showSeatRepository = showSeatRepository;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void releaseExpiredHolds() {

        LocalDateTime now = LocalDateTime.now();

        int releasedCount = showSeatRepository.releaseExpiredHolds(now);

        if (releasedCount > 0) {
            System.out.println(releasedCount + " expired seat holds released.");
        }
    }
}