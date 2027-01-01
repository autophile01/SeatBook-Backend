package com.aishwarya.seatbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableScheduling
@SpringBootApplication
public class SeatbookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SeatbookingApplication.class, args);
    }

}
