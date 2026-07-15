package com.smarthome.maintenance.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smarthome.maintenance.model.Activity;
import com.smarthome.maintenance.model.User;
import com.smarthome.maintenance.repository.ActivityRepository;
import com.smarthome.maintenance.repository.UserRepository;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;

    public ProfileController(UserRepository userRepository, ActivityRepository activityRepository) {
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }

    @GetMapping
    public ResponseEntity<?> getProfile(@RequestAttribute("userId") Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        User user = userOpt.get();
        Map<String, Object> profile = new HashMap<>();
        profile.put("username", user.getUsername());
        profile.put("email", user.getEmail());
        profile.put("role", user.getRole().name());
        return ResponseEntity.ok(profile);
    }

    @PutMapping
    public ResponseEntity<?> updateProfile(@RequestAttribute("userId") Long userId, @RequestBody Map<String, String> updateData) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        User user = userOpt.get();

        String username = updateData.get("username");
        String email = updateData.get("email");
        String password = updateData.get("password");

        boolean changed = false;
        StringBuilder activityMsg = new StringBuilder("Profile details updated:");

        if (username != null && !username.trim().isEmpty() && !username.equals(user.getUsername())) {
            // Check duplicate
            Optional<User> existing = userRepository.findByUsername(username);
            if (existing.isPresent()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Username already exists");
            }
            activityMsg.append(" Username changed from '").append(user.getUsername()).append("' to '").append(username).append("';");
            user.setUsername(username);
            changed = true;
        }

        if (email != null && !email.trim().isEmpty() && !email.equals(user.getEmail())) {
            activityMsg.append(" Email changed to '").append(email).append("';");
            user.setEmail(email);
            changed = true;
        }

        if (password != null && !password.trim().isEmpty()) {
            activityMsg.append(" Password updated;");
            user.setPassword(password);
            changed = true;
        }

        if (changed) {
            User saved = userRepository.save(user);
            
            // Log activity
            Activity activity = new Activity(userId, activityMsg.toString(), LocalDateTime.now());
            activityRepository.save(activity);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Profile updated successfully");
            response.put("username", saved.getUsername());
            response.put("email", saved.getEmail());
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.ok(Map.of("message", "No profile changes detected"));
        }
    }

    @GetMapping("/activities")
    public ResponseEntity<?> getActivities(@RequestAttribute("userId") Long userId) {
        List<Activity> list = activityRepository.findByUserIdOrderByTimestampDesc(userId);
        if (list.size() > 5) {
            list = list.subList(0, 5);
        }
        return ResponseEntity.ok(list);
    }
}
