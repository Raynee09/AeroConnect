package com.aeroconnect.model.dto;

import java.math.BigDecimal;

/**
 * PriceBreakdown DTO — shows itemized pricing for seat selection.
 */
public class PriceBreakdown {

    private BigDecimal baseFare;           // Per passenger base price
    private BigDecimal seatUpgradeFees;    // Sum of selected seat upgrades
    private BigDecimal taxesAndFees;       // Optional taxes
    private BigDecimal totalPrice;         // baseFare + seatUpgradeFees + taxesAndFees

    public PriceBreakdown() {}

    public PriceBreakdown(BigDecimal baseFare, BigDecimal seatUpgradeFees) {
        this.baseFare = baseFare;
        this.seatUpgradeFees = seatUpgradeFees;
        this.taxesAndFees = BigDecimal.ZERO;
        this.totalPrice = baseFare.add(seatUpgradeFees);
    }

    // ---- getters & setters ----

    public BigDecimal getBaseFare() { return baseFare; }
    public void setBaseFare(BigDecimal baseFare) { this.baseFare = baseFare; }

    public BigDecimal getSeatUpgradeFees() { return seatUpgradeFees; }
    public void setSeatUpgradeFees(BigDecimal seatUpgradeFees) { this.seatUpgradeFees = seatUpgradeFees; }

    public BigDecimal getTaxesAndFees() { return taxesAndFees; }
    public void setTaxesAndFees(BigDecimal taxesAndFees) { this.taxesAndFees = taxesAndFees; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
}
