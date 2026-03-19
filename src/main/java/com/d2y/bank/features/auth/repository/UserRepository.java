package com.d2y.bank.features.auth.repository;

import com.d2y.bank.features.auth.domain.User;
import com.d2y.bank.features.auth.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByUsernameAndDeletedFalse(String username);

    Optional<User> findByEmailAndDeletedFalse(String email);

    Optional<User> findByPhoneNumberAndDeletedFalse(String phoneNumber);

    Optional<User> findByIdAndDeletedFalse(UUID id);

    boolean existsByUsernameAndDeletedFalse(String username);

    boolean existsByEmailAndDeletedFalse(String email);

    boolean existsByPhoneNumberAndDeletedFalse(String phoneNumber);

    boolean existsByNikAndDeletedFalse(String nik);

    @Query("SELECT u FROM User u WHERE u.deleted = false AND u.status = :status ORDER BY u.createdAt DESC")
    Page<User> findByStatus(@Param("status") UserStatus status, Pageable pageable);

    @Query("""
            SELECT u FROM User u WHERE u.deleted = false
            AND (LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR u.email LIKE CONCAT('%', :keyword, '%')
                 OR u.phoneNumber LIKE CONCAT('%', :keyword, '%'))
            ORDER BY u.createdAt DESC
            """)
    Page<User> searchUsers(@Param("keyword") String keyword, Pageable pageable);
}
