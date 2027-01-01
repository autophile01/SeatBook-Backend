package com.aishwarya.seatbooking.service;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.dto.BookingRequest;
import com.aishwarya.seatbooking.entity.Booking;
import com.aishwarya.seatbooking.entity.IdempotencyRecord;
import com.aishwarya.seatbooking.repository.IdempotencyRecordRepository;
import com.aishwarya.seatbooking.util.RequestHashUtil;

@Service
public class BookingService {

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final RequestHashUtil requestHashUtil;
    private final BookingCreationService bookingCreationService;
    private final IdempotencyLookupService idempotencyLookupService;

    public BookingService(
            IdempotencyRecordRepository idempotencyRecordRepository,
            RequestHashUtil requestHashUtil,
            BookingCreationService bookingCreationService,
            IdempotencyLookupService idempotencyLookupService) {

        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.requestHashUtil = requestHashUtil;
        this.bookingCreationService = bookingCreationService;
        this.idempotencyLookupService = idempotencyLookupService;
    }

    public Booking createBooking(BookingRequest request, String idempotencyKey, String email) {

        //checking if null or empty seat
        if (request.getShowSeatIds() == null || request.getShowSeatIds().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one seat must be selected"
            );
        }

        // Step 1: Generate request hash
        String requestHash = requestHashUtil.generateHash(request);

        // Step 2: Check if this key already exists
        Optional<IdempotencyRecord> existingRecord =
                idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey);

        if (existingRecord.isPresent()) {

            IdempotencyRecord record = existingRecord.get();

            //Check if Idempotency Key belongs to different user (even if idempotency key & payload are same)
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

        // Step 3: Delegate actual booking creation
        try {

            return bookingCreationService.createBooking(request, idempotencyKey, email);

        } catch (DataIntegrityViolationException ex) {

            // Another concurrent request may have saved this key
            IdempotencyRecord record =
                    idempotencyLookupService.findByIdempotencyKey(idempotencyKey);

          //Check if Idempotency Key belongs to different user (even if idempotency key & payload are same)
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
    }
}
