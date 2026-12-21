package com.example.appointmentbooking.model;

import java.io.Serializable;

public class Appointment implements Serializable {
    public static final String STATUS_BOOKED = "BOOKED";
    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private int id;               // mã lịch (autoincrement trong SQLite)
    private String customerName;
    private String service;
    private String date;          // dd/MM/yyyy
    private String time;          // HH:mm
    private String status;

    public Appointment() {
        this.status = STATUS_BOOKED;
    }

    public Appointment(int id, String customerName, String service,
                       String date, String time, String status) {
        this.id = id;
        this.customerName = customerName;
        this.service = service;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    // Constructor khi tạo mới (chưa có id)
    public Appointment(String customerName, String service, String date, String time) {
        this(0, customerName, service, date, time, STATUS_BOOKED);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
