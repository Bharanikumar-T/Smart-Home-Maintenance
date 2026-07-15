package com.smarthome.maintenance.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smarthome.maintenance.model.Activity;
import com.smarthome.maintenance.model.Appliance;
import com.smarthome.maintenance.model.Booking;
import com.smarthome.maintenance.model.MaintenanceHistory;
import com.smarthome.maintenance.model.User;
import com.smarthome.maintenance.repository.ActivityRepository;
import com.smarthome.maintenance.repository.ApplianceRepository;
import com.smarthome.maintenance.repository.BookingRepository;
import com.smarthome.maintenance.repository.MaintenanceHistoryRepository;
import com.smarthome.maintenance.repository.UserRepository;

@RestController
@RequestMapping("/api/technician")
public class TechnicianController {

    private final BookingRepository bookingRepository;
    private final ApplianceRepository applianceRepository;
    private final MaintenanceHistoryRepository maintenanceHistoryRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;

    public TechnicianController(BookingRepository bookingRepository, ApplianceRepository applianceRepository,
                                MaintenanceHistoryRepository maintenanceHistoryRepository, UserRepository userRepository,
                                ActivityRepository activityRepository) {
        this.bookingRepository = bookingRepository;
        this.applianceRepository = applianceRepository;
        this.maintenanceHistoryRepository = maintenanceHistoryRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }

    @GetMapping("/bookings")
    public ResponseEntity<?> getAssignedBookings(@RequestAttribute("userId") Long technicianId) {
        List<Booking> bookings = bookingRepository.findByTechnicianId(technicianId);
        List<Map<String, Object>> response = new ArrayList<>();

        for (Booking booking : bookings) {
            Map<String, Object> bookingMap = new HashMap<>();
            bookingMap.put("id", booking.getId());
            bookingMap.put("applianceId", booking.getApplianceId());
            bookingMap.put("description", booking.getDescription());
            bookingMap.put("technicianType", booking.getTechnicianType());
            bookingMap.put("preferredDateTime", booking.getPreferredDateTime());
            bookingMap.put("status", booking.getStatus().name());
            bookingMap.put("bookingDate", booking.getBookingDate());
            bookingMap.put("location", booking.getLocation());

            Optional<Appliance> applianceOpt = applianceRepository.findById(booking.getApplianceId());
            if (applianceOpt.isPresent()) {
                Appliance app = applianceOpt.get();
                bookingMap.put("applianceName", app.getName());
                bookingMap.put("applianceType", app.getType());
                bookingMap.put("applianceBrand", app.getBrand());
                bookingMap.put("serialNumber", app.getSerialNumber());
                
                Optional<User> ownerOpt = userRepository.findById(app.getHomeownerId());
                bookingMap.put("homeownerName", ownerOpt.isPresent() ? ownerOpt.get().getUsername() : "Unknown");
            } else {
                bookingMap.put("applianceName", "Unknown Appliance");
                bookingMap.put("applianceType", "Unknown");
                bookingMap.put("applianceBrand", "Unknown");
                bookingMap.put("serialNumber", "N/A");
                bookingMap.put("homeownerName", "Unknown");
            }
            response.add(bookingMap);
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/bookings/available")
    public ResponseEntity<?> getAvailableBookings(@RequestAttribute("userId") Long technicianId) {
        List<Booking> bookings = bookingRepository.findAll().stream()
                .filter(b -> b.getTechnicianId() == null && b.getStatus() == Booking.Status.PENDING)
                .toList();
        List<Map<String, Object>> response = new ArrayList<>();

        for (Booking booking : bookings) {
            Map<String, Object> bookingMap = new HashMap<>();
            bookingMap.put("id", booking.getId());
            bookingMap.put("applianceId", booking.getApplianceId());
            bookingMap.put("description", booking.getDescription());
            bookingMap.put("technicianType", booking.getTechnicianType());
            bookingMap.put("preferredDateTime", booking.getPreferredDateTime());
            bookingMap.put("status", booking.getStatus().name());
            bookingMap.put("bookingDate", booking.getBookingDate());
            bookingMap.put("location", booking.getLocation());

            Optional<Appliance> applianceOpt = applianceRepository.findById(booking.getApplianceId());
            if (applianceOpt.isPresent()) {
                Appliance app = applianceOpt.get();
                bookingMap.put("applianceName", app.getName());
                bookingMap.put("applianceType", app.getType());
                bookingMap.put("applianceBrand", app.getBrand());
                bookingMap.put("serialNumber", app.getSerialNumber());
                
                Optional<User> ownerOpt = userRepository.findById(app.getHomeownerId());
                bookingMap.put("homeownerName", ownerOpt.isPresent() ? ownerOpt.get().getUsername() : "Unknown");
            } else {
                bookingMap.put("applianceName", "Unknown Appliance");
                bookingMap.put("applianceType", "Unknown");
                bookingMap.put("applianceBrand", "Unknown");
                bookingMap.put("serialNumber", "N/A");
                bookingMap.put("homeownerName", "Unknown");
            }
            response.add(bookingMap);
        }

        return ResponseEntity.ok(response);
    }

    @PutMapping("/bookings/{id}/accept")
    public ResponseEntity<?> acceptBooking(
            @RequestAttribute("userId") Long technicianId,
            @PathVariable Long id) {
        Optional<Booking> bookingOpt = bookingRepository.findById(id);
        if (bookingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Booking not found");
        }
        Booking booking = bookingOpt.get();
        if (booking.getTechnicianId() != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Booking is already assigned to a technician");
        }
        
        Optional<User> techOpt = userRepository.findById(technicianId);
        String techName = techOpt.isPresent() ? techOpt.get().getUsername() : "Technician";

        booking.setTechnicianId(technicianId);
        booking.setStatus(Booking.Status.ACCEPTED);
        Booking saved = bookingRepository.save(booking);

        // Retrieve appliance name for activity log
        Optional<Appliance> applianceOpt = applianceRepository.findById(booking.getApplianceId());
        String applianceName = applianceOpt.isPresent() ? applianceOpt.get().getName() : "Appliance";

        // Log activities for homeowner and technician
        Activity actHome = new Activity(booking.getHomeownerId(), "Service booking for '" + applianceName + "' accepted by technician '" + techName + "'.", LocalDateTime.now());
        Activity actTech = new Activity(technicianId, "Accepted service task for '" + applianceName + "' (Homeowner: " + booking.getHomeownerId() + ").", LocalDateTime.now());
        activityRepository.save(actHome);
        activityRepository.save(actTech);

        return ResponseEntity.ok(saved);
    }

    @PutMapping("/bookings/{id}/status")
    public ResponseEntity<?> updateBookingStatus(
            @RequestAttribute("userId") Long technicianId,
            @PathVariable Long id,
            @RequestBody Map<String, Object> updateData) {

        Optional<Booking> bookingOpt = bookingRepository.findById(id);
        if (bookingOpt.isEmpty() || !bookingOpt.get().getTechnicianId().equals(technicianId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Booking not found or unauthorized");
        }

        Booking booking = bookingOpt.get();
        String statusStr = updateData.get("status").toString();

        Booking.Status newStatus;
        try {
            newStatus = Booking.Status.valueOf(statusStr);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid booking status");
        }

        Optional<Appliance> applianceOpt = applianceRepository.findById(booking.getApplianceId());
        String applianceName = applianceOpt.isPresent() ? applianceOpt.get().getName() : "Appliance";

        Optional<User> techOpt = userRepository.findById(technicianId);
        String technicianName = techOpt.isPresent() ? techOpt.get().getUsername() : "Technician";

        if (newStatus == Booking.Status.COMPLETED) {
            Double repairCost = Double.valueOf(updateData.getOrDefault("repairCost", "0.0").toString());
            String serviceRemarks = updateData.getOrDefault("serviceRemarks", "No remarks").toString();

            if (applianceOpt.isPresent()) {
                Appliance appliance = applianceOpt.get();
                appliance.setStatus(Appliance.Status.ACTIVE);
                appliance.setLastServiceDate(LocalDate.now());
                applianceRepository.save(appliance);
            }

            // Create Maintenance History record
            MaintenanceHistory history = new MaintenanceHistory(
                    booking.getApplianceId(),
                    applianceName,
                    LocalDate.now(),
                    technicianName,
                    repairCost,
                    serviceRemarks,
                    booking.getHomeownerId()
            );
            maintenanceHistoryRepository.save(history);

            // Log activities
            Activity actHome = new Activity(booking.getHomeownerId(), "Service completed for '" + applianceName + "' by " + technicianName + " (Cost: ₹" + repairCost + "). Remarks: " + serviceRemarks, LocalDateTime.now());
            Activity actTech = new Activity(technicianId, "Service completed and resolved for '" + applianceName + "' (Cost: ₹" + repairCost + ").", LocalDateTime.now());
            activityRepository.save(actHome);
            activityRepository.save(actTech);

            // Delete active booking to clear tracking list
            bookingRepository.delete(booking);
            return ResponseEntity.ok(Map.of("message", "Service resolved and logged successfully"));

        } else if (newStatus == Booking.Status.IN_PROGRESS) {
            booking.setStatus(Booking.Status.IN_PROGRESS);
            if (applianceOpt.isPresent()) {
                Appliance appliance = applianceOpt.get();
                appliance.setStatus(Appliance.Status.UNDER_MAINTENANCE);
                applianceRepository.save(appliance);
            }
            Booking saved = bookingRepository.save(booking);

            // Log activities
            Activity actHome = new Activity(booking.getHomeownerId(), "Service for '" + applianceName + "' started by " + technicianName + ".", LocalDateTime.now());
            Activity actTech = new Activity(technicianId, "Started service on '" + applianceName + "'.", LocalDateTime.now());
            activityRepository.save(actHome);
            activityRepository.save(actTech);

            return ResponseEntity.ok(saved);
        }

        booking.setStatus(newStatus);
        Booking saved = bookingRepository.save(booking);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/history")
    public ResponseEntity<?> getTechnicianHistory(
            @RequestAttribute("username") String username) {
        List<MaintenanceHistory> histories = maintenanceHistoryRepository.findByTechnicianName(username);
        List<Map<String, Object>> response = new ArrayList<>();
        for (MaintenanceHistory h : histories) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", h.getId());
            map.put("applianceId", h.getApplianceId());
            map.put("applianceName", h.getApplianceName());
            map.put("serviceDate", h.getServiceDate());
            map.put("technicianName", h.getTechnicianName());
            map.put("repairCost", h.getRepairCost());
            map.put("serviceRemarks", h.getServiceRemarks());
            map.put("homeownerId", h.getHomeownerId());

            Long homeownerId = h.getHomeownerId();
            Optional<User> ownerOpt = userRepository.findById(homeownerId);
            map.put("homeownerName", ownerOpt.isPresent() ? ownerOpt.get().getUsername() : "Unknown");

            Long applianceId = h.getApplianceId();
            Optional<Appliance> appOpt = applianceRepository.findById(applianceId);
            map.put("applianceType", appOpt.isPresent() ? appOpt.get().getType() : "Unknown");
            map.put("applianceBrand", appOpt.isPresent() ? appOpt.get().getBrand() : "Unknown");

            response.add(map);
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/dashboard-stats")
    @SuppressWarnings("null")
    public ResponseEntity<?> getDashboardStats(
            @RequestAttribute("userId") Long technicianId,
            @RequestAttribute("username") String username) {

        // Available bookings (unassigned & pending)
        long availableCount = bookingRepository.findAll().stream()
                .filter(b -> b.getTechnicianId() == null && b.getStatus() == Booking.Status.PENDING)
                .count();

        // My active bookings
        List<Booking> myBookings = bookingRepository.findByTechnicianId(technicianId);
        long activeCount = myBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED || b.getStatus() == Booking.Status.IN_PROGRESS)
                .count();
        long acceptedCount = myBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED)
                .count();
        long inProgressCount = myBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.IN_PROGRESS)
                .count();

        // Completed history
        List<MaintenanceHistory> histories = maintenanceHistoryRepository.findByTechnicianName(username);
        long completedCount = histories.size();

        // Total earnings
        double totalEarnings = histories.stream()
                .mapToDouble(MaintenanceHistory::getRepairCost)
                .sum();

        // Average repair cost
        double avgRepairCost = completedCount > 0 ? totalEarnings / completedCount : 0.0;

        // This month's earnings
        double monthlyEarnings = histories.stream()
                .filter(h -> h.getServiceDate().getMonth() == LocalDate.now().getMonth()
                        && h.getServiceDate().getYear() == LocalDate.now().getYear())
                .mapToDouble(MaintenanceHistory::getRepairCost)
                .sum();

        // This month's completed jobs
        long monthlyJobs = histories.stream()
                .filter(h -> h.getServiceDate().getMonth() == LocalDate.now().getMonth()
                        && h.getServiceDate().getYear() == LocalDate.now().getYear())
                .count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("availableJobs", availableCount);
        stats.put("activeJobs", activeCount);
        stats.put("acceptedJobs", acceptedCount);
        stats.put("inProgressJobs", inProgressCount);
        stats.put("completedJobs", completedCount);
        stats.put("totalEarnings", totalEarnings);
        stats.put("avgRepairCost", Math.round(avgRepairCost * 100.0) / 100.0);
        stats.put("monthlyEarnings", monthlyEarnings);
        stats.put("monthlyJobs", monthlyJobs);

        return ResponseEntity.ok(stats);
    }
}
