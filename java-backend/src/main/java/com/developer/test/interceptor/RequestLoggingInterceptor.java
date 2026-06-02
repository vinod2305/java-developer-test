package com.developer.test.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Logs every HTTP request with its method, path, response status, and duration.
 *
 * <p>Implemented as a {@link HandlerInterceptor} rather than a servlet {@code Filter}
 * because interceptors run inside the Spring DispatcherServlet and therefore have
 * access to the resolved handler — useful if per-controller logging is added later.
 *
 * <p>Registered globally via {@link com.developer.test.config.WebConfig}.
 *
 * <p>Sample output:
 * <pre>INFO  RequestLoggingInterceptor - POST /api/users 201 12ms</pre>
 */
@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingInterceptor.class);

    /**
     * Records the request start time as a request attribute so that
     * {@link #afterCompletion} can compute the elapsed duration.
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute("startTime", System.currentTimeMillis());
        return true;
    }

    /** Emits one INFO log line per request; adds an ERROR line if an exception escaped. */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        long duration = System.currentTimeMillis() - (long) request.getAttribute("startTime");
        log.info("{} {} {} {}ms",
                request.getMethod(), request.getRequestURI(), response.getStatus(), duration);
        if (ex != null) {
            log.error("Request error on {} {}: {}",
                    request.getMethod(), request.getRequestURI(), ex.getMessage());
        }
    }
}
