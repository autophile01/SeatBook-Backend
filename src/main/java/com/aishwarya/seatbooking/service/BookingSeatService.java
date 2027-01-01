package com.aishwarya.seatbooking.service;

import org.springframework.stereotype.Service;

import com.aishwarya.seatbooking.entity.BookingSeat;
import com.aishwarya.seatbooking.repository.BookingSeatRepository;

@Service
public class BookingSeatService {

    private final BookingSeatRepository bookingSeatRepository;

    public BookingSeatService(BookingSeatRepository bookingSeatRepository) {
        this.bookingSeatRepository = bookingSeatRepository;
    }

    public BookingSeat createBookingSeat(BookingSeat bookingSeat) {
        return bookingSeatRepository.save(bookingSeat);
    }
}