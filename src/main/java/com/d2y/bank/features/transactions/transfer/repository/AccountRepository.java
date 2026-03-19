package com.d2y.bank.features.transactions.transfer.repository;

import com.d2y.bank.features.transactions.transfer.domain.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByAccountNumberAndActiveTrue(String accountNumber);

    List<Account> findByUserIdAndActiveTrue(UUID userId);

    /**
     * Pessimistic write lock — used during balance modifications
     * to prevent concurrent updates within the same DB transaction.
     * Combined with @Transactional(isolation = SERIALIZABLE).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber AND a.active = true")
    Optional<Account> findByAccountNumberForUpdate(@Param("accountNumber") String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id AND a.active = true")
    Optional<Account> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByAccountNumber(String accountNumber);
}
