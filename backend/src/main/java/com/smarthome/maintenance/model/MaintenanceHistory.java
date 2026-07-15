package com.smarthome.maintenance.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_history")
public class MaintenanceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "appliance_id", nullable = false)
    private Long applianceId;

    @Column(name = "appliance_name", nullable = false)
    private String applianceName;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "technician_name", nullable = false)
    private String technicianName;

    @Column(name = "repair_cost", nullable = false)
    private Double repairCost;

    @Column(name = "service_remarks", nullable = false, length = 1000)
    private String serviceRemarks;

    @Column(name = "homeowner_id", nullable = false)
    private Long homeownerId;

    public MaintenanceHistory() {}

    public MaintenanceHistory(Long applianceId, String applianceName, LocalDate serviceDate, String technicianName, Double repairCost, String serviceRemarks, Long homeownerId) {
        this.applianceId = applianceId;
        this.applianceName = applianceName;
        this.serviceDate = serviceDate;
        this.technicianName = technicianName;
        this.repairCost = repairCost;
        this.serviceRemarks = serviceRemarks;
        this.homeownerId = homeownerId;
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

    public String getApplianceName() {
        return applianceName;
    }

    public void setApplianceName(String applianceName) {
        this.applianceName = applianceName;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public void setTechnicianName(String technicianName) {
        this.technicianName = technicianName;
    }

    public Double getRepairCost() {
        return repairCost;
    }

    public void setRepairCost(Double repairCost) {
        this.repairCost = repairCost;
    }

    public String getServiceRemarks() {
        return serviceRemarks;
    }

    public void setServiceRemarks(String serviceRemarks) {
        this.serviceRemarks = serviceRemarks;
    }

    public Long getHomeownerId() {
        return homeownerId;
    }

    public void setHomeownerId(Long homeownerId) {
        this.homeownerId = homeownerId;
    }
}
