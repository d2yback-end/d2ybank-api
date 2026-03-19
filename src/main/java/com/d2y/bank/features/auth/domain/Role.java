package com.d2y.bank.features.auth.domain;

import com.d2y.bank.infrastructure.persistence.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Role entity for RBAC.
 * Roles: CUSTOMER, ADMIN, OPERATOR, SUPERVISOR
 *
 * Mapped to users via the user_roles join table.
 */
@Entity
@Table(name = "roles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_roles_name", columnNames = "name")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;

    @Column(name = "description", length = 200)
    private String description;
}
