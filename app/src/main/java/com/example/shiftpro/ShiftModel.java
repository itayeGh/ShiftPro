package com.example.shiftpro;

public class ShiftModel {
    private String id;
    private String date;
    private String startTime;
    private String endTime;
    private int breakMinutes;
    private double travelAmount;
    private double hourlyRate;
    private double overtimeMultiplier;
    private double totalHours;
    private double overtimeHours;
    private double totalPay;

    public ShiftModel() {
        // Default constructor required for Firebase
    }

    public ShiftModel(String id, String date, String startTime, String endTime, int breakMinutes, double travelAmount, double hourlyRate, double overtimeMultiplier, double totalHours, double overtimeHours, double totalPay) {
        this.id = id;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.breakMinutes = breakMinutes;
        this.travelAmount = travelAmount;
        this.hourlyRate = hourlyRate;
        this.overtimeMultiplier = overtimeMultiplier;
        this.totalHours = totalHours;
        this.overtimeHours = overtimeHours;
        this.totalPay = totalPay;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public int getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }

    public double getTravelAmount() { return travelAmount; }
    public void setTravelAmount(double travelAmount) { this.travelAmount = travelAmount; }

    public double getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(double hourlyRate) { this.hourlyRate = hourlyRate; }

    public double getOvertimeMultiplier() { return overtimeMultiplier; }
    public void setOvertimeMultiplier(double overtimeMultiplier) { this.overtimeMultiplier = overtimeMultiplier; }

    public double getTotalHours() { return totalHours; }
    public void setTotalHours(double totalHours) { this.totalHours = totalHours; }

    public double getOvertimeHours() { return overtimeHours; }
    public void setOvertimeHours(double overtimeHours) { this.overtimeHours = overtimeHours; }

    public double getTotalPay() { return totalPay; }
    public void setTotalPay(double totalPay) { this.totalPay = totalPay; }
}
