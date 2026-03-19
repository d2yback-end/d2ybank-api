package com.d2y.bank.features.transactions.transfer.domain;

import com.d2y.bank.common.enums.AccountType;
import com.d2y.bank.common.enums.CurrencyType;
import com.d2y.bank.infrastructure.persistence.base.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Bank Account entity.
 *
 * Balance is managed exclusively through TransactionService using
 * double-entry bookkeeping. Direct balance manipulation outside of
 * the transaction flow is prohibited.
 *
 * The `version` field enables optimistic locking to prevent concurrent
 * balance modifications (race conditions). Combined with SERIALIZABLE
 * isolation in the transaction service, this provides the strongest
 * guarantee against double-spend.
 */
@Entity
@Table(name = "accounts", indexes = {
        @Index(name = "idx_accounts_number", columnList = "account_number", unique = true),
        @Index(name = "idx_accounts_user", columnList = "user_id"),
        @Index(name = "idx_accounts_type", columnList = "account_type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Account extends AuditableEntity {

    @Column(name = "account_number", nullable = false, unique = true, length = 20)
    private String accountNumber;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "account_name", nullable = false, length = 200)
    private String accountName;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 5)
    private CurrencyType currency;

    /**
     * Current available balance.
     * Always use DECIMAL(19,2) for monetary values in banking.
     * Updated ONLY via double-entry journal posting.
     */
    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    /**
     * Hold/blocked amount (reserved for pending transactions).
     */
    @Column(name = "hold_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal holdAmount;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "is_frozen", nullable = false)
    private boolean frozen = false;

    /**
     * Optimistic locking version for concurrent balance protection.
     * JPA automatically increments this on every UPDATE.
     */
    @Version
    @Column(name = "version")
    private Long version;

    // ── Business Methods ───────────────────────────────────────

    public BigDecimal getAvailableBalance() {
        return balance.subtract(holdAmount);
    }

    public boolean hasAvailableBalance(BigDecimal amount) {
        return getAvailableBalance().compareTo(amount) >= 0;
    }

    public boolean canTransact() {
        return active && !frozen;
    }
}
