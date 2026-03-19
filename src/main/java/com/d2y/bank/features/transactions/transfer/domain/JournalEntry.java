package com.d2y.bank.features.transactions.transfer.domain;

import com.d2y.bank.common.enums.EntryType;
import com.d2y.bank.infrastructure.persistence.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JournalEntry — one side of a double-entry bookkeeping record.
 *
 * For every Transaction, exactly TWO journal entries are created:
 *   1. DEBIT entry:  decreases the source account balance
 *   2. CREDIT entry: increases the destination account balance
 *
 * Invariant: SUM(DEBIT amounts) == SUM(CREDIT amounts) for any transaction.
 *
 * This table is append-only (immutable) — no updates or deletes allowed.
 * Corrections are done via reversal transactions.
 *
 * balance_before and balance_after provide a verifiable audit chain
 * for each account's balance history.
 */
@Entity
@Table(name = "journal_entries", indexes = {
        @Index(name = "idx_journal_txn", columnList = "transaction_id"),
        @Index(name = "idx_journal_account", columnList = "account_id"),
        @Index(name = "idx_journal_entry_type", columnList = "entry_type"),
        @Index(name = "idx_journal_created", columnList = "created_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JournalEntry extends BaseEntity {

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private EntryType entryType;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /**
     * Account balance BEFORE this entry was applied.
     * Enables audit verification: balance_after = balance_before ± amount
     */
    @Column(name = "balance_before", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceBefore;

    /**
     * Account balance AFTER this entry was applied.
     */
    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
