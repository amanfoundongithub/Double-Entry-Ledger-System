package com.ledger_core.ledger_core.v2.templates.domain;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public record TemplateLineDef(
        int lineNumber,
        String accountCode,
        String accountName,
        AccountType accountType,
        NormalSide side,
        CashFlowCategory cashFlowCategory,
        String defaultMemo,
        TemplateAllocationType allocationType,
        BigDecimal fixedAmount,
        BigDecimal percentValue,
        boolean balancingLeg,
        Map<String, String> metadata
) {
    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    public TemplateLineDef {
        if (lineNumber < 1) {
            throw new DomainException("lineNumber must be positive and 1-based");
        }
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(side, "side (DEBIT/CREDIT) is required");

        allocationType = allocationType != null ? allocationType : (balancingLeg ? TemplateAllocationType.BALANCING : TemplateAllocationType.FIXED);
        cashFlowCategory = cashFlowCategory != null ? cashFlowCategory : CashFlowCategory.NONE;
        metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();

        if (allocationType == TemplateAllocationType.FIXED) {
            if (fixedAmount == null || fixedAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new DomainException("FIXED allocation line requires a non-negative fixedAmount on line " + lineNumber);
            }
        } else if (allocationType == TemplateAllocationType.PERCENT) {
            if (percentValue == null || percentValue.compareTo(BigDecimal.ZERO) <= 0 || percentValue.compareTo(HUNDRED) > 0) {
                throw new DomainException("PERCENT allocation requires percentValue between (0.00, 100.00] on line " + lineNumber);
            }
        }
    }

    public static TemplateLineDef fixed(
            int lineNumber,
            String accountCode,
            String accountName,
            AccountType accountType,
            NormalSide side,
            BigDecimal amount,
            String memo
    ) {
        return new TemplateLineDef(
                lineNumber,
                accountCode,
                accountName,
                accountType,
                side,
                CashFlowCategory.NONE,
                memo,
                TemplateAllocationType.FIXED,
                amount.setScale(4, RoundingMode.HALF_UP),
                null,
                false,
                Collections.emptyMap()
        );
    }

    public static TemplateLineDef percent(
            int lineNumber,
            String accountCode,
            String accountName,
            AccountType accountType,
            NormalSide side,
            BigDecimal percent,
            String memo
    ) {
        return new TemplateLineDef(
                lineNumber,
                accountCode,
                accountName,
                accountType,
                side,
                CashFlowCategory.NONE,
                memo,
                TemplateAllocationType.PERCENT,
                null,
                percent.setScale(4, RoundingMode.HALF_UP),
                false,
                Collections.emptyMap()
        );
    }

    public static TemplateLineDef balancing(
            int lineNumber,
            String accountCode,
            String accountName,
            AccountType accountType,
            NormalSide side,
            String memo
    ) {
        return new TemplateLineDef(
                lineNumber,
                accountCode,
                accountName,
                accountType,
                side,
                CashFlowCategory.NONE,
                memo,
                TemplateAllocationType.BALANCING,
                null,
                null,
                true,
                Collections.emptyMap()
        );
    }
}