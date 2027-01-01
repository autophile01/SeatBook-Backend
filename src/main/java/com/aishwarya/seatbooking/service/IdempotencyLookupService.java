package com.aishwarya.seatbooking.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.aishwarya.seatbooking.entity.IdempotencyRecord;
import com.aishwarya.seatbooking.repository.IdempotencyRecordRepository;

@Service
public class IdempotencyLookupService {

    private final IdempotencyRecordRepository idempotencyRecordRepository;

    public IdempotencyLookupService(
            IdempotencyRecordRepository idempotencyRecordRepository) {

        this.idempotencyRecordRepository = idempotencyRecordRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IdempotencyRecord findByIdempotencyKey(String idempotencyKey) {

        return idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() ->
                        new RuntimeException("Idempotency record not found"));
    }
}
