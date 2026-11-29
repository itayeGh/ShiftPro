package com.example.shiftpro;

public class SickDayModel {
    private String id;
    private String date;
    private String reason;
    private double compensation;

    public SickDayModel() {
        // Default constructor required for Firebase
    }

    public SickDayModel(String id, String date, String reason, double compensation) {
        this.id = id;
        this.date = date;
        this.reason = reason;
        this.compensation = compensation;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public double getCompensation() { return compensation; }
    public void setCompensation(double compensation) { this.compensation = compensation; }
}
