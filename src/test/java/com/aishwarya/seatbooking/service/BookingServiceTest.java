package com.aishwarya.seatbooking.service;

import static org.junit.jupiter.api.Assertions.*;
import com.aishwarya.seatbooking.entity.AppUser;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aishwarya.seatbooking.entity.IdempotencyRecord;
import com.aishwarya.seatbooking.repository.IdempotencyRecordRepository;
import org.mockito.InjectMocks;
import com.aishwarya.seatbooking.util.RequestHashUtil;
import java.util.List;
import com.aishwarya.seatbooking.dto.BookingRequest;
import com.aishwarya.seatbooking.entity.Booking;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import static org.mockito.Mockito.when;
import java.util.Optional;

import org.junit.jupiter.api.Test;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private IdempotencyRecordRepository idempotencyRecordRepository;
    @Mock
    private RequestHashUtil requestHashUtil;
    @Mock
    private BookingCreationService bookingCreationService;
    @Mock
    private IdempotencyLookupService idempotencyLookupService;
    @InjectMocks
    private BookingService bookingService;

    private final String testUserEmail = "unit-test@gmail.com";

    //TEST SCENARIO 1 - CREATING A NEW BOOKING REQUEST
    //A new idempotency key should allow booking creation.
    @Test
    void testCreateNewBooking() {

        // 1. Prepare input
        BookingRequest request = new BookingRequest();
        request.setShowId(1L);
        request.setShowSeatIds(List.of(10L, 11L));

        String idempotencyKey = "key-123";

        // 2. Prepare expected hash
        when(requestHashUtil.generateHash(request))
                .thenReturn("hash-123");

        // 3. Simulate key not existing
        when(idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());

        // 4. Prepare expected booking
        Booking expectedBooking = new Booking();
        expectedBooking.setId(100L);
        expectedBooking.setStatus("CONFIRMED");

        // 5. Mock booking creation
        when(bookingCreationService.createBooking(request, idempotencyKey, testUserEmail))
                .thenReturn(expectedBooking);

        // 6. Execute actual service method
        Booking result = bookingService.createBooking(request, idempotencyKey, testUserEmail);

        // 7. Verify result
        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals("CONFIRMED", result.getStatus());

        // 8. Verify interactions
        verify(bookingCreationService, times(1))
                .createBooking(request, idempotencyKey, testUserEmail);
    }


    //TEST SCENARIO 2 - DUPLICATE BOOKING REQUEST
    //An existing idempotency key with the same request should return the previous booking without creating another.
    @Test
    void testDuplicateBookingRequest() {

        // 1. Prepare request
        BookingRequest request = new BookingRequest();
        request.setShowId(1L);
        request.setShowSeatIds(List.of(10L, 11L));

        String idempotencyKey = "key-123";

        // 2. Mock generated hash
        when(requestHashUtil.generateHash(request))
                .thenReturn("hash-123");

        // 3. Prepare existing booking
        Booking existingBooking = new Booking();
        existingBooking.setId(100L);
        existingBooking.setStatus("CONFIRMED");

        AppUser existingUser = new AppUser();
        existingUser.setEmail(testUserEmail);
        existingBooking.setUser(existingUser);

        // 4. Prepare existing idempotency record
        IdempotencyRecord existingRecord = new IdempotencyRecord();
        existingRecord.setRequestHash("hash-123");
        existingRecord.setBooking(existingBooking);

        // 5. Tell Mockito that the record already exists
        when(idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingRecord));

        // 6. Execute actual BookingService
        Booking result = bookingService.createBooking(request, idempotencyKey, testUserEmail);

        // 7. Verify returned booking
        assertNotNull(result);
        assertEquals(100L, result.getId());

        // 8. Verify booking creation was never triggered
        verify(bookingCreationService, never())
                .createBooking(request, idempotencyKey, testUserEmail);
    }

    //TEST SCENARIO 3 - SAME IDEMPOTENCY KEY + DIFFERENT REQUEST
    //Same key, but different booking request. Your service should reject this with: HTTP 409 CONFLICT
    @Test
    void testDifferentRequestWithSameIdempotencyKey() {

        // 1. Prepare request
        BookingRequest request = new BookingRequest();
        request.setShowId(2L);
        request.setShowSeatIds(List.of(15L, 16L));

        String idempotencyKey = "key-123";

        // 2. Generate new request hash
        when(requestHashUtil.generateHash(request))
                .thenReturn("new-hash-456");

        // 3. Prepare existing record with different hash
        IdempotencyRecord existingRecord = new IdempotencyRecord();
        existingRecord.setRequestHash("old-hash-123");

        Booking existingBooking = new Booking();

        AppUser existingUser = new AppUser();
        existingUser.setEmail(testUserEmail);

        existingBooking.setUser(existingUser);
        existingRecord.setBooking(existingBooking);

        // 4. Tell Mockito that the key already exists
        when(idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingRecord));

        // 5. Execute and expect exception
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(request, idempotencyKey, testUserEmail)
        );

        // 6. Verify HTTP status
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        // 7. Verify booking creation never happened
        verify(bookingCreationService, never())
                .createBooking(request, idempotencyKey, testUserEmail);
    }


    // TEST SCENARIO 4 - CONCURRENT IDEMPOTENCY CONFLICT
    // Simulates two requests arriving with the same idempotency key.
    // The first request successfully saves the booking.
    // The second request encounters a database UNIQUE constraint violation.
    // If both requests have the same request hash, the existing booking should be returned instead of creating a duplicate.
    // NOTE: This is a Mockito unit test that simulates the database exception.
    // It does NOT create actual threads or test real concurrency.
    @Test
    void testConcurrentIdempotencyConflictReturnsExistingBooking() {

        BookingRequest request = new BookingRequest();
        request.setShowId(1L);
        request.setShowSeatIds(List.of(10L, 11L));

        String idempotencyKey = "key-123";

        when(requestHashUtil.generateHash(request))
                .thenReturn("hash-123");

        when(idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());

        when(bookingCreationService.createBooking(request, idempotencyKey, testUserEmail))
                .thenThrow(new DataIntegrityViolationException("Duplicate idempotency key"));

        Booking existingBooking = new Booking();
        existingBooking.setId(100L);
        existingBooking.setStatus("CONFIRMED");

        AppUser existingUser = new AppUser();
        existingUser.setEmail(testUserEmail);
        existingBooking.setUser(existingUser);

        IdempotencyRecord existingRecord = new IdempotencyRecord();
        existingRecord.setRequestHash("hash-123");
        existingRecord.setBooking(existingBooking);

        when(idempotencyLookupService.findByIdempotencyKey(idempotencyKey))
        .thenReturn(existingRecord);

        Booking result = bookingService.createBooking(request, idempotencyKey, testUserEmail);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals("CONFIRMED", result.getStatus());

        verify(idempotencyLookupService, times(1))
        .findByIdempotencyKey(idempotencyKey);

        verify(bookingCreationService, times(1))
        .createBooking(request, idempotencyKey, testUserEmail);
    }

}


/*
@Mock --> Create mock dependencies
@InjectMocks  --> Inject mocks into actual service
when().thenReturn() --> Control mock behaviour
verify() --> Verify method interactions
never() --> Verify method wasn't called
times() --> Verify invocation count
assertThrows() --> Verify expected exceptions

----------------------------------------------------------------------------
| Testing type        | What we'll test                                    |
----------------------------------------------------------------------------
| JUnit unit testing  | Individual business logic                          |
| Mockito testing     | Service behaviour with mocked dependencies         |
| Integration testing | Actual service + database interaction              |
| Concurrency testing | Multiple simultaneous booking requests             |
| Performance testing | 200 concurrent booking requests and response times |
----------------------------------------------------------------------------
*/
