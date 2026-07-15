package com.smarthome.maintenance.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "appliances")
public class Appliance {
    public enum Status {
        ACTIVE,
        REPAIR_REQUIRED,
        UNDER_MAINTENANCE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String brand;

    @Column(name = "serial_number")
    private String serialNumber;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "warranty_expiry_date")
    private LocalDate warrantyExpiryDate;

    @Column(name = "last_service_date")
    private LocalDate lastServiceDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "homeowner_id", nullable = false)
    private Long homeownerId;

    public Appliance() {}

    public Appliance(String name, String type, String brand, String serialNumber, LocalDate purchaseDate, LocalDate warrantyExpiryDate, LocalDate lastServiceDate, Status status, Long homeownerId) {
        this.name = name;
        this.type = type;
        this.brand = brand;
        this.serialNumber = serialNumber;
        this.purchaseDate = purchaseDate;
        this.warrantyExpiryDate = warrantyExpiryDate;
        this.lastServiceDate = lastServiceDate;
        this.status = status;
        this.homeownerId = homeownerId;
    }

    // Constructor for legacy compatibility (if needed)
    public Appliance(String name, String type, String serialNumber, LocalDate purchaseDate, Integer warrantyMonths, Status status, Long homeownerId) {
        this.name = name;
        this.type = type;
        this.brand = "Unknown";
        this.serialNumber = serialNumber;
        this.purchaseDate = purchaseDate;
        this.warrantyExpiryDate = purchaseDate != null ? purchaseDate.plusMonths(warrantyMonths) : LocalDate.now().plusMonths(12);
        this.lastServiceDate = null;
        this.status = status;
        this.homeownerId = homeownerId;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public LocalDate getWarrantyExpiryDate() {
        return warrantyExpiryDate;
    }

    public void setWarrantyExpiryDate(LocalDate warrantyExpiryDate) {
        this.warrantyExpiryDate = warrantyExpiryDate;
    }

    public LocalDate getLastServiceDate() {
        return lastServiceDate;
    }

    public void setLastServiceDate(LocalDate lastServiceDate) {
        this.lastServiceDate = lastServiceDate;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Long getHomeownerId() {
        return homeownerId;
    }

    public void setHomeownerId(Long homeownerId) {
        this.homeownerId = homeownerId;
    }
}
