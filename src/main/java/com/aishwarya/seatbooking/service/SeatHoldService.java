package com.aishwarya.seatbooking.service;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.repository.AppUserRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;

@Service
public class SeatHoldService {

    private final ShowSeatRepository showSeatRepository;
    private final AppUserRepository appUserRepository;

    private static final int HOLD_DURATION_MINUTES = 5;
    private static final int MAX_ACTIVE_HOLDS = 5;

    public SeatHoldService(
            ShowSeatRepository showSeatRepository,
            AppUserRepository appUserRepository) {

        this.showSeatRepository = showSeatRepository;
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public ShowSeat holdSeat(Long showSeatId, String email) {

        // Step 1: Retrieve authenticated user

        AppUser existingUser = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        AppUser user = appUserRepository.findByIdForUpdate(existingUser.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        // Step 2: Acquire pessimistic lock

        ShowSeat showSeat = showSeatRepository.findByIdForUpdate(showSeatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "ShowSeat not found"
                ));

        // Step 3: Check whether seat is already booked

        if (showSeat.getStatus() == SeatStatus.BOOKED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat is already booked"
            );
        }

        // Step 4: Check whether another user's hold is still active

        LocalDateTime now = LocalDateTime.now();

        if (showSeat.getStatus() == SeatStatus.HELD
                && showSeat.getHoldExpiresAt() != null
                && showSeat.getHoldExpiresAt().isAfter(now)
                && (showSeat.getHeldBy() == null
                    || !showSeat.getHeldBy().getId().equals(user.getId()))) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat is currently held by another user"
            );
        }

        // Step 5: Check whether current user already has an active hold

        boolean alreadyHeldByCurrentUser =
                showSeat.getStatus() == SeatStatus.HELD
                && showSeat.getHeldBy() != null
                && showSeat.getHeldBy().getId().equals(user.getId())
                && showSeat.getHoldExpiresAt() != null
                && showSeat.getHoldExpiresAt().isAfter(now);

        // Step 6: Prevent more than one renewal

        if (alreadyHeldByCurrentUser
                && Boolean.TRUE.equals(showSeat.getHoldRenewed())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat hold can only be renewed once"
            );
        }

        // Step 7: Check maximum active holds per user

        if (!alreadyHeldByCurrentUser) {

            long activeHolds = showSeatRepository
                    .countByHeldByAndStatusAndHoldExpiresAtAfter(
                            user, SeatStatus.HELD, now
                    );

            if (activeHolds >= MAX_ACTIVE_HOLDS) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Maximum of 5 active seat holds allowed"
                );
            }
        }

        // Step 8: Hold or renew the seat

        showSeat.setStatus(SeatStatus.HELD);

        showSeat.setHeldBy(user);

        showSeat.setHoldExpiresAt(
                now.plusMinutes(HOLD_DURATION_MINUTES)
        );

        if (alreadyHeldByCurrentUser) {

            // First renewal

            showSeat.setHoldRenewed(true);

        } else {

            // New hold cycle

            showSeat.setHoldRenewed(false);
        }

        return showSeatRepository.save(showSeat);
    }
}