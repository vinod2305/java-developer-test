package com.developer.test.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window rate limiter — limits each client IP to a configurable number
 * of requests per minute.
 *
 * <p>Uses a {@link ConcurrentHashMap} of per-IP timestamp deques. On each
 * request, timestamps older than the 60-second window are evicted, then the
 * current timestamp is added. If the deque size exceeds the limit the request
 * is rejected with {@code 429 Too Many Requests}.
 *
 * <p>The ConcurrentHashMap's {@code compute} ensures the eviction-and-add
 * step is atomic per IP without locking the entire map.
 *
 * <p>Limit is configurable via {@code rate.limit.requests-per-minute}
 * (default: 60).
 */
@Component
@Order(2)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final long WINDOW_MS = 60_000L;

    private final int maxRequests;
    private final ConcurrentHashMap<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RateLimitFilter(@Value("${rate.limit.requests-per-minute:60}") int maxRequests) {
        this.maxRequests = maxRequests;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String ip = getClientIp(request);
        long now = System.currentTimeMillis();

        // Atomically evict expired timestamps and add the current one
        int count = requestLog.compute(ip, (k, deque) -> {
            if (deque == null) deque = new ArrayDeque<>();
            long cutoff = now - WINDOW_MS;
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) deque.pollFirst();
            deque.addLast(now);
            return deque;
        }).size();

        response.setHeader("X-RateLimit-Limit", String.valueOf(maxRequests));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, maxRequests - count)));

        if (count > maxRequests) {
            log.warn("Rate limit exceeded for IP {} ({} requests/min)", ip, count);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write(objectMapper.writeValueAsString(
                    Map.of("error", "Rate limit exceeded. Maximum " + maxRequests + " requests per minute.")));
            return;
        }
        chain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return (forwarded != null) ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
    }
}
