package com.aeroconnect.model;

import java.time.LocalDateTime;

/**
 * FlightSeatInventory model — maps to the `flight_seat_inventory` table.
 * Tracks per-flight seat availability, temporary holds, and bookings.
 */
public class FlightSeatInventory {

    public enum AvailabilityStatus {
        AVAILABLE, OCCUPIED, HOLD
    }

    private Long                 id;
    private Long                 flightId;
    private Long                 seatId;
    private AvailabilityStatus   availabilityStatus;
    private LocalDateTime        holdExpiresAt;
    private Long                 bookedByUserId;
    private String               specialStatus;  // e.g., "BLOCKED", "MAINTENANCE"
    private LocalDateTime        createdAt;
    private LocalDateTime        updatedAt;

    public FlightSeatInventory() {}

    /**
     * Returns true if this seat is currently available for selection.
     */
    public boolean isAvailable() {
        return availabilityStatus == AvailabilityStatus.AVAILABLE;
    }

    /**
     * Returns true if this seat is on hold and the hold has not yet expired.
     */
    public boolean isHoldValid() {
        if (availabilityStatus != AvailabilityStatus.HOLD) return false;
        if (holdExpiresAt == null) return false;
        return holdExpiresAt.isAfter(LocalDateTime.now());
    }

    // ---- getters & setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFlightId() { return flightId; }
    public void setFlightId(Long flightId) { this.flightId = flightId; }

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }

    public AvailabilityStatus getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public LocalDateTime getHoldExpiresAt() { return holdExpiresAt; }
    public void setHoldExpiresAt(LocalDateTime holdExpiresAt) { this.holdExpiresAt = holdExpiresAt; }

    public Long getBookedByUserId() { return bookedByUserId; }
    public void setBookedByUserId(Long bookedByUserId) { this.bookedByUserId = bookedByUserId; }

    public String getSpecialStatus() { return specialStatus; }
    public void setSpecialStatus(String specialStatus) { this.specialStatus = specialStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
