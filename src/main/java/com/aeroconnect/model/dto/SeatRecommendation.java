package com.aeroconnect.model.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * SeatRecommendation DTO — returned by recommendation engine.
 * Contains seat info + scoring details for display.
 */
public class SeatRecommendation {

    private Long        seatId;
    private String      seatNumber;
    private int         score;              // 0-100
    private List<String> reasons;           // Why recommended: ["Window", "Extra legroom", "Away from washroom"]
    private SeatInfo    seatInfo;           // Full seat details

    public SeatRecommendation() {
        this.reasons = new ArrayList<>();
    }

    public SeatRecommendation(Long seatId, String seatNumber, int score, SeatInfo seatInfo) {
        this();
        this.seatId = seatId;
        this.seatNumber = seatNumber;
        this.score = score;
        this.seatInfo = seatInfo;
    }

    // ---- getters & setters ----

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public List<String> getReasons() { return reasons; }
    public void setReasons(List<String> reasons) { this.reasons = reasons; }

    public void addReason(String reason) {
        if (this.reasons == null) this.reasons = new ArrayList<>();
        this.reasons.add(reason);
    }

    public SeatInfo getSeatInfo() { return seatInfo; }
    public void setSeatInfo(SeatInfo seatInfo) { this.seatInfo = seatInfo; }

    /**
     * Returns a human-readable summary of recommendations.
     * e.g., "Window seat, extra legroom, away from washroom"
     */
    public String getReasonsSummary() {
        return String.join(", ", reasons);
    }
}
