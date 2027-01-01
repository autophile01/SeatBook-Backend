package com.aishwarya.seatbooking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.aishwarya.seatbooking.dto.LoginResponse;
import com.aishwarya.seatbooking.entity.Movie;
import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.entity.ShowSeat;
import com.aishwarya.seatbooking.repository.BookingSeatRepository;
import com.aishwarya.seatbooking.repository.MovieRepository;
import com.aishwarya.seatbooking.repository.SeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class BookingConcurrentScenariosTest {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    @Autowired
    private BookingSeatRepository bookingSeatRepository;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Long testShowId;
    private Long firstShowSeatId;
    private Long secondShowSeatId;

    private String firstUserToken;
    private String secondUserToken;

    private final String runId = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() throws Exception {

        // 1. Register and authenticate two different users

        firstUserToken = registerAndLogin(
                "user1-" + UUID.randomUUID() + "@example.com");

        secondUserToken = registerAndLogin(
                "user2-" + UUID.randomUUID() + "@example.com");

        // 2. Create Movie

        Movie movie = new Movie();
        movie.setTitle("Concurrent Movie " + runId);
        movie.setGenre("Action");
        movie.setDuration(150);

        movie = movieRepository.save(movie);

        // 3. Create Show

        String theatreName = "Concurrent Theatre " + runId;

        Show show = new Show();
        show.setMovie(movie);
        show.setTheatreName(theatreName);
        show.setScreenName("Screen 1");
        show.setShowDate(LocalDate.now().plusDays(1));
        show.setStartTime(LocalTime.of(18, 0));

        show = showRepository.save(show);

        testShowId = show.getId();

        // 4. Create two Seats

        Seat firstSeat = createSeat(theatreName, 1);
        Seat secondSeat = createSeat(theatreName, 2);

        // 5. Create two available ShowSeats

        ShowSeat firstShowSeat = createShowSeat(show, firstSeat);
        ShowSeat secondShowSeat = createShowSeat(show, secondSeat);

        firstShowSeatId = firstShowSeat.getId();
        secondShowSeatId = secondShowSeat.getId();
    }

    private String registerAndLogin(String email) throws Exception {

        String password = "ConcurrencyTest@123";

        // Register user

        HttpRequest registerRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/auth/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        """
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)))
                .build();

        HttpResponse<String> registerResponse = client.send(
                registerRequest,
                HttpResponse.BodyHandlers.ofString());

        assertEquals(201, registerResponse.statusCode(),
                "Registration failed: " + registerResponse.body());

        // Login user

        HttpRequest loginRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        """
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)))
                .build();

        HttpResponse<String> loginResponse = client.send(
                loginRequest,
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, loginResponse.statusCode(),
                "Login failed: " + loginResponse.body());

        LoginResponse loginResult = objectMapper.readValue(
                loginResponse.body(),
                LoginResponse.class);

        String token = loginResult.getToken();

        assertTrue(token != null && !token.isBlank(),
                "JWT token was not generated.");

        return token;
    }

    private Seat createSeat(String theatreName, int seatNumber) {

        Seat seat = new Seat();

        seat.setRowName("A");
        seat.setSeatNumber(seatNumber);
        seat.setScreenName("Screen 1");
        seat.setTheatreName(theatreName);

        return seatRepository.save(seat);
    }

    private ShowSeat createShowSeat(Show show, Seat seat) {

        ShowSeat showSeat = new ShowSeat();

        showSeat.setShow(show);
        showSeat.setSeat(seat);
        showSeat.setStatus(SeatStatus.AVAILABLE);

        return showSeatRepository.save(showSeat);
    }

    // Sends two booking requests simultaneously

    private List<Integer> executeConcurrently(
            Callable<Integer> firstRequest,
            Callable<Integer> secondRequest) throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch readySignal = new CountDownLatch(2);
        CountDownLatch startSignal = new CountDownLatch(1);

        Callable<Integer> firstTask = () -> {
            readySignal.countDown();
            startSignal.await();
            return firstRequest.call();
        };

        Callable<Integer> secondTask = () -> {
            readySignal.countDown();
            startSignal.await();
            return secondRequest.call();
        };

        try {

            Future<Integer> firstResult = executor.submit(firstTask);
            Future<Integer> secondResult = executor.submit(secondTask);

            assertTrue(readySignal.await(10, TimeUnit.SECONDS),
                    "Requests did not become ready in time.");

            // Release both requests together
            startSignal.countDown();

            return List.of(
                    firstResult.get(30, TimeUnit.SECONDS),
                    secondResult.get(30, TimeUnit.SECONDS));

        } finally {

            startSignal.countDown();
            executor.shutdownNow();
        }
    }

    private int sendBookingRequest(
            String token,
            Long showSeatId,
            String idempotencyKey) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/bookings"))
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", idempotencyKey)
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(
                        """
                        {
                            "showId": %d,
                            "showSeatIds": [%d]
                        }
                        """.formatted(testShowId, showSeatId)))
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString());

        return response.statusCode();
    }

    // SCENARIO 1:
    // Two different users attempt to book the SAME seat.

    @Test
    void differentUsersBookingSameSeatConcurrently() throws Exception {

        List<Integer> statuses = executeConcurrently(

                () -> sendBookingRequest(
                        firstUserToken,
                        firstShowSeatId,
                        "same-seat-user1-" + runId),

                () -> sendBookingRequest(
                        secondUserToken,
                        firstShowSeatId,
                        "same-seat-user2-" + runId)
        );

        long successCount = statuses.stream()
                .filter(status -> status == 200)
                .count();

        long conflictCount = statuses.stream()
                .filter(status -> status == 409)
                .count();

        assertEquals(1, successCount,
                "Exactly one user should successfully book the seat.");

        assertEquals(1, conflictCount,
                "The other user should receive HTTP 409.");

        assertEquals(1L,
                bookingSeatRepository.countByShowSeat_Id(firstShowSeatId),
                "Only one BookingSeat record should exist.");
    }

    // SCENARIO 2:
    // Two different users attempt to book DIFFERENT seats.

    @Test
    void differentUsersBookingDifferentSeatsConcurrently() throws Exception {

        List<Integer> statuses = executeConcurrently(

                () -> sendBookingRequest(
                        firstUserToken,
                        firstShowSeatId,
                        "different-seat-user1-" + runId),

                () -> sendBookingRequest(
                        secondUserToken,
                        secondShowSeatId,
                        "different-seat-user2-" + runId)
        );

        long successCount = statuses.stream()
                .filter(status -> status == 200)
                .count();

        long conflictCount = statuses.stream()
                .filter(status -> status == 409)
                .count();

        assertEquals(2, successCount,
                "Both users should successfully book their different seats.");

        assertEquals(0, conflictCount,
                "There should be no booking conflicts.");

        assertEquals(1L,
                bookingSeatRepository.countByShowSeat_Id(firstShowSeatId),
                "First seat should have exactly one booking.");

        assertEquals(1L,
                bookingSeatRepository.countByShowSeat_Id(secondShowSeatId),
                "Second seat should have exactly one booking.");
    }
}