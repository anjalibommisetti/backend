package com.example.backend.controller;

import com.example.backend.model.SavedCode;
import com.example.backend.repository.SavedCodeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/codes")
public class SavedCodeController {

    @Autowired
    private SavedCodeRepository savedCodeRepository;

    // POST /api/codes/save
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> saveCode(@RequestBody SavedCode savedCode) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (savedCode == null) {
                response.put("success", false);
                response.put("message", "Validation Error: Code payload cannot be null.");
                return ResponseEntity.badRequest().body(response);
            }

            if (savedCode.getUserId() == null) {
                response.put("success", false);
                response.put("message", "Validation Error: userId is required to save code. Please login first.");
                return ResponseEntity.badRequest().body(response);
            }

            if (savedCode.getCode() == null || savedCode.getCode().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Validation Error: Code snippet content cannot be empty.");
                return ResponseEntity.badRequest().body(response);
            }

            SavedCode saved = savedCodeRepository.save(savedCode);
            response.put("success", true);
            response.put("message", "Code saved successfully!");
            response.put("id", saved.getId());
            response.put("savedAt", saved.getSavedAt());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database Error saving code: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // GET /api/codes/user/{userId}
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getCodesByUser(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (userId == null) {
                response.put("success", false);
                response.put("message", "Validation Error: userId path variable is required.");
                return ResponseEntity.badRequest().body(response);
            }

            List<SavedCode> codes = savedCodeRepository.findByUserIdOrderBySavedAtDesc(userId);
            response.put("success", true);
            response.put("count", codes.size());
            response.put("data", codes);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database Error retrieving user codes: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // GET /api/codes/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getCodeById(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (id == null) {
                response.put("success", false);
                response.put("message", "Validation Error: Code ID is required.");
                return ResponseEntity.badRequest().body(response);
            }

            return savedCodeRepository.findById(id)
                    .map(code -> {
                        response.put("success", true);
                        response.put("data", code);
                        return ResponseEntity.ok(response);
                    })
                    .orElseGet(() -> {
                        response.put("success", false);
                        response.put("message", "Resource Not Found: Saved code snippet with ID " + id + " does not exist.");
                        return ResponseEntity.status(404).body(response);
                    });
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database Error fetching saved code: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // DELETE /api/codes/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteCode(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (id == null) {
                response.put("success", false);
                response.put("message", "Validation Error: Code ID is required for deletion.");
                return ResponseEntity.badRequest().body(response);
            }

            if (!savedCodeRepository.existsById(id)) {
                response.put("success", false);
                response.put("message", "Resource Not Found: Saved code snippet with ID " + id + " does not exist.");
                return ResponseEntity.status(404).body(response);
            }

            savedCodeRepository.deleteById(id);
            response.put("success", true);
            response.put("message", "Code snippet deleted successfully.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Database Error deleting code: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
            response.put("exception", e.getClass().getName());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}