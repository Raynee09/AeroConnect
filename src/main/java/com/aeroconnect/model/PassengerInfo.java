package com.aeroconnect.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * PassengerInfo — maps to the `passenger_details` table.
 * Holds per-passenger details collected after seat selection.
 * One record per passenger per booking, associated with a specific seat.
 */
public class PassengerInfo {

    public enum Gender { MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY }

    private Long          id;
    private Long          bookingId;
    private Long          seatId;
    private String        firstName;
    private String        lastName;
    private LocalDate     dateOfBirth;
    private Gender        gender;
    private String        passportNumber;
    private String        nationality;
    private int           passengerOrder;   // 1 = primary, 2+ = additional
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Transient / convenience — populated from joined queries
    private String        seatNumber;       // e.g. "12A"

    public PassengerInfo() {}

    public String getFullName() {
        return firstName + " " + lastName;
    }

    // ---- getters & setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public String getPassportNumber() { return passportNumber; }
    public void setPassportNumber(String passportNumber) { this.passportNumber = passportNumber; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public int getPassengerOrder() { return passengerOrder; }
    public void setPassengerOrder(int passengerOrder) { this.passengerOrder = passengerOrder; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
}
