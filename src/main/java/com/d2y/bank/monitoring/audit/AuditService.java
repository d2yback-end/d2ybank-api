package com.d2y.bank.monitoring.audit;

import com.d2y.bank.common.utils.JsonUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Service for writing audit trail entries.
 *
 * Audit writes are performed asynchronously so they never block
 * the main transaction flow. MDC context (traceId, userId) is
 * propagated via the custom AsyncExecutorConfig decorator.
 *
 * Usage:
 *   auditService.log(AuditAction.TRANSFER_SUCCESS, "Account", accountId, "Transfer completed", null, newState);
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Logs an audit event asynchronously.
     *
     * @param action     The audit action type
     * @param entityType The type of entity affected (e.g., "Account", "User", "Transaction")
     * @param entityId   The ID of the affected entity
     * @param description Human-readable description
     * @param oldValue   Previous state (nullable)
     * @param newValue   New state (nullable)
     */
    @Async("d2yAsyncExecutor")
    public void log(AuditAction action, String entityType, String entityId,
                    String description, Object oldValue, Object newValue) {
        try {
            String traceId = MDC.get("traceId");
            String userId = MDC.get("userId");
            String channel = MDC.get("channel");

            // Extract IP and User-Agent from request context (may be null in async/scheduled context)
            String ipAddress = null;
            String userAgent = null;
            try {
                ServletRequestAttributes attrs =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    HttpServletRequest request = attrs.getRequest();
                    ipAddress = extractClientIp(request);
                    userAgent = request.getHeader("User-Agent");
                }
            } catch (Exception ignored) {
                // Not in request context (e.g., scheduled job) — IP/UA will be null
            }

            AuditLog auditLog = AuditLog.builder()
                    .userId(userId != null ? userId : "SYSTEM")
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .description(description)
                    .oldValue(oldValue != null ? JsonUtil.toJson(oldValue) : null)
                    .newValue(newValue != null ? JsonUtil.toJson(newValue) : null)
                    .ipAddress(ipAddress)
                    .userAgent(truncate(userAgent, 500))
                    .traceId(traceId)
                    .channel(channel)
                    .build();

            auditLogRepository.save(auditLog);

            log.info("AUDIT [{}] entity={}:{} by={} trace={}",
                    action, entityType, entityId, userId, traceId);

        } catch (Exception e) {
            // Audit failures must NEVER propagate and affect the main flow
            log.error("Failed to write audit log for action [{}]: {}", action, e.getMessage(), e);
        }
    }

    /**
     * Simplified overload for actions without before/after state.
     */
    @Async("d2yAsyncExecutor")
    public void log(AuditAction action, String entityType, String entityId, String description) {
        log(action, entityType, entityId, description, null, null);
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
