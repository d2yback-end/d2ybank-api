package com.d2y.bank.monitoring.audit;

/**
 * Enumeration of all auditable actions in the system.
 * Every sensitive operation must map to one of these actions
 * for compliance and forensic tracing.
 */
public enum AuditAction {

    // Auth
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    TOKEN_REFRESH,
    PASSWORD_CHANGE,

    // KYC
    KYC_SUBMIT,
    KYC_APPROVE,
    KYC_REJECT,

    // Account
    ACCOUNT_CREATE,
    ACCOUNT_UPDATE,
    ACCOUNT_CLOSE,
    ACCOUNT_FREEZE,

    // Transactions
    TRANSFER_INITIATE,
    TRANSFER_SUCCESS,
    TRANSFER_FAILED,
    PAYMENT_INITIATE,
    PAYMENT_SUCCESS,
    TOPUP_INITIATE,
    TOPUP_SUCCESS,

    // Config / CMS
    CONFIG_UPDATE,
    NEWS_CREATE,
    NEWS_UPDATE,
    NEWS_DELETE,
    PROMO_CREATE,
    PROMO_UPDATE,

    // User Management
    USER_CREATE,
    USER_UPDATE,
    USER_DISABLE,
    ROLE_ASSIGN,
    PERMISSION_CHANGE,

    // System
    SETTLEMENT_RUN,
    RECONCILIATION_RUN,
    BATCH_PROCESS
}
