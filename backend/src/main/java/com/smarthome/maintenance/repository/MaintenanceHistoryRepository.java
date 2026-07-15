package com.smarthome.maintenance.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.smarthome.maintenance.model.MaintenanceHistory;

public interface MaintenanceHistoryRepository extends JpaRepository<MaintenanceHistory, Long> {
    List<MaintenanceHistory> findByHomeownerId(Long homeownerId);
    List<MaintenanceHistory> findByTechnicianName(String technicianName);
}
