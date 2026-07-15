package com.smarthome.maintenance.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smarthome.maintenance.model.Appliance;
import com.smarthome.maintenance.model.Booking;
import com.smarthome.maintenance.model.User;
import com.smarthome.maintenance.repository.ApplianceRepository;
import com.smarthome.maintenance.repository.BookingRepository;
import com.smarthome.maintenance.repository.UserRepository;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final ApplianceRepository applianceRepository;
    private final BookingRepository bookingRepository;

    public AdminController(UserRepository userRepository, ApplianceRepository applianceRepository,
                           BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.applianceRepository = applianceRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @GetMapping("/technicians")
    public ResponseEntity<?> getTechnicians() {
        return ResponseEntity.ok(userRepository.findByRole(User.Role.TECHNICIAN));
    }

    @PostMapping("/technicians")
    public ResponseEntity<?> createTechnician(@RequestBody User user) {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Username already exists");
        }
        user.setRole(User.Role.TECHNICIAN);
        User saved = userRepository.save(user);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/bookings")
    public ResponseEntity<?> getAllBookings() {
        List<Booking> bookings = bookingRepository.findAll();
        List<Map<String, Object>> response = new ArrayList<>();

        for (Booking booking : bookings) {
            Map<String, Object> bookingMap = new HashMap<>();
            bookingMap.put("id", booking.getId());
            bookingMap.put("applianceId", booking.getApplianceId());
            bookingMap.put("technicianId", booking.getTechnicianId());
            bookingMap.put("description", booking.getDescription());
            bookingMap.put("technicianType", booking.getTechnicianType());
            bookingMap.put("preferredDateTime", booking.getPreferredDateTime());
            bookingMap.put("status", booking.getStatus().name());
            bookingMap.put("bookingDate", booking.getBookingDate());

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

            if (booking.getTechnicianId() != null) {
                Optional<User> techOpt = userRepository.findById(booking.getTechnicianId());
                bookingMap.put("technicianName", techOpt.isPresent() ? techOpt.get().getUsername() : "Unknown");
            } else {
                bookingMap.put("technicianName", "Unassigned");
            }

            response.add(bookingMap);
        }

        return ResponseEntity.ok(response);
    }

    @PutMapping("/bookings/{id}/assign")
    public ResponseEntity<?> assignBooking(@PathVariable Long id, @RequestBody Map<String, Long> assignment) {
        Long technicianId = assignment.get("technicianId");

        Optional<Booking> bookingOpt = bookingRepository.findById(id);
        if (bookingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Booking not found");
        }

        Optional<User> techOpt = userRepository.findById(technicianId);
        if (techOpt.isEmpty() || techOpt.get().getRole() != User.Role.TECHNICIAN) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid Technician ID");
        }

        Booking booking = bookingOpt.get();
        booking.setTechnicianId(technicianId);
        if (booking.getStatus() == Booking.Status.PENDING) {
            booking.setStatus(Booking.Status.ACCEPTED);
        }
        Booking saved = bookingRepository.save(booking);

        // Update appliance status to UNDER_MAINTENANCE
        Optional<Appliance> appOpt = applianceRepository.findById(booking.getApplianceId());
        if (appOpt.isPresent()) {
            Appliance appliance = appOpt.get();
            appliance.setStatus(Appliance.Status.UNDER_MAINTENANCE);
            applianceRepository.save(appliance);
        }

        return ResponseEntity.ok(saved);
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        long totalUsers = userRepository.count();
        long totalTechnicians = userRepository.findByRole(User.Role.TECHNICIAN).size();
        long totalAppliances = applianceRepository.count();
        long totalBookings = bookingRepository.count();
        
        long pendingBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus() == Booking.Status.PENDING).count();
        long activeBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED || b.getStatus() == Booking.Status.IN_PROGRESS).count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", totalUsers);
        stats.put("totalTechnicians", totalTechnicians);
        stats.put("totalAppliances", totalAppliances);
        stats.put("totalBookings", totalBookings);
        stats.put("pendingComplaints", pendingBookings); // Keep key same as frontend expectation if possible, or we will update frontend
        stats.put("activeJobs", activeBookings);          // Keep key same as frontend expectation, or we will update frontend

        return ResponseEntity.ok(stats);
    }
}
