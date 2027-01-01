package com.aishwarya.seatbooking.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

//import jakarta.persistence.Version;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
    name = "show_seat",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"show_id", "seat_id"})
    }
)
public class ShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Show show;

    @ManyToOne
    private Seat seat;

    @Enumerated(EnumType.STRING)
    private SeatStatus status;

    // OPTIMISTIC LOCKING
    //@Version
    //private Long version;

    @ManyToOne
    @JoinColumn(name = "held_by_user_id")
    private AppUser heldBy;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    // Tracks whether the current hold has already been renewed
    @Column(name = "hold_renewed")
    private Boolean holdRenewed = false;
}