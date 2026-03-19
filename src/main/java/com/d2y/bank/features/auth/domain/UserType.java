package com.d2y.bank.features.auth.domain;

public enum UserType {

    CUSTOMER,
    ADMIN,
    OPERATOR,
    SUPERVISOR;

    public boolean isInternalStaff() {
        return this == ADMIN || this == OPERATOR || this == SUPERVISOR;
    }
}
