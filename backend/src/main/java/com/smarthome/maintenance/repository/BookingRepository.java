package com.smarthome.maintenance.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.smarthome.maintenance.model.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByHomeownerId(Long homeownerId);
    List<Booking> findByTechnicianId(Long technicianId);
}
