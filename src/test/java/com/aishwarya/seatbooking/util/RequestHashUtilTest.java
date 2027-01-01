package com.aishwarya.seatbooking.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import com.aishwarya.seatbooking.dto.BookingRequest;
import tools.jackson.databind.json.JsonMapper;

class RequestHashUtilTest {

    @Test
    void sameRequestShouldGenerateSameHash() {

        // First request
        BookingRequest request1 = new BookingRequest();
        request1.setShowId(1L);
        request1.setShowSeatIds(java.util.List.of(10L, 11L));

        // Second request: same data
        BookingRequest request2 = new BookingRequest();
        request2.setShowId(1L);
        request2.setShowSeatIds(java.util.List.of(10L, 11L));

        // Create JsonMapper
        JsonMapper jsonMapper = JsonMapper.builder().build();

        // Create our utility object
        RequestHashUtil requestHashUtil = new RequestHashUtil(jsonMapper);

        // Generate hashes
        String hash1 = requestHashUtil.generateHash(request1);
        String hash2 = requestHashUtil.generateHash(request2);

        // Compare hashes
        assertEquals(hash1, hash2);
    }

    @Test
    void differentRequestShouldGenerateDifferentHash() {

        BookingRequest request1 = new BookingRequest();
        request1.setShowId(1L);
        request1.setShowSeatIds(java.util.List.of(10L, 11L));

        BookingRequest request2 = new BookingRequest();
        request2.setShowId(1L);
        request2.setShowSeatIds(java.util.List.of(12L, 13L));

        JsonMapper jsonMapper = JsonMapper.builder().build();

        RequestHashUtil requestHashUtil = new RequestHashUtil(jsonMapper);

        String hash1 = requestHashUtil.generateHash(request1);
        String hash2 = requestHashUtil.generateHash(request2);

        Assertions.assertNotEquals(hash1, hash2);
    }

    @Test
    void differentSeatOrderShouldGenerateSameHash() {

        BookingRequest request1 = new BookingRequest();
        request1.setShowId(4L);
        request1.setShowSeatIds(java.util.List.of(19L, 20L));

        BookingRequest request2 = new BookingRequest();
        request2.setShowId(4L);
        request2.setShowSeatIds(java.util.List.of(20L, 19L));

        JsonMapper jsonMapper = JsonMapper.builder().build();

        RequestHashUtil requestHashUtil = new RequestHashUtil(jsonMapper);

        String hash1 = requestHashUtil.generateHash(request1);
        String hash2 = requestHashUtil.generateHash(request2);

        assertEquals(hash1, hash2);
    }
}