package com.developer.test.controller;

import com.developer.test.dto.HealthResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Reports the health and runtime metadata of the Java backend.
 * Useful for monitoring and for the React frontend health status widget.
 */
@RestController
@RequestMapping
@CrossOrigin(origins = "*")
public class HealthController {

    private static final String VERSION = "1.0.0";
    private static final long START_TIME_MS = System.currentTimeMillis();

    /**
     * GET /health
     *
     * @return status, message, version, uptime in seconds, and current UTC timestamp
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        long uptimeSeconds = (System.currentTimeMillis() - START_TIME_MS) / 1000;
        HealthResponse response = new HealthResponse(
                "ok",
                "Java backend is running",
                VERSION,
                uptimeSeconds,
                Instant.now().toString()
        );
        return ResponseEntity.ok(response);
    }
}
