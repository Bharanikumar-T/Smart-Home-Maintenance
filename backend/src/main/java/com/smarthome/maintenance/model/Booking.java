package com.smarthome.maintenance.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {
    public enum Status {
        PENDING,
        ACCEPTED,
        IN_PROGRESS,
        COMPLETED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "appliance_id", nullable = false)
    private Long applianceId;

    @Column(name = "homeowner_id", nullable = false)
    private Long homeownerId;

    @Column(name = "technician_id")
    private Long technicianId;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "technician_type", nullable = false)
    private String technicianType;

    @Column(name = "preferred_date_time", nullable = false)
    private String preferredDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "location", length = 500)
    private String location;

    public Booking() {}

    public Booking(Long applianceId, Long homeownerId, String description, String technicianType, String preferredDateTime, Status status, LocalDate bookingDate, String location) {
        this.applianceId = applianceId;
        this.homeownerId = homeownerId;
        this.description = description;
        this.technicianType = technicianType;
        this.preferredDateTime = preferredDateTime;
        this.status = status;
        this.bookingDate = bookingDate;
        this.location = location;
    }

    public Booking(Long applianceId, Long homeownerId, String description, String technicianType, String preferredDateTime, Status status, LocalDate bookingDate) {
        this.applianceId = applianceId;
        this.homeownerId = homeownerId;
        this.description = description;
        this.technicianType = technicianType;
        this.preferredDateTime = preferredDateTime;
        this.status = status;
        this.bookingDate = bookingDate;
        this.location = "";
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplianceId() {
        return applianceId;
    }

    public void setApplianceId(Long applianceId) {
        this.applianceId = applianceId;
    }

    public Long getHomeownerId() {
        return homeownerId;
    }

    public void setHomeownerId(Long homeownerId) {
        this.homeownerId = homeownerId;
    }

    public Long getTechnicianId() {
        return technicianId;
    }

    public void setTechnicianId(Long technicianId) {
        this.technicianId = technicianId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTechnicianType() {
        return technicianType;
    }

    public void setTechnicianType(String technicianType) {
        this.technicianType = technicianType;
    }

    public String getPreferredDateTime() {
        return preferredDateTime;
    }

    public void setPreferredDateTime(String preferredDateTime) {
        this.preferredDateTime = preferredDateTime;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
