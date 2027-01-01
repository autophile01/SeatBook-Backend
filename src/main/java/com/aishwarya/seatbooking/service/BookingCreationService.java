package com.aishwarya.seatbooking.service;

import java.time.LocalDateTime;
import com.aishwarya.seatbooking.entity.SeatStatus;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.dto.BookingRequest;
import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.entity.Booking;
import com.aishwarya.seatbooking.entity.BookingSeat;
import com.aishwarya.seatbooking.entity.IdempotencyRecord;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.exception.SeatNotAvailableException;
import com.aishwarya.seatbooking.repository.AppUserRepository;
import com.aishwarya.seatbooking.repository.BookingRepository;
import com.aishwarya.seatbooking.repository.BookingSeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;
import com.aishwarya.seatbooking.repository.IdempotencyRecordRepository;
import com.aishwarya.seatbooking.util.RequestHashUtil;

@Service
public class BookingCreationService {

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final ShowSeatRepository showSeatRepository;
    private final ShowRepository showRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final RequestHashUtil requestHashUtil;
    private final AppUserRepository appUserRepository;

    public BookingCreationService(
            BookingRepository bookingRepository,
            BookingSeatRepository bookingSeatRepository,
            ShowSeatRepository showSeatRepository,
            ShowRepository showRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            RequestHashUtil requestHashUtil,
            AppUserRepository appUserRepository) {

        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.showSeatRepository = showSeatRepository;
        this.showRepository = showRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.requestHashUtil = requestHashUtil;
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public Booking createBooking(BookingRequest request, String idempotencyKey, String email) {

        //Retrieve the User
        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        //Empty & Null Seats Validation
        if (request.getShowSeatIds() == null || request.getShowSeatIds().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one seat must be selected"
            );
        }

        //Adding Duplicate ids validation
        if (new HashSet<>(request.getShowSeatIds()).size()
                != request.getShowSeatIds().size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate seat IDs are not allowed"
            );
        }

        // Step 1: Generate request hash
        String requestHash = requestHashUtil.generateHash(request);

        // Step 2: Get the show
        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Show not found"
        ));

        // Step 3: Sort seat IDs to maintain consistent locking order
        List<Long> sortedSeatIds = request.getShowSeatIds()
                .stream()
                .sorted()
                .toList();

        // Step 4: Acquire pessimistic locks
        List<ShowSeat> selectedShowSeats = new ArrayList<>();

        for (Long showSeatId : sortedSeatIds) {

            ShowSeat showSeat = showSeatRepository.findByIdForUpdate(showSeatId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "ShowSeat not found"
            ));

            selectedShowSeats.add(showSeat);
        }

        // Step 5: Recheck idempotency after acquiring seat locks
        Optional<IdempotencyRecord> existingRecord =
                idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey);

        if (existingRecord.isPresent()) {

            IdempotencyRecord record = existingRecord.get();

            // Verify that the existing booking belongs to the authenticated user
            if (record.getBooking().getUser() == null ||
                    !record.getBooking().getUser().getEmail().equalsIgnoreCase(email)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key belongs to another user"
                );
            }

            if (!record.getRequestHash().equals(requestHash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with a different request"
                );
            }

            return record.getBooking();
        }

        // Step 6: Validate seats
        /*
         * Seat Booking Rules:
         *
         * 1. AVAILABLE seat                        -> Booking allowed
         * 2. HELD by current user (not expired)    -> Booking allowed
         * 3. HELD by another user (not expired)    -> Booking rejected
         * 4. HELD but expired                      -> Booking allowed
         * 5. BOOKED seat                           -> Booking rejected
         */
        LocalDateTime now = LocalDateTime.now();
        for (ShowSeat showSeat : selectedShowSeats) {

            // Verify that the selected seat belongs to the requested show
            if (!showSeat.getShow().getId().equals(show.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected seat does not belong to this show"
                );
            }

            // Rule 5: Reject already booked seats
            if (showSeat.getStatus() == SeatStatus.BOOKED) {
                throw new SeatNotAvailableException("Seat is already booked");
            }

            // Rules 2, 3 and 4: Validate held seats
            if (showSeat.getStatus() == SeatStatus.HELD) {

                // Rule 4: A null or past expiry time means the hold has expired
                boolean holdExpired = showSeat.getHoldExpiresAt() == null
                        || !showSeat.getHoldExpiresAt().isAfter(now);

                // Rule 2: Check whether the current user owns the active hold
                boolean heldByCurrentUser = showSeat.getHeldBy() != null
                        && showSeat.getHeldBy().getId().equals(user.getId());

                // Rule 3: Reject an active hold belonging to another user
                if (!holdExpired && !heldByCurrentUser) {
                    throw new SeatNotAvailableException(
                            "Seat is held by another user"
                    );
                }

            // Rule 1: Allow AVAILABLE seats; reject unexpected statuses
            } else if (showSeat.getStatus() != SeatStatus.AVAILABLE) {
                throw new SeatNotAvailableException("Seat is not available");
            }
        }

        // Step 7: Create booking
        Booking booking = new Booking();

        booking.setShow(show);
        booking.setBookingTime(LocalDateTime.now());
        booking.setStatus("CONFIRMED");
        booking.setUser(user);

        Booking savedBooking = bookingRepository.save(booking);

        // Step 8: Create BookingSeat records and update seat status
        for (ShowSeat showSeat : selectedShowSeats) {

            BookingSeat bookingSeat = new BookingSeat();

            bookingSeat.setBooking(savedBooking);
            bookingSeat.setShowSeat(showSeat);

            bookingSeatRepository.save(bookingSeat);

            showSeat.setStatus(SeatStatus.BOOKED);

            // Clear hold details because the seat is now booked
            showSeat.setHeldBy(null);
            showSeat.setHoldExpiresAt(null);

            showSeatRepository.save(showSeat);
        }

        // Step 9: Save idempotency record
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord();

        idempotencyRecord.setIdempotencyKey(idempotencyKey);
        idempotencyRecord.setRequestHash(requestHash);
        idempotencyRecord.setBooking(savedBooking);

        idempotencyRecordRepository.saveAndFlush(idempotencyRecord);

        return savedBooking;
    }
}
