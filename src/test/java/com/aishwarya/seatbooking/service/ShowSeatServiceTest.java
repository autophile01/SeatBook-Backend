package com.aishwarya.seatbooking.service;

import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;
import com.aishwarya.seatbooking.repository.ShowRepository;
import com.aishwarya.seatbooking.repository.SeatRepository;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Optional;
import com.aishwarya.seatbooking.dto.ShowSeatRequest;
import com.aishwarya.seatbooking.entity.Seat;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.Show;
import com.aishwarya.seatbooking.entity.ShowSeat;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ShowSeatServiceTest {

    @Mock
    private ShowSeatRepository showSeatRepository;

    @Mock
    private ShowRepository showRepository;

    @Mock
    private SeatRepository seatRepository;

    @InjectMocks
    private ShowSeatService showSeatService;
    
    @Test
    void createShowSeat_whenTheatreAndScreenMatch_shouldSucceed() {

        ShowSeatRequest request = new ShowSeatRequest();
        request.setShowId(1L);
        request.setSeatId(10L);

        Show show = new Show();
        show.setTheatreName("PVR Phoenix");
        show.setScreenName("Screen 1");

        Seat seat = new Seat();
        seat.setTheatreName("PVR Phoenix");
        seat.setScreenName("Screen 1");

        when(showRepository.findById(1L)).thenReturn(Optional.of(show));
        when(seatRepository.findById(10L)).thenReturn(Optional.of(seat));

        when(showSeatRepository.save(any(ShowSeat.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShowSeat result = showSeatService.createShowSeat(request);

        assertNotNull(result);
        assertEquals(SeatStatus.AVAILABLE, result.getStatus());
        assertEquals("PVR Phoenix", result.getShow().getTheatreName());

        verify(showSeatRepository).save(any(ShowSeat.class));
    }
    
    @Test
    void createShowSeat_whenTheatreDoesNotMatch_shouldThrowBadRequest() {

        ShowSeatRequest request = new ShowSeatRequest();
        request.setShowId(1L);
        request.setSeatId(10L);

        Show show = new Show();
        show.setTheatreName("PVR Phoenix");
        show.setScreenName("Screen 1");

        Seat seat = new Seat();
        seat.setTheatreName("INOX");
        seat.setScreenName("Screen 1");

        when(showRepository.findById(1L)).thenReturn(Optional.of(show));
        when(seatRepository.findById(10L)).thenReturn(Optional.of(seat));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> showSeatService.createShowSeat(request)
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(showSeatRepository, never()).save(any(ShowSeat.class));
    }
    
    @Test
    void createShowSeat_whenScreenDoesNotMatch_shouldThrowBadRequest() {

        ShowSeatRequest request = new ShowSeatRequest();
        request.setShowId(1L);
        request.setSeatId(10L);

        Show show = new Show();
        show.setTheatreName("PVR Phoenix");
        show.setScreenName("Screen 1");

        Seat seat = new Seat();
        seat.setTheatreName("PVR Phoenix");
        seat.setScreenName("Screen 2");

        when(showRepository.findById(1L)).thenReturn(Optional.of(show));
        when(seatRepository.findById(10L)).thenReturn(Optional.of(seat));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> showSeatService.createShowSeat(request)
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(showSeatRepository, never()).save(any(ShowSeat.class));
    }
    
    //Test 4 — Show does not exist → 404
    @Test
    void createShowSeat_whenShowDoesNotExist_shouldThrowNotFound() {

        ShowSeatRequest request = new ShowSeatRequest();
        request.setShowId(1L);
        request.setSeatId(10L);

        when(showRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> showSeatService.createShowSeat(request)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(seatRepository, never()).findById(anyLong());
        verify(showSeatRepository, never()).save(any(ShowSeat.class));
    }
    
    
    //Test 5 — Seat does not exist → 404
    @Test
    void createShowSeat_whenSeatDoesNotExist_shouldThrowNotFound() {

        ShowSeatRequest request = new ShowSeatRequest();
        request.setShowId(1L);
        request.setSeatId(10L);

        when(showRepository.findById(1L)).thenReturn(Optional.of(new Show()));

        when(seatRepository.findById(10L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> showSeatService.createShowSeat(request)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(showSeatRepository, never()).save(any(ShowSeat.class));
    }

}