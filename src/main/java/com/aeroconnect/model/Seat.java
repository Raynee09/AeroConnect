package com.aeroconnect.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Seat model — maps to the `seats` table with extended metadata.
 */
public class Seat {

    public enum SeatClass {
        ECONOMY, BUSINESS, FIRST
    }

    public enum ReclineType {
        STANDARD, LIMITED, NONE
    }

    private Long          id;
    private Long          aircraftId;
    private String        seatNumber;      // e.g., "12A"
    private SeatClass     seatClass;
    private boolean       window;
    private boolean       aisle;
    private boolean       hasExtraLegroom;
    private ReclineType   reclineType;
    private boolean       exitRow;
    private boolean       bulkhead;
    private BigDecimal    seatPriceAdjustment;
    private Integer       distanceFromWashroom;  // in rows
    private Integer       distanceFromGalley;    // in rows
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Seat() {}

    /**
     * Returns the row number as an integer (e.g., "12A" → 12)
     */
    public int getRowNumber() {
        if (seatNumber == null || seatNumber.length() < 2) return -1;
        try {
            // Extract leading digits
            int i = 0;
            while (i < seatNumber.length() && Character.isDigit(seatNumber.charAt(i))) {
                i++;
            }
            return Integer.parseInt(seatNumber.substring(0, i));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Returns the seat letter (e.g., "12A" → "A")
     */
    public String getSeatLetter() {
        if (seatNumber == null || seatNumber.length() < 2) return "";
        return seatNumber.substring(seatNumber.length() - 1);
    }

    /**
     * Determines seat position: window, aisle, or middle
     */
    public String getSeatPosition() {
        if (window) return "WINDOW";
        if (aisle) return "AISLE";
        return "MIDDLE";
    }

    // ---- getters & setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAircraftId() { return aircraftId; }
    public void setAircraftId(Long aircraftId) { this.aircraftId = aircraftId; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    public SeatClass getSeatClass() { return seatClass; }
    public void setSeatClass(SeatClass seatClass) { this.seatClass = seatClass; }

    public boolean isWindow() { return window; }
    public void setWindow(boolean window) { this.window = window; }

    public boolean isAisle() { return aisle; }
    public void setAisle(boolean aisle) { this.aisle = aisle; }

    public boolean hasExtraLegroom() { return hasExtraLegroom; }
    public void setHasExtraLegroom(boolean hasExtraLegroom) { this.hasExtraLegroom = hasExtraLegroom; }

    public ReclineType getReclineType() { return reclineType; }
    public void setReclineType(ReclineType reclineType) { this.reclineType = reclineType; }

    public boolean isExitRow() { return exitRow; }
    public void setExitRow(boolean exitRow) { this.exitRow = exitRow; }

    public boolean isBulkhead() { return bulkhead; }
    public void setBulkhead(boolean bulkhead) { this.bulkhead = bulkhead; }

    public BigDecimal getSeatPriceAdjustment() { return seatPriceAdjustment; }
    public void setSeatPriceAdjustment(BigDecimal seatPriceAdjustment) { this.seatPriceAdjustment = seatPriceAdjustment; }

    public Integer getDistanceFromWashroom() { return distanceFromWashroom; }
    public void setDistanceFromWashroom(Integer distanceFromWashroom) { this.distanceFromWashroom = distanceFromWashroom; }

    public Integer getDistanceFromGalley() { return distanceFromGalley; }
    public void setDistanceFromGalley(Integer distanceFromGalley) { this.distanceFromGalley = distanceFromGalley; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
