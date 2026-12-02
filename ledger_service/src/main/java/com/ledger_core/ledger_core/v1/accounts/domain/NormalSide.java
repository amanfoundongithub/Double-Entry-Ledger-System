package com.ledger_core.ledger_core.v1.accounts.domain;

public enum NormalSide {

    DEBIT,
    CREDIT;

    public NormalSide opposite() {
        return this == DEBIT ? CREDIT : DEBIT;
    }
    
}