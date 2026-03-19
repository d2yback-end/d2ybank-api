package com.d2y.bank.features.auth.repository;

import com.d2y.bank.features.auth.domain.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    boolean existsByUserIdAndRoleId(UUID userId, UUID roleId);

    void deleteByUserIdAndRoleId(UUID userId, UUID roleId);

    @Query("""
            SELECT r.name FROM UserRole ur
            JOIN Role r ON r.id = ur.roleId
            WHERE ur.userId = :userId
            """)
    List<String> findRoleNamesByUserId(@Param("userId") UUID userId);
}
