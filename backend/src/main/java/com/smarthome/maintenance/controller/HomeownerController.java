package com.smarthome.maintenance.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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
@RequestMapping("/api/homeowner")
public class HomeownerController {

    private final ApplianceRepository applianceRepository;
    private final BookingRepository bookingRepository;
    private final MaintenanceHistoryRepository maintenanceHistoryRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;

    public HomeownerController(ApplianceRepository applianceRepository, BookingRepository bookingRepository,
                               MaintenanceHistoryRepository maintenanceHistoryRepository, UserRepository userRepository,
                               ActivityRepository activityRepository) {
        this.applianceRepository = applianceRepository;
        this.bookingRepository = bookingRepository;
        this.maintenanceHistoryRepository = maintenanceHistoryRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }

    @GetMapping("/appliances")
    public ResponseEntity<?> getAppliances(@RequestAttribute("userId") Long userId) {
        return ResponseEntity.ok(applianceRepository.findByHomeownerId(userId));
    }

    @PostMapping("/appliances")
    public ResponseEntity<?> addAppliance(@RequestAttribute("userId") Long userId, @RequestBody Appliance appliance) {
        appliance.setHomeownerId(userId);
        if (appliance.getStatus() == null) {
            appliance.setStatus(Appliance.Status.ACTIVE);
        }
        if (appliance.getPurchaseDate() == null) {
            appliance.setPurchaseDate(LocalDate.now());
        }
        if (appliance.getWarrantyExpiryDate() == null) {
            appliance.setWarrantyExpiryDate(appliance.getPurchaseDate().plusMonths(12));
        }
        Appliance saved = applianceRepository.save(appliance);

        // Log Activity
        Activity activity = new Activity(userId, "Appliance '" + saved.getName() + "' (" + saved.getBrand() + ") registered.", LocalDateTime.now());
        activityRepository.save(activity);

        return ResponseEntity.ok(saved);
    }

    @GetMapping("/bookings")
    public ResponseEntity<?> getBookings(@RequestAttribute("userId") Long userId) {
        List<Booking> bookings = bookingRepository.findByHomeownerId(userId);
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

            Optional<Appliance> appOpt = applianceRepository.findById(booking.getApplianceId());
            bookingMap.put("applianceName", appOpt.isPresent() ? appOpt.get().getName() : "Unknown Appliance");
            bookingMap.put("applianceType", appOpt.isPresent() ? appOpt.get().getType() : "Unknown");
            response.add(bookingMap);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bookings")
    public ResponseEntity<?> createBooking(@RequestAttribute("userId") Long userId, @RequestBody Map<String, Object> bookingData) {
        Long applianceId = Long.valueOf(bookingData.get("applianceId").toString());
        String description = bookingData.get("description").toString();
        String technicianType = bookingData.get("technicianType").toString();
        String preferredDateTime = bookingData.get("preferredDateTime").toString();
        String location = bookingData.containsKey("location") && bookingData.get("location") != null ? bookingData.get("location").toString() : "";

        Optional<Appliance> applianceOpt = applianceRepository.findById(applianceId);
        if (applianceOpt.isEmpty() || !applianceOpt.get().getHomeownerId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Appliance not found or unauthorized");
        }

        Appliance appliance = applianceOpt.get();
        appliance.setStatus(Appliance.Status.REPAIR_REQUIRED);
        applianceRepository.save(appliance);

        Booking booking = new Booking(
                applianceId,
                userId,
                description,
                technicianType,
                preferredDateTime,
                Booking.Status.PENDING,
                LocalDate.now(),
                location
        );

        booking.setTechnicianId(null); // Unassigned, waiting for technician to accept
        Booking savedBooking = bookingRepository.save(booking);

        // Log Activity
        Activity activity = new Activity(userId, "Service booking requested for '" + appliance.getName() + "' (Category: " + technicianType + ").", LocalDateTime.now());
        activityRepository.save(activity);

        return ResponseEntity.ok(savedBooking);
    }

    @PutMapping("/bookings/{id}/complete")
    public ResponseEntity<?> completeBooking(
            @RequestAttribute("userId") Long userId,
            @PathVariable("id") Long bookingId,
            @RequestBody Map<String, Object> completionData) {
        
        Optional<Booking> bookingOpt = bookingRepository.findById(bookingId);
        if (bookingOpt.isEmpty() || !bookingOpt.get().getHomeownerId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Booking not found or unauthorized");
        }

        Booking booking = bookingOpt.get();
        String serviceRemarks = completionData.get("serviceRemarks").toString();
        Double repairCost = Double.valueOf(completionData.get("repairCost").toString());

        // Get appliance details
        Optional<Appliance> applianceOpt = applianceRepository.findById(booking.getApplianceId());
        String applianceName = "Unknown Appliance";
        if (applianceOpt.isPresent()) {
            Appliance appliance = applianceOpt.get();
            appliance.setStatus(Appliance.Status.ACTIVE);
            appliance.setLastServiceDate(LocalDate.now());
            applianceRepository.save(appliance);
            applianceName = appliance.getName();
        }

        // Get technician name
        String techName = "Technician";
        if (booking.getTechnicianId() != null) {
            Optional<User> techOpt = userRepository.findById(booking.getTechnicianId());
            if (techOpt.isPresent()) {
                techName = techOpt.get().getUsername();
            }
        }

        // Save to Maintenance History
        MaintenanceHistory history = new MaintenanceHistory(
                booking.getApplianceId(),
                applianceName,
                LocalDate.now(),
                techName,
                repairCost,
                serviceRemarks,
                userId
        );
        maintenanceHistoryRepository.save(history);

        // Delete active booking
        bookingRepository.delete(booking);

        // Log Activity
        Activity activity = new Activity(userId, "Service completed for '" + applianceName + "' (Cost: ₹" + repairCost + "). Remarks: " + serviceRemarks, LocalDateTime.now());
        activityRepository.save(activity);

        return ResponseEntity.ok(Map.of("message", "Service completed and logged successfully"));
    }

    @GetMapping("/history")
    public ResponseEntity<?> getHistory(@RequestAttribute("userId") Long userId) {
        List<MaintenanceHistory> history = maintenanceHistoryRepository.findByHomeownerId(userId);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/activities")
    public ResponseEntity<?> getActivities(@RequestAttribute("userId") Long userId) {
        List<Activity> list = activityRepository.findByUserIdOrderByTimestampDesc(userId);
        if (list.size() > 5) {
            list = list.subList(0, 5);
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/reminders")
    public ResponseEntity<?> getReminders(@RequestAttribute("userId") Long userId) {
        List<Appliance> appliances = applianceRepository.findByHomeownerId(userId);
        List<Booking> bookings = bookingRepository.findByHomeownerId(userId);
        List<String> reminders = new ArrayList<>();

        LocalDate today = LocalDate.now();

        for (Appliance app : appliances) {
            // 1. Warranty reminders
            if (app.getWarrantyExpiryDate() != null) {
                long daysToExpiry = ChronoUnit.DAYS.between(today, app.getWarrantyExpiryDate());
                if (daysToExpiry > 0 && daysToExpiry <= 30) {
                    reminders.add("Warranty for " + app.getName() + " (" + app.getBrand() + ") is expiring in " + daysToExpiry + " days (" + app.getWarrantyExpiryDate() + ").");
                } else if (daysToExpiry <= 0) {
                    reminders.add("Warranty for " + app.getName() + " (" + app.getBrand() + ") expired on " + app.getWarrantyExpiryDate() + ".");
                }
            }

            // 2. Upcoming servicing reminders
            LocalDate referenceDate = app.getLastServiceDate() != null ? app.getLastServiceDate() : app.getPurchaseDate();
            if (referenceDate != null) {
                long daysSince = ChronoUnit.DAYS.between(referenceDate, today);
                String typeLower = app.getType().toLowerCase();

                if (typeLower.contains("air conditioner") || typeLower.contains("ac")) {
                    if (daysSince >= 173) {
                        reminders.add("AC service due in 7 days (Last serviced/purchased: " + referenceDate + ").");
                    }
                } else if (typeLower.contains("water purifier")) {
                    if (daysSince >= 150) {
                        reminders.add("Water purifier filter replacement due (Last serviced/purchased: " + referenceDate + ").");
                    }
                } else if (typeLower.contains("refrigerator") || typeLower.contains("fridge")) {
                    if (daysSince >= 350) {
                        reminders.add("Refrigerator maintenance due next week (Last serviced/purchased: " + referenceDate + ").");
                    }
                } else {
                    if (daysSince >= 350) {
                        reminders.add("Upcoming maintenance due for " + app.getName() + " (" + app.getType() + ").");
                    }
                }
            }
        }

        // 3. Technician visit reminders
        for (Booking booking : bookings) {
            if (booking.getStatus() == Booking.Status.ACCEPTED) {
                Optional<Appliance> appOpt = applianceRepository.findById(booking.getApplianceId());
                String appName = appOpt.isPresent() ? appOpt.get().getName() : "Appliance";
                reminders.add("Technician visit for " + appName + " is scheduled for " + booking.getPreferredDateTime() + ".");
            }
        }

        // 4. Recently completed services notifications (within last 7 days)
        List<MaintenanceHistory> histories = maintenanceHistoryRepository.findByHomeownerId(userId);
        for (MaintenanceHistory hist : histories) {
            if (hist.getServiceDate() != null) {
                long daysSince = ChronoUnit.DAYS.between(hist.getServiceDate(), today);
                if (daysSince <= 7) {
                    reminders.add("Service for '" + hist.getApplianceName() + "' was successfully completed by " + hist.getTechnicianName() + " on " + hist.getServiceDate() + ". Repair Cost: ₹" + hist.getRepairCost() + ".");
                }
            }
        }

        return ResponseEntity.ok(reminders);
    }

    @GetMapping("/dashboard-stats")
    public ResponseEntity<?> getDashboardStats(@RequestAttribute("userId") Long userId) {
        List<Appliance> appliances = applianceRepository.findByHomeownerId(userId);
        List<Booking> bookings = bookingRepository.findByHomeownerId(userId);
        List<MaintenanceHistory> histories = maintenanceHistoryRepository.findByHomeownerId(userId);

        long totalAppliances = appliances.size();
        long activeBookings = bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.PENDING || b.getStatus() == Booking.Status.ACCEPTED || b.getStatus() == Booking.Status.IN_PROGRESS)
                .count();
        long upcomingServices = bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED)
                .count();
        long completedTasks = histories.size();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAppliances", totalAppliances);
        stats.put("activeBookings", activeBookings);
        stats.put("upcomingServices", upcomingServices);
        stats.put("completedTasks", completedTasks);

        return ResponseEntity.ok(stats);
    }
}
