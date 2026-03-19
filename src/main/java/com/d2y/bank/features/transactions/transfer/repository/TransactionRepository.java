package com.d2y.bank.features.transactions.transfer.repository;

import com.d2y.bank.common.enums.TransactionStatus;
import com.d2y.bank.features.transactions.transfer.domain.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    Page<Transaction> findBySourceAccountIdOrderByCreatedAtDesc(UUID sourceAccountId, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE (t.sourceAccountId = :accountId OR t.destinationAccountId = :accountId)
            ORDER BY t.createdAt DESC
            """)
    Page<Transaction> findByAccountId(@Param("accountId") UUID accountId, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.status = :status AND t.settled = false
            AND t.createdAt BETWEEN :from AND :to
            ORDER BY t.createdAt ASC
            """)
    List<Transaction> findPendingSettlement(
            @Param("status") TransactionStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    /**
     * Calculate total amount transferred by a source account in a date range.
     * Used for daily/monthly limit checks.
     */
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.sourceAccountId = :accountId
            AND t.status = 'SUCCESS'
            AND t.transactionType = :type
            AND t.createdAt BETWEEN :from AND :to
            """)
    BigDecimal sumAmountByAccountAndTypeInRange(
            @Param("accountId") UUID accountId,
            @Param("type") String type,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
