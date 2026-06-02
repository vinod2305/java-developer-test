package com.developer.test.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Servlet filter that enforces API key authentication on all {@code /api/**} endpoints.
 *
 * <p>Clients must include the header {@code X-API-Key: <key>}. Valid keys are
 * configured in {@code application.properties} as a comma-separated list under
 * {@code api.keys}. Public endpoints ({@code /health}, {@code /actuator/**})
 * are excluded from the check.
 *
 * <p>Enable via {@code api.auth.enabled=true} (default: false so the app runs
 * without auth during development/testing).
 *
 * <p>Returns {@code 401 Unauthorized} with a JSON error body on failure.
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "api.auth.enabled", havingValue = "true")
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyAuthFilter.class);
    private static final String API_KEY_HEADER = "X-API-Key";

    private final List<String> validKeys;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiKeyAuthFilter(@Value("${api.keys:}") String rawKeys) {
        this.validKeys = Arrays.asList(rawKeys.split(","));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/"); // allow /health, /actuator/**, /h2-console/**
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, javax.servlet.ServletException {
        String key = request.getHeader(API_KEY_HEADER);
        if (key == null || !validKeys.contains(key.trim())) {
            log.warn("Rejected request to {} — missing or invalid API key", request.getRequestURI());
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.getWriter().write(
                    objectMapper.writeValueAsString(Map.of("error", "Missing or invalid API key")));
            return;
        }
        chain.doFilter(request, response);
    }
}
