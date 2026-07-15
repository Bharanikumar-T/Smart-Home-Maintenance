package com.smarthome.maintenance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import com.smarthome.maintenance.model.Appliance;
import com.smarthome.maintenance.model.Booking;
import com.smarthome.maintenance.model.MaintenanceHistory;
import com.smarthome.maintenance.model.User;
import com.smarthome.maintenance.repository.ApplianceRepository;
import com.smarthome.maintenance.repository.BookingRepository;
import com.smarthome.maintenance.repository.MaintenanceHistoryRepository;
import com.smarthome.maintenance.repository.UserRepository;

@SpringBootApplication
public class MaintenanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaintenanceApplication.class, args);
    }

    @Bean
    public CommandLineRunner seedData(
            UserRepository userRepository,
            ApplianceRepository applianceRepository,
            BookingRepository bookingRepository,
            MaintenanceHistoryRepository maintenanceHistoryRepository) {
        return args -> {
            // Retrieve or create homeowner user
            Optional<User> homeownerOpt = userRepository.findByUsername("homeowner");
            User homeowner;
            if (homeownerOpt.isPresent()) {
                homeowner = homeownerOpt.get();
            } else {
                homeowner = new User("homeowner", "home123", "home@smarthome.com", User.Role.HOMEOWNER);
                userRepository.save(homeowner);
            }

            // Ensure other seed users exist
            Optional<User> tech1Opt = userRepository.findByUsername("tech1");
            User tech1;
            if (tech1Opt.isPresent()) {
                tech1 = tech1Opt.get();
            } else {
                tech1 = new User("tech1", "tech123", "tech1@smarthome.com", User.Role.TECHNICIAN);
                userRepository.save(tech1);
            }

            if (userRepository.findByUsername("admin").isEmpty()) {
                userRepository.save(new User("admin", "admin123", "admin@smarthome.com", User.Role.ADMIN));
            }
            if (userRepository.findByUsername("tech2").isEmpty()) {
                userRepository.save(new User("tech2", "tech123", "tech2@smarthome.com", User.Role.TECHNICIAN));
            }

            List<Appliance> existingApps = applianceRepository.findByHomeownerId(homeowner.getId());
            if (existingApps.size() < 10) {
                // Clear existing records to avoid constraints / duplicates
                List<Booking> homeownerBookings = bookingRepository.findByHomeownerId(homeowner.getId());
                if (!homeownerBookings.isEmpty()) {
                    bookingRepository.deleteAll(homeownerBookings);
                }

                List<MaintenanceHistory> homeownerHistory = maintenanceHistoryRepository.findByHomeownerId(homeowner.getId());
                if (!homeownerHistory.isEmpty()) {
                    maintenanceHistoryRepository.deleteAll(homeownerHistory);
                }

                applianceRepository.deleteAll(existingApps);

                // Seed appliances
                Appliance fridge = new Appliance(
                        "Samsung Family Hub", 
                        "Refrigerator", 
                        "Samsung", 
                        "SN-REF-9981", 
                        LocalDate.now().minusMonths(6), 
                        LocalDate.now().plusMonths(18), 
                        LocalDate.now().minusMonths(1), 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );
                
                // Warranty expiring in 15 days to test warranty notification
                Appliance ac = new Appliance(
                        "Daikin Split AC", 
                        "Air Conditioner", 
                        "Daikin", 
                        "SN-AC-1029", 
                        LocalDate.now().minusMonths(11).minusDays(15), 
                        LocalDate.now().plusDays(15), 
                        LocalDate.now().minusMonths(6).minusDays(5), // Last service was 6+ months ago to trigger service warning
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );
                
                Appliance washer = new Appliance(
                        "LG Front Loader", 
                        "Washing Machine", 
                        "LG", 
                        "SN-WSH-5431", 
                        LocalDate.now().minusMonths(3), 
                        LocalDate.now().plusMonths(9), 
                        null, 
                        Appliance.Status.REPAIR_REQUIRED, 
                        homeowner.getId()
                );

                Appliance filter = new Appliance(
                        "Kent Grand RO", 
                        "Water Purifier", 
                        "Kent", 
                        "SN-WP-8811", 
                        LocalDate.now().minusMonths(6), 
                        LocalDate.now().plusMonths(6), 
                        null, // Never serviced, purchase date is 6 months ago, triggers filter replacement alert
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance tv = new Appliance(
                        "Sony Bravia OLED", 
                        "Television", 
                        "Sony", 
                        "SN-TV-7762", 
                        LocalDate.now().minusMonths(10), 
                        LocalDate.now().plusMonths(14), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance oven = new Appliance(
                        "Panasonic Convection", 
                        "Refrigerator", 
                        "Panasonic", 
                        "SN-OV-4412", 
                        LocalDate.now().minusMonths(4), 
                        LocalDate.now().plusMonths(8), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance pump = new Appliance(
                        "Crompton 1.5HP Pump", 
                        "Water Motor", 
                        "Crompton", 
                        "SN-PM-5511", 
                        LocalDate.now().minusMonths(8), 
                        LocalDate.now().plusMonths(4), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance fan = new Appliance(
                        "Havells Stealth Fan", 
                        "Fan", 
                        "Havells", 
                        "SN-FN-8890", 
                        LocalDate.now().minusMonths(5), 
                        LocalDate.now().plusMonths(7), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance inverter = new Appliance(
                        "Luminous Zelio Inverter", 
                        "Inverter", 
                        "Luminous", 
                        "SN-INV-3321", 
                        LocalDate.now().minusMonths(9), 
                        LocalDate.now().plusMonths(15), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                Appliance geyser = new Appliance(
                        "Bajaj Calenta Geyser", 
                        "Water Motor", 
                        "Bajaj", 
                        "SN-GEY-2201", 
                        LocalDate.now().minusMonths(2), 
                        LocalDate.now().plusMonths(10), 
                        null, 
                        Appliance.Status.ACTIVE, 
                        homeowner.getId()
                );

                applianceRepository.save(fridge);
                applianceRepository.save(ac);
                applianceRepository.save(washer);
                applianceRepository.save(filter);
                applianceRepository.save(tv);
                applianceRepository.save(oven);
                applianceRepository.save(pump);
                applianceRepository.save(fan);
                applianceRepository.save(inverter);
                applianceRepository.save(geyser);

                // Seed completed maintenance history
                MaintenanceHistory completedHist = new MaintenanceHistory(
                        fridge.getId(),
                        fridge.getName(),
                        LocalDate.now().minusMonths(1),
                        tech1.getUsername(),
                        85.00,
                        "Condenser coil cleaning and coolant level inspection. Verified thermostat functionality.",
                        homeowner.getId()
                );
                maintenanceHistoryRepository.save(completedHist);

                // Seed active bookings
                // LG Washer needs repair: PENDING booking
                Booking booking1 = new Booking(
                        washer.getId(),
                        homeowner.getId(),
                        "Water does not drain properly after spin cycle finishes.",
                        "Appliance Repair Technician",
                        LocalDate.now().plusDays(2).toString() + " 10:00 AM",
                        Booking.Status.PENDING,
                        LocalDate.now().minusDays(1)
                );
                bookingRepository.save(booking1);

                // AC service scheduled: ACCEPTED booking
                Booking booking2 = new Booking(
                        ac.getId(),
                        homeowner.getId(),
                        "Seasonal filter replacement and general servicing.",
                        "AC Service Technician",
                        LocalDate.now().plusDays(5).toString() + " 02:00 PM",
                        Booking.Status.ACCEPTED,
                        LocalDate.now().minusDays(2)
                );
                booking2.setTechnicianId(tech1.getId());
                bookingRepository.save(booking2);
                
                System.out.println("--- MySQL DB Seeded Successfully (Exactly 10 Appliances) ---");
            }
        };
    }
}
