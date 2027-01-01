package com.aishwarya.seatbooking;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class Booking1000ConcurrencyTest {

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

    private static final int TOTAL_REQUESTS = 1000;

    private Long testShowId;
    private Long testShowSeatId;

    private String jwtToken;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        // 1. Register a unique test user

        String email = "concurrency-" + UUID.randomUUID() + "@example.com";
        String password = "ConcurrencyTest@123";

        HttpRequest registerRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/auth/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        """
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)
                ))
                .build();

        HttpResponse<String> registerResponse = client.send(
                registerRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(201, registerResponse.statusCode(),
                "Test user registration failed: " + registerResponse.body());

        // 2. Login and obtain JWT token

        HttpRequest loginRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        """
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)
                ))
                .build();

        HttpResponse<String> loginResponse = client.send(
                loginRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, loginResponse.statusCode(),
                "Test user login failed: " + loginResponse.body());

        LoginResponse loginResult = objectMapper.readValue(
                loginResponse.body(),
                LoginResponse.class
        );

        jwtToken = loginResult.getToken();

        assertTrue(jwtToken != null && !jwtToken.isBlank(),
                "JWT token was not generated.");

        // 3. Create Movie

        Movie movie = new Movie();
        movie.setTitle("Concurrency Test Movie");
        movie.setGenre("Action");
        movie.setDuration(150);

        movie = movieRepository.save(movie);

        // 4. Create Show

        Show show = new Show();
        show.setMovie(movie);
        show.setTheatreName("Concurrency Test Theatre");
        show.setScreenName("Screen 1");
        show.setShowDate(LocalDate.now().plusDays(1));
        show.setStartTime(LocalTime.of(18, 0));

        show = showRepository.save(show);

        testShowId = show.getId();

        // 5. Create Seat

        Seat seat = new Seat();
        seat.setRowName("A");
        seat.setSeatNumber(1);
        seat.setScreenName("Screen 1");
        seat.setTheatreName("Concurrency Test Theatre");

        seat = seatRepository.save(seat);

        // 6. Create ShowSeat

        ShowSeat showSeat = new ShowSeat();
        showSeat.setShow(show);
        showSeat.setSeat(seat);
        showSeat.setStatus(SeatStatus.AVAILABLE);

        showSeat = showSeatRepository.save(showSeat);

        testShowSeatId = showSeat.getId();
    }

    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger conflictCount = new AtomicInteger(0);
    private final AtomicInteger otherErrorCount = new AtomicInteger(0);
    private final AtomicInteger requestFailureCount = new AtomicInteger(0);

    private final String RUN_ID = UUID.randomUUID().toString();

    @Test
    void concurrencyTest() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        ExecutorService executor = Executors.newFixedThreadPool(TOTAL_REQUESTS);

        CountDownLatch readySignal = new CountDownLatch(TOTAL_REQUESTS);
        CountDownLatch startSignal = new CountDownLatch(1);

        for (int i = 0; i < TOTAL_REQUESTS; i++) {

            String idempotencyKey = "booking-1000-" + RUN_ID + "-" + i;

            executor.submit(() -> {

                readySignal.countDown();

                try {

                    startSignal.await();

                    // HTTP request will go here

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create("http://localhost:" + port + "/api/bookings"))
                            .header("Content-Type", "application/json")
                            .header("Idempotency-Key", idempotencyKey)
                            .header("Authorization", "Bearer " + jwtToken)
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    """
                                    {
                                        "showId": %d,
                                        "showSeatIds": [%d]
                                    }
                                    """.formatted(testShowId, testShowSeatId)
                            ))
                            .build();

                    HttpResponse<String> response = client.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

                    int statusCode = response.statusCode();

                    if (statusCode == 200) {

                        successCount.incrementAndGet();

                    } else if (statusCode == 409) {

                        conflictCount.incrementAndGet();

                    } else {

                        otherErrorCount.incrementAndGet();

                        System.out.println(
                                "Unexpected HTTP status: " + statusCode
                                + " | Response: " + response.body()
                        );
                    }

                } catch (Exception e) {

                    requestFailureCount.incrementAndGet();
                    e.printStackTrace();
                }

            });

        }

        // Wait until all 1000 workers are ready

        readySignal.await();

        // Release all workers together

        startSignal.countDown();

        // Stop accepting new tasks

        executor.shutdown();

        // Wait for all requests to complete

        boolean completed = executor.awaitTermination(400, TimeUnit.SECONDS);

        if (!completed) {

            System.out.println("TEST INCOMPLETE: Not all requests finished.");

            executor.shutdownNow();

            throw new IllegalStateException("Concurrency test timed out.");
        }

        //Print Final Test Results

        System.out.println("\n========== CONCURRENCY TEST RESULTS ==========");
        System.out.println("Total requests      : " + TOTAL_REQUESTS);
        System.out.println("Successful bookings : " + successCount.get());
        System.out.println("HTTP 409 conflicts  : " + conflictCount.get());
        System.out.println("Other HTTP errors   : " + otherErrorCount.get());
        System.out.println("Request failures    : " + requestFailureCount.get());

        System.out.println("Total responses     : "
                + (successCount.get() + conflictCount.get() + otherErrorCount.get()));

        System.out.println("================================================");

        // Automated Assertions

        assertTrue(completed, "Concurrency test timed out.");

        assertEquals(1, successCount.get(),
                "Exactly one booking should succeed.");

        assertEquals(999, conflictCount.get(),
                "Remaining 999 requests should receive HTTP 409.");

        assertEquals(0, otherErrorCount.get(),
                "There should be no unexpected HTTP errors.");

        assertEquals(0, requestFailureCount.get(),
                "There should be no request execution failures.");

        long bookingSeatCount =
                bookingSeatRepository.countByShowSeat_Id(testShowSeatId);

        assertEquals(1L, bookingSeatCount,
                "Exactly one BookingSeat record should exist in the database.");
    }
}


/* NOTES
   - HttpClient – sends actual HTTP requests to your Spring Boot application.
   - ExecutorService – manages our 1000 worker threads.
   - CountDownLatch – synchronizes when requests start.
   - AtomicInteger – safely counts successful and rejected responses across multiple threads.
   - TOTAL_REQUESTS – keeps our test size configurable.
*/