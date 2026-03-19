package com.d2y.bank.monitoring.tracing;

import com.d2y.bank.common.constants.AppConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * Injects traceId and userId into MDC for every incoming HTTP request.
 *
 * The traceId is either:
 *   1. Propagated from the X-Trace-Id header (upstream gateway/load balancer)
 *   2. Generated as a new UUID if not present
 *
 * This enables end-to-end log correlation across all components
 * and is critical for banking audit/compliance requirements.
 */
@Slf4j
@Component
public class TraceIdInterceptor implements HandlerInterceptor {

    private static final String MDC_TRACE_ID = "traceId";
    private static final String MDC_USER_ID = "userId";
    private static final String MDC_CHANNEL = "channel";

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request,
                             @NonNull HttpServletResponse response,
                             @NonNull Object handler) {

        // 1. Trace ID — propagate or generate
        String traceId = request.getHeader(AppConstants.HEADER_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        MDC.put(MDC_TRACE_ID, traceId);

        // 2. User ID — from Security Context if authenticated
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            MDC.put(MDC_USER_ID, auth.getName());
        } else {
            MDC.put(MDC_USER_ID, "ANONYMOUS");
        }

        // 3. Channel — from custom header
        String channel = request.getHeader(AppConstants.HEADER_CHANNEL);
        if (channel != null && !channel.isBlank()) {
            MDC.put(MDC_CHANNEL, channel);
        }

        // 4. Echo trace-id back in response header
        response.setHeader(AppConstants.HEADER_TRACE_ID, traceId);

        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request,
                                @NonNull HttpServletResponse response,
                                @NonNull Object handler,
                                Exception ex) {
        MDC.clear();
    }
}
