package com.aeroconnect.model.dto;

import java.math.BigDecimal;

/**
 * SeatInfo DTO — used for API responses and frontend seat map rendering.
 * Contains seat details + flight-specific availability status.
 */
public class SeatInfo {

    private Long        seatId;
    private String      seatNumber;
    private String      seatClass;          // ECONOMY, BUSINESS, FIRST
    private String      seatPosition;       // WINDOW, AISLE, MIDDLE
    private boolean     window;
    private boolean     aisle;
    private boolean     hasExtraLegroom;
    private String      reclineType;        // STANDARD, LIMITED, NONE
    private boolean     exitRow;
    private boolean     bulkhead;
    private BigDecimal  seatPriceAdjustment;
    private Integer     distanceFromWashroom;
    private Integer     distanceFromGalley;

    // Flight-specific status
    private String      availabilityStatus; // AVAILABLE, OCCUPIED, HOLD
    private String      holdExpiresAt;      // ISO-8601 timestamp or null
    private boolean     nearbyInfant;       // Privacy indicator: infant nearby?
    private boolean     nearbyPet;          // Privacy indicator: pet nearby?

    public SeatInfo() {}

    // ---- getters & setters ----

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    public String getSeatClass() { return seatClass; }
    public void setSeatClass(String seatClass) { this.seatClass = seatClass; }

    public String getSeatPosition() { return seatPosition; }
    public void setSeatPosition(String seatPosition) { this.seatPosition = seatPosition; }

    public boolean isWindow() { return window; }
    public void setWindow(boolean window) { this.window = window; }

    public boolean isAisle() { return aisle; }
    public void setAisle(boolean aisle) { this.aisle = aisle; }

    public boolean isHasExtraLegroom() { return hasExtraLegroom; }
    public void setHasExtraLegroom(boolean hasExtraLegroom) { this.hasExtraLegroom = hasExtraLegroom; }

    public String getReclineType() { return reclineType; }
    public void setReclineType(String reclineType) { this.reclineType = reclineType; }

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

    public String getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(String availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public String getHoldExpiresAt() { return holdExpiresAt; }
    public void setHoldExpiresAt(String holdExpiresAt) { this.holdExpiresAt = holdExpiresAt; }

    public boolean isNearbyInfant() { return nearbyInfant; }
    public void setNearbyInfant(boolean nearbyInfant) { this.nearbyInfant = nearbyInfant; }

    public boolean isNearbyPet() { return nearbyPet; }
    public void setNearbyPet(boolean nearbyPet) { this.nearbyPet = nearbyPet; }
}
