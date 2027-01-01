package com.aishwarya.seatbooking;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.entity.SeatStatus;
import com.aishwarya.seatbooking.entity.ShowSeat;

import com.aishwarya.seatbooking.repository.AppUserRepository;
import com.aishwarya.seatbooking.repository.ShowSeatRepository;

import com.aishwarya.seatbooking.service.SeatHoldService;

@ExtendWith(MockitoExtension.class)
class SeatHoldServiceTest {

    @Mock
    private ShowSeatRepository showSeatRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private SeatHoldService seatHoldService;

    private AppUser user;

    private ShowSeat showSeat;

    @BeforeEach
    void setUp() {

        user = mock(AppUser.class);

        showSeat = mock(ShowSeat.class);

        //when(user.getId()).thenReturn(8L);
        when(user.getId()).thenReturn(8L);

        when(appUserRepository.findByEmail("user@test.com"))
                .thenReturn(Optional.of(user));

        when(appUserRepository.findByIdForUpdate(anyLong()))
                .thenReturn(Optional.of(user));

        when(showSeatRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(showSeat));

    }

    @Test
    void shouldSuccessfullyHoldAvailableSeat() {

        when(showSeat.getStatus()).thenReturn(SeatStatus.AVAILABLE);

        when(showSeatRepository.countByHeldByAndStatusAndHoldExpiresAtAfter(
                eq(user), eq(SeatStatus.HELD), any(LocalDateTime.class)))
                .thenReturn(0L);

        when(showSeatRepository.save(showSeat)).thenReturn(showSeat);

        ShowSeat result = seatHoldService.holdSeat(1L, "user@test.com");

        assertNotNull(result);

        verify(showSeat).setStatus(SeatStatus.HELD);

        verify(showSeat).setHeldBy(user);

        verify(showSeat).setHoldExpiresAt(any(LocalDateTime.class));

        verify(showSeatRepository).save(showSeat);

        verify(appUserRepository).findByIdForUpdate(8L);

    }

    @Test
    void shouldRejectSeatHeldByAnotherUser() {

        AppUser anotherUser = mock(AppUser.class);

        when(anotherUser.getId()).thenReturn(9L);

        when(showSeat.getStatus()).thenReturn(SeatStatus.HELD);

        when(showSeat.getHoldExpiresAt())
                .thenReturn(LocalDateTime.now().plusMinutes(5));

        when(showSeat.getHeldBy()).thenReturn(anotherUser);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> seatHoldService.holdSeat(1L, "user@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(showSeatRepository, never()).save(any());

    }

    @Test
    void shouldAllowFirstRenewalOfOwnHold() {

        when(showSeat.getStatus()).thenReturn(SeatStatus.HELD);

        when(showSeat.getHoldExpiresAt())
                .thenReturn(LocalDateTime.now().plusMinutes(5));

        when(showSeat.getHeldBy()).thenReturn(user);

        when(showSeat.getHoldRenewed()).thenReturn(false);

        when(showSeatRepository.save(showSeat)).thenReturn(showSeat);

        ShowSeat result = seatHoldService.holdSeat(1L, "user@test.com");

        assertNotNull(result);

        verify(showSeat).setHoldRenewed(true);

        verify(showSeat).setHoldExpiresAt(any(LocalDateTime.class));

        verify(showSeatRepository).save(showSeat);

    }

    @Test
    void shouldRejectSecondRenewalOfOwnHold() {

        when(showSeat.getStatus()).thenReturn(SeatStatus.HELD);

        when(showSeat.getHoldExpiresAt())
                .thenReturn(LocalDateTime.now().plusMinutes(5));

        when(showSeat.getHeldBy()).thenReturn(user);

        when(showSeat.getHoldRenewed()).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> seatHoldService.holdSeat(1L, "user@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(showSeatRepository, never()).save(any());

    }

    @Test
    void shouldRejectAlreadyBookedSeat() {

        when(showSeat.getStatus()).thenReturn(SeatStatus.BOOKED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> seatHoldService.holdSeat(1L, "user@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(showSeatRepository, never()).save(any());

    }

}