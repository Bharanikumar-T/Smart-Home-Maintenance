package com.smarthome.maintenance.config;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.smarthome.maintenance.model.User;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class TokenInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Allow CORS preflight requests
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        // Allow auth endpoints to pass
        if (path.startsWith("/api/auth/")) {
            return true;
        }

        // Allow H2 console
        if (path.startsWith("/h2-console")) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("Unauthorized: Missing or invalid token format");
            return false;
        }

        String token = authHeader.substring(7); // Remove "Bearer "
        // Token format is: role:username:id
        String[] parts = token.split(":");
        if (parts.length != 3) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("Unauthorized: Invalid token structure");
            return false;
        }

        String roleStr = parts[0];
        String username = parts[1];
        Long userId;
        try {
            userId = Long.valueOf(parts[2]);
        } catch (NumberFormatException e) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("Unauthorized: Invalid user ID in token");
            return false;
        }

        User.Role role;
        try {
            role = User.Role.valueOf(roleStr);
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("Unauthorized: Invalid role in token");
            return false;
        }

        // Set request attributes for controllers to use
        request.setAttribute("userId", userId);
        request.setAttribute("username", username);
        request.setAttribute("role", role);

        // Check path authorization
        if (path.startsWith("/api/homeowner/") && role != User.Role.HOMEOWNER) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.getWriter().write("Forbidden: Homeowner role required");
            return false;
        }

        if (path.startsWith("/api/technician/") && role != User.Role.TECHNICIAN) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.getWriter().write("Forbidden: Technician role required");
            return false;
        }

        if (path.startsWith("/api/admin/") && role != User.Role.ADMIN) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.getWriter().write("Forbidden: Admin role required");
            return false;
        }

        return true;
    }
}
