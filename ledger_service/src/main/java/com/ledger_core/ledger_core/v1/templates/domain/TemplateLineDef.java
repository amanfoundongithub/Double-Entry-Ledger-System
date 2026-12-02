package com.ledger_core.ledger_core.v1.templates.domain;

import java.math.BigDecimal;

import com.ledger_core.ledger_core.v1.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v1.accounts.domain.NormalSide;

public record TemplateLineDef(
    String accountCode,
    String accountName,
    NormalSide side,
    CashFlowCategory cashFlowCategory,
    String defaultMemo,
    BigDecimal defaultAmount,
    boolean balancingLeg,
    TemplateAllocationType amountType,
    BigDecimal allocationPercent
) {
    public TemplateAllocationType effectiveAmountType() {
        if (amountType != null) {
            return amountType;
        }
        return balancingLeg ? TemplateAllocationType.BALANCING : TemplateAllocationType.FIXED;
    }
}