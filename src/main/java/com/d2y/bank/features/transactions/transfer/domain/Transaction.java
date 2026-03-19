package com.d2y.bank.features.transactions.transfer.domain;

import com.d2y.bank.common.enums.ChannelType;
import com.d2y.bank.common.enums.CurrencyType;
import com.d2y.bank.common.enums.TransactionStatus;
import com.d2y.bank.common.enums.TransactionType;
import com.d2y.bank.infrastructure.persistence.base.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Transaction header — represents a single banking transaction.
 *
 * Each Transaction produces TWO JournalEntry records (double-entry):
 *   - DEBIT entry on the source account
 *   - CREDIT entry on the destination account
 *
 * The reference_number is a unique, human-readable identifier
 * generated at initiation time.
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_txn_ref", columnList = "reference_number", unique = true),
        @Index(name = "idx_txn_source", columnList = "source_account_id"),
        @Index(name = "idx_txn_dest", columnList = "destination_account_id"),
        @Index(name = "idx_txn_status", columnList = "status"),
        @Index(name = "idx_txn_type", columnList = "transaction_type"),
        @Index(name = "idx_txn_created", columnList = "created_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction extends AuditableEntity {

    @Column(name = "reference_number", nullable = false, unique = true, length = 30)
    private String referenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status;

    @Column(name = "source_account_id")
    private java.util.UUID sourceAccountId;

    @Column(name = "source_account_number", length = 20)
    private String sourceAccountNumber;

    @Column(name = "destination_account_id")
    private java.util.UUID destinationAccountId;

    @Column(name = "destination_account_number", length = 20)
    private String destinationAccountNumber;

    @Column(name = "destination_account_name", length = 200)
    private String destinationAccountName;

    @Column(name = "destination_bank_code", length = 10)
    private String destinationBankCode;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /**
     * Admin fee — loaded from DynamicConfigService, not hardcoded.
     */
    @Column(name = "admin_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal adminFee;

    /**
     * Total amount debited from source = amount + adminFee.
     */
    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 5)
    private CurrencyType currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", length = 20)
    private ChannelType channel;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "remark", length = 200)
    private String remark;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "settled_at")
    private Instant settledAt;

    @Column(name = "is_settled", nullable = false)
    private boolean settled = false;
}
