package com.aishwarya.seatbooking;

import org.junit.jupiter.api.Test;
import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.enums.Role;
import com.aishwarya.seatbooking.repository.AppUserRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import com.aishwarya.seatbooking.service.BookingService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.repository.BookingRepository;
import com.aishwarya.seatbooking.repository.BookingSeatRepository;
import com.aishwarya.seatbooking.repository.IdempotencyRecordRepository;
import com.aishwarya.seatbooking.repository.MovieRepository;
import com.aishwarya.seatbooking.repository.SeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;
import com.aishwarya.seatbooking.exception.SeatNotAvailableException;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import com.aishwarya.seatbooking.dto.BookingRequest;
import com.aishwarya.seatbooking.entity.Booking;
import com.aishwarya.seatbooking.entity.Movie;
import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.entity.ShowSeat;

//INTEGRATION TESTING
/*- @SpringBootTest → Loads the complete Spring application context, including our services, repositories and database configuration.
  - @AutoConfigureMockMvc → Configures MockMvc so we can simulate HTTP requests through Spring MVC
*/

@SpringBootTest
@AutoConfigureMockMvc
class BookingIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    @Autowired
    private BookingSeatRepository bookingSeatRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private MockMvc mockMvc;

    //----------------- AUTO TESTING DATA CREATION BEGINS ----------------------------------------------

    //TEST CREATES THEIR OWN TESTING DATA AUTOMATICALLY, INSTEAD OF RELYING ON HARDCODED DB VALUES
    private Long testShowId;         //har test ke liye create hone wale show ki ID.
    private Long availableSeatId1;  // booking ke liye available seats ki IDs.
    private Long availableSeatId2;
    private Long bookedSeatId;     //pehle se booked seat ki ID.
    private Long otherShowSeatId;  //doosre show ki seat ki ID, different-show validation test ke liye.
    private String testUserEmail;  //test user variable

    //@BeforeEach ka meaning hai: JUnit har test method execute hone se pehle setUp() execute karega.
    @BeforeEach
    void setUp() {

        // 1. Create a user
        AppUser user = appUserRepository.findByEmail("integration-test@gmail.com")
                .orElseGet(() -> {
                    AppUser newUser = new AppUser();
                    newUser.setEmail("integration-test@gmail.com");
                    newUser.setPassword("testpassword123");
                    newUser.setRole(Role.USER);

                    return appUserRepository.save(newUser);
                });

        testUserEmail = user.getEmail();

        // 2. Create Movie
        Movie movie = new Movie();
        movie.setTitle("Test Movie");
        movie.setGenre("Action");
        movie.setDuration(150);

        movie = movieRepository.save(movie);

        // 3. Create Show
        Show show = new Show();
        show.setMovie(movie);
        show.setTheatreName("Test Theatre");
        show.setScreenName("Screen 1");
        show.setShowDate(LocalDate.now().plusDays(1));
        show.setStartTime(LocalTime.of(18, 0));

        show = showRepository.save(show);

        testShowId = show.getId();

        // 3. Create two AVAILABLE seats
        availableSeatId1 = createShowSeat(show, "A", 1, SeatStatus.AVAILABLE);
        availableSeatId2 = createShowSeat(show, "A", 2, SeatStatus.AVAILABLE);

        // 4. Create one BOOKED seat
        bookedSeatId = createShowSeat(show, "A", 3, SeatStatus.BOOKED);

        // 5. Create another Show
        Show anotherShow = new Show();
        anotherShow.setMovie(movie);
        anotherShow.setTheatreName("Test Theatre");
        anotherShow.setScreenName("Screen 1");
        anotherShow.setShowDate(LocalDate.now().plusDays(1));
        anotherShow.setStartTime(LocalTime.of(21, 0));

        anotherShow = showRepository.save(anotherShow);

        // 6. Create seat belonging to another Show
        otherShowSeatId = createShowSeat(
            anotherShow, "B", 1, SeatStatus.AVAILABLE
        );
    }

    //Helper Method
    private Long createShowSeat(
            Show show, String row, int seatNumber, SeatStatus status) {

        Seat seat = new Seat();
        seat.setRowName(row);
        seat.setSeatNumber(seatNumber);
        seat.setScreenName("Screen 1");
        seat.setTheatreName("Test Theatre");

        seat = seatRepository.save(seat);

        ShowSeat showSeat = new ShowSeat();
        showSeat.setShow(show);
        showSeat.setSeat(seat);
        showSeat.setStatus(status);

        showSeat = showSeatRepository.save(showSeat);

        return showSeat.getId();
    }

    //----------------- AUTO TESTING DATA CREATION ENDS ----------------------------------------------

    //----------------- INTEGRATION TESTING BEGINS ---------------------------------------------------

    //TEST-1 : BOOKING NEW REQUEST
    @Test
    @Transactional
    void testCreateBookingSuccessfully() {
        BookingRequest request = new BookingRequest();

        request.setShowId(testShowId);
        request.setShowSeatIds(List.of(availableSeatId1, availableSeatId2));

        String idempotencyKey = "integration-test-001";

        Booking result = bookingService.createBooking(request, idempotencyKey, testUserEmail);

        assertNotNull(result);
        assertNotNull(result.getId());
        assertEquals("CONFIRMED", result.getStatus());

        assertTrue(bookingRepository.findById(result.getId()).isPresent());

        assertEquals(SeatStatus.BOOKED, showSeatRepository.findById(availableSeatId1).get().getStatus());
        assertEquals(SeatStatus.BOOKED, showSeatRepository.findById(availableSeatId2).get().getStatus());

        assertEquals(2, bookingSeatRepository.findAll()
                .stream()
                .filter(bookingSeat -> bookingSeat.getBooking().getId().equals(result.getId()))
                .count());

        assertTrue(
                idempotencyRecordRepository
                    .findByIdempotencyKey(idempotencyKey)
                    .isPresent()
        );
    }

    //TEST-2 : BOOKING AN ALREADY BOOKED SEAT
    @Test
    @Transactional
    void testBookingAlreadyBookedSeat() {

        BookingRequest request = new BookingRequest();
        request.setShowId(testShowId);
        request.setShowSeatIds(List.of(bookedSeatId));

        String idempotencyKey = "integration-test-002";

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        assertThrows(SeatNotAvailableException.class, () -> {
            bookingService.createBooking(request, idempotencyKey, testUserEmail);
        });

        assertEquals(bookingsBefore, bookingRepository.count()); //No new booking
        assertEquals(bookingSeatsBefore, bookingSeatRepository.count()); //No partial booking-seat records
        assertEquals(SeatStatus.BOOKED, showSeatRepository.findById(bookedSeatId).get().getStatus()); // Existing seat wasn't modified
    }

    //TEST-3 : User tries to book a seat belonging to a different show?
    @Test
    @Transactional
    void testBookingSeatFromDifferentShow() {

        BookingRequest request = new BookingRequest();
        request.setShowId(testShowId);
        request.setShowSeatIds(List.of(otherShowSeatId));

        String idempotencyKey = "integration-test-003";

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(request, idempotencyKey, testUserEmail)
        );

        assertEquals(bookingsBefore, bookingRepository.count());
        assertEquals(bookingSeatsBefore, bookingSeatRepository.count());
        assertEquals(SeatStatus.AVAILABLE, showSeatRepository.findById(otherShowSeatId).get().getStatus());

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(
                "Selected seat does not belong to this show",
                exception.getReason()
        );
    }

    //TEST-4 : INTEGRATION TESTING FOR IDEMPOTENCY : Same key + Same request pay load
    /*
      Expected behaviour:
      - First request creates a booking.
      - Second request returns the existing booking.
      - No duplicate booking is created.
    */
    @Test
    @Transactional
    void testSameIdempotencyKeyAndSamePayload() {

        BookingRequest request = new BookingRequest();
        request.setShowId(testShowId);
        request.setShowSeatIds(List.of(availableSeatId1, availableSeatId2));

        String idempotencyKey = "integration-test-004";

        long bookingsBefore = bookingRepository.count();

        Booking firstBooking =
                bookingService.createBooking(request, idempotencyKey, testUserEmail);

        Booking secondBooking =
                bookingService.createBooking(request, idempotencyKey, testUserEmail);

        assertEquals(firstBooking.getId(), secondBooking.getId());
        assertEquals(bookingsBefore + 1, bookingRepository.count());

        assertEquals(
                1,
                idempotencyRecordRepository
                    .findByIdempotencyKey(idempotencyKey)
                    .stream()
                    .count()
        );
    }

    // TEST-5: MULTIPLE SEATS — ONE UNAVAILABLE
    @Test
    @Transactional
    void testBookingMultipleSeatsWhenOneIsUnavailable() {

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        BookingRequest request = new BookingRequest();
        request.setShowId(testShowId);
        request.setShowSeatIds(List.of(availableSeatId1, bookedSeatId));

        String idempotencyKey = "integration-test-005";

        assertThrows(SeatNotAvailableException.class, () -> {
            bookingService.createBooking(request, idempotencyKey, testUserEmail);
        });

        assertEquals(bookingsBefore, bookingRepository.count());

        assertEquals(bookingSeatsBefore, bookingSeatRepository.count());

        assertEquals(SeatStatus.AVAILABLE, showSeatRepository.findById(availableSeatId1).get().getStatus());

        assertEquals(SeatStatus.BOOKED, showSeatRepository.findById(bookedSeatId).get().getStatus());
    }

    // TEST-6: SAME IDEMPOTENCY KEY + DIFFERENT PAYLOAD
    @Test
    @Transactional
    void testSameIdempotencyKeyWithDifferentPayload() {

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        String idempotencyKey = "integration-test-006";

        BookingRequest firstRequest = new BookingRequest();
        firstRequest.setShowId(testShowId);
        firstRequest.setShowSeatIds(List.of(availableSeatId1, availableSeatId2));

        Booking firstBooking =
                bookingService.createBooking(firstRequest, idempotencyKey, testUserEmail);

        BookingRequest secondRequest = new BookingRequest();
        secondRequest.setShowId(testShowId);
        secondRequest.setShowSeatIds(List.of(availableSeatId1));

        //        assertThrows(RuntimeException.class, () -> {
        //            bookingService.createBooking(secondRequest, idempotencyKey);
        //        });

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(secondRequest, idempotencyKey, testUserEmail)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(bookingsBefore + 1, bookingRepository.count());

        assertNotNull(firstBooking.getId());

        assertEquals(
                bookingSeatsBefore + 2,
                bookingSeatRepository.count()
        );

        assertTrue(
                idempotencyRecordRepository
                    .findByIdempotencyKey(idempotencyKey)
                    .isPresent()
        );
    }

    //MOCKMVC TEST CASES BEGINS - USED TO TEST CONTROLLER (HTTP REQUEST RESPONSE FLOW)
    @Test
    void testMissingIdempotencyKeyReturns400() throws Exception {

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void testDifferentPayloadWithSameKeyReturns409() throws Exception {

        String idempotencyKey = "mockmvc-test-001";

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"showId": %d, "showSeatIds": [%d, %d]}
                        """.formatted(testShowId, availableSeatId1, availableSeatId2)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"showId": %d, "showSeatIds": [%d]}
                        """.formatted(testShowId, availableSeatId1)))
                .andExpect(status().isConflict());
    }

    //DUPLICATE SEAT BOOKING SCENARIO
    @Test
    @Transactional
    void testDuplicateSeatIdsReturns400() throws Exception {

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", "mockmvc-duplicate-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"showId": %d, "showSeatIds": [%d, %d]}
                        """.formatted(testShowId, availableSeatId1, availableSeatId1)))
                .andExpect(status().isBadRequest());

        assertEquals(bookingsBefore, bookingRepository.count());
        assertEquals(bookingSeatsBefore, bookingSeatRepository.count());
    }

    //TEST NULL OR EMPTY SEAT SCENARIOS
    @Test
    @Transactional
    void testEmptyAndNullSeatListsReturn400() throws Exception {

        long bookingsBefore = bookingRepository.count();
        long bookingSeatsBefore = bookingSeatRepository.count();

        // Case 1: Empty seat list
        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", "empty-seats-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"showId": %d, "showSeatIds": []}
                        """.formatted(testShowId)))
                .andExpect(status().isBadRequest());

        // Case 2: Null seat list
        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", "null-seats-001")
                .content("""
                        {"showId": %d, "showSeatIds": null}
                        """.formatted(testShowId))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        assertEquals(bookingsBefore, bookingRepository.count());
        assertEquals(bookingSeatsBefore, bookingSeatRepository.count());
    }

    //THROW CORRECT EXCEPTION FOR SHOW NOT FOUND
    @Test
    void testBookingWithInvalidShowId() throws Exception {

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", "invalid-show-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "showId": %d,
                            "showSeatIds": [%d]
                        }
                        """.formatted(Long.MAX_VALUE, availableSeatId1)))
                .andExpect(status().isNotFound());
    }

    //THROW CORRECT EXCEPTION FOR SHOW-SEAT NOT FOUND
    @Test
    void testBookingWithInvalidShowSeatId() throws Exception {

        mockMvc.perform(post("/api/bookings")
                .with(jwt().jwt(jwt -> jwt.subject(testUserEmail)))
                .header("Idempotency-Key", "invalid-seat-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "showId": %d,
                            "showSeatIds": [%d]
                        }
                        """.formatted(testShowId, Long.MAX_VALUE)))
                .andExpect(status().isNotFound());
    }

    //Test: Same key + same seats in different order (CANONICALISATION)
    @Test
    @Transactional
    void testSameIdempotencyKeyWithDifferentSeatOrder() {

        String idempotencyKey = "canonical-order-test";

        BookingRequest request1 = new BookingRequest();
        request1.setShowId(testShowId);
        request1.setShowSeatIds(List.of(availableSeatId1, availableSeatId2));

        BookingRequest request2 = new BookingRequest();
        request2.setShowId(testShowId);
        request2.setShowSeatIds(List.of(availableSeatId2, availableSeatId1));

        long bookingsBefore = bookingRepository.count();

        Booking firstBooking =
                bookingService.createBooking(request1, idempotencyKey, testUserEmail);

        Booking secondBooking =
                bookingService.createBooking(request2, idempotencyKey, testUserEmail);

        assertEquals(firstBooking.getId(), secondBooking.getId());

        assertEquals(bookingsBefore + 1, bookingRepository.count());
    }
}