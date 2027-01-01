package com.aishwarya.seatbooking;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import com.aishwarya.seatbooking.repository.ShowSeatRepository;
import com.aishwarya.seatbooking.service.SeatHoldScheduler;

@ExtendWith(MockitoExtension.class)
class SeatHoldSchedulerTest {

    @Mock
    private ShowSeatRepository showSeatRepository;

    @InjectMocks
    private SeatHoldScheduler seatHoldScheduler;

    @Test
    void shouldReleaseExpiredHolds() {

        when(showSeatRepository.releaseExpiredHolds(any(LocalDateTime.class)))
                .thenReturn(2);

        seatHoldScheduler.releaseExpiredHolds();

        ArgumentCaptor<LocalDateTime> captor =
                ArgumentCaptor.forClass(LocalDateTime.class);

        verify(showSeatRepository).releaseExpiredHolds(captor.capture());

        assertNotNull(captor.getValue());
    }
}