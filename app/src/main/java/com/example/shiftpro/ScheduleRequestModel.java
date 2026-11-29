package com.example.shiftpro;

public class ScheduleRequestModel {
    private String id;
    private String employeeName;
    private String dayOfWeek;
    private String shiftTime;
    private String status; // "ממתין לאישור" (Pending) או "מאושר" (Approved)

    public ScheduleRequestModel() {
        // Default constructor required for Firebase
    }

    public ScheduleRequestModel(String id, String employeeName, String dayOfWeek, String shiftTime, String status) {
        this.id = id;
        this.employeeName = employeeName;
        this.dayOfWeek = dayOfWeek;
        this.shiftTime = shiftTime;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getShiftTime() { return shiftTime; }
    public void setShiftTime(String shiftTime) { this.shiftTime = shiftTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
