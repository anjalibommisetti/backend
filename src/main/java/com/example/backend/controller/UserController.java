package com.example.backend.controller;

import com.example.backend.model.User;
import com.example.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // POST /api/auth/register
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody User user) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (user == null) {
                response.put("success", false);
                response.put("message", "Validation Error: Registration payload cannot be null.");
                return ResponseEntity.badRequest().body(response);
            }

            if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Validation Error: Email address is required.");
                return ResponseEntity.badRequest().body(response);
            }

            if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Validation Error: Password is required.");
                return ResponseEntity.badRequest().body(response);
            }

            if (userRepository.existsByEmail(user.getEmail())) {
                response.put("success", false);
                response.put("message", "Registration Failed: Email '" + user.getEmail() + "' is already registered. Please login instead.");
                return ResponseEntity.badRequest().body(response);
            }

            user.setPassword(passwordEncoder.encode(user.getPassword()));
            User saved = userRepository.save(user);

            response.put("success", true);
            response.put("message", "Registration successful!");
            response.put("userId", saved.getId());
            response.put("name", saved.getName());
            response.put("email", saved.getEmail());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database/Server Error during registration: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (credentials == null) {
                response.put("success", false);
                response.put("message", "Validation Error: Login credentials body cannot be null.");
                return ResponseEntity.badRequest().body(response);
            }

            String email = credentials.get("email");
            String rawPassword = credentials.get("password");

            if (email == null || email.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Validation Error: Email address is required.");
                return ResponseEntity.badRequest().body(response);
            }

            if (rawPassword == null || rawPassword.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Validation Error: Password is required.");
                return ResponseEntity.badRequest().body(response);
            }

            Optional<User> userOpt = userRepository.findByEmail(email);

            if (userOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Authentication Failed: No registered account found with email '" + email + "'.");
                return ResponseEntity.status(401).body(response);
            }

            User user = userOpt.get();

            if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
                response.put("success", false);
                response.put("message", "Authentication Failed: Incorrect password provided for email '" + email + "'.");
                return ResponseEntity.status(401).body(response);
            }

            response.put("success", true);
            response.put("message", "Login successful!");
            response.put("userId", user.getId());
            response.put("name", user.getName());
            response.put("email", user.getEmail());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database/Server Error during login: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // GET /api/auth/user/{id}
    @GetMapping("/user/{id}")
    public ResponseEntity<Map<String, Object>> getUser(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (id == null) {
                response.put("success", false);
                response.put("message", "Validation Error: User ID parameter is required.");
                return ResponseEntity.badRequest().body(response);
            }

            Optional<User> userOpt = userRepository.findById(id);
            if (userOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Resource Not Found: No user exists with ID " + id + ".");
                return ResponseEntity.status(404).body(response);
            }

            User user = userOpt.get();
            response.put("success", true);
            response.put("userId", user.getId());
            response.put("name", user.getName());
            response.put("email", user.getEmail());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database/Server Error fetching user profile: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}