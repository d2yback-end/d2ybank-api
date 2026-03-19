package com.d2y.bank.features.config;

import com.d2y.bank.infrastructure.persistence.base.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * sys_params table — the heart of the Parameterization Engine.
 *
 * Every configurable value in D2YBank lives here:
 *   - Transfer limits (per-tier, per-channel)
 *   - Admin fees
 *   - Feature toggles (on/off)
 *   - OTP expiry durations
 *   - Content settings
 *
 * Keys are hierarchical: "transfer.limit.daily.gold", "feature.toggle.qris", etc.
 * Groups allow batch retrieval: all keys in group "transfer.limit" at once.
 */
@Entity
@Table(name = "sys_params", indexes = {
        @Index(name = "idx_sys_params_key", columnList = "param_key", unique = true),
        @Index(name = "idx_sys_params_group", columnList = "param_group")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_sys_params_key", columnNames = "param_key")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemParameter extends AuditableEntity {

    @Column(name = "param_key", nullable = false, unique = true, length = 200)
    private String paramKey;

    @Column(name = "param_value", nullable = false, columnDefinition = "TEXT")
    private String paramValue;

    @Column(name = "param_group", length = 100)
    private String paramGroup;

    /**
     * Data type hint for the UI and type-safe retrieval:
     * STRING, INTEGER, DECIMAL, BOOLEAN, JSON
     */
    @Column(name = "data_type", nullable = false, length = 20)
    private String dataType;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /**
     * If true, changes to this parameter require approval workflow.
     * Critical parameters like transfer limits should be flagged.
     */
    @Column(name = "is_sensitive", nullable = false)
    private boolean sensitive = false;
}
