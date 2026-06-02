package com.developer.test.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response body for {@code GET /health}.
 * Includes uptime and timestamp so operators can quickly confirm the server
 * is live and when it last started.
 */
public class HealthResponse {

    @JsonProperty("status")
    private String status;

    @JsonProperty("message")
    private String message;

    @JsonProperty("version")
    private String version;

    @JsonProperty("uptime")
    private long uptime; // seconds since server start

    @JsonProperty("timestamp")
    private String timestamp; // ISO-8601 UTC

    public HealthResponse() {
    }

    public HealthResponse(String status, String message, String version, long uptime, String timestamp) {
        this.status = status;
        this.message = message;
        this.version = version;
        this.uptime = uptime;
        this.timestamp = timestamp;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public long getUptime() { return uptime; }
    public void setUptime(long uptime) { this.uptime = uptime; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
