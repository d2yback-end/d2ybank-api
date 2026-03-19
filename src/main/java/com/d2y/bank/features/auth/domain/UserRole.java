package com.d2y.bank.features.auth.domain;

import com.d2y.bank.infrastructure.persistence.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Explicit join table entity for User ↔ Role.
 * Using an entity (rather than @ManyToMany) gives us:
 *   - Audit columns (who assigned this role and when)
 *   - Ability to add metadata (assigned_by, expiry, etc.)
 *   - Cleaner queries
 */
@Entity
@Table(name = "user_roles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_role", columnNames = {"user_id", "role_id"})
}, indexes = {
        @Index(name = "idx_user_roles_user", columnList = "user_id"),
        @Index(name = "idx_user_roles_role", columnList = "role_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRole extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Column(name = "assigned_by", length = 100)
    private String assignedBy;
}
