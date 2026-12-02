package com.aeroconnect.model;

import java.time.LocalDateTime;

/**
 * SeatPreference model — maps to the `seat_preferences` table.
 * Privacy-conscious tracking of passenger traveling with infants or pets.
 * This allows other passengers to be AWARE of nearby bookings without
 * revealing passenger identities or booking details.
 */
public class SeatPreference {

    private Long          id;
    private Long          bookingId;
    private boolean       hasInfant;   // Passenger traveling with infant
    private boolean       hasPet;      // Passenger traveling with in-cabin pet
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SeatPreference() {}

    public SeatPreference(Long bookingId, boolean hasInfant, boolean hasPet) {
        this.bookingId = bookingId;
        this.hasInfant = hasInfant;
        this.hasPet = hasPet;
    }

    // ---- getters & setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public boolean isHasInfant() { return hasInfant; }
    public void setHasInfant(boolean hasInfant) { this.hasInfant = hasInfant; }

    public boolean isHasPet() { return hasPet; }
    public void setHasPet(boolean hasPet) { this.hasPet = hasPet; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
