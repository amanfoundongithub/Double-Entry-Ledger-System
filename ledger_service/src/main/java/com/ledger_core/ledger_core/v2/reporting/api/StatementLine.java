package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A hierarchical account line used in a financial statement.
 *
 * @param accountId The account identifier.
 * @param accountCode The account code.
 * @param accountName The account display name.
 * @param accountType The account category.
 * @param normalSide The account's normal balance side.
 * @param contra Whether the account is a contra account.
 * @param parentId The parent account identifier.
 * @param depthLevel The line's depth in the account hierarchy.
 * @param isSummary Whether this line summarizes child lines.
 * @param amount The amount represented by the line.
 * @param subLines The child statement lines.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record StatementLine(
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        NormalSide normalSide,
        boolean contra,
        String parentId,
        int depthLevel,
        boolean isSummary,
        BigDecimal amount,
        List<StatementLine> subLines
) {
    /**
     * Normalizes the amount and child lines and validates required account data.
     */
    public StatementLine {
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(accountName, "accountName is required");
        Objects.requireNonNull(accountType, "accountType is required");
        amount = amount != null ? amount : BigDecimal.ZERO;
        subLines = subLines != null ? List.copyOf(subLines) : Collections.emptyList();
    }

    /**
     * Creates a non-summary account line without child lines.
     *
     * @param accountId The account identifier.
     * @param accountCode The account code.
     * @param accountName The account display name.
     * @param accountType The account category.
     * @param normalSide The account's normal balance side.
     * @param contra Whether the account is a contra account.
     * @param parentId The parent account identifier.
     * @param depthLevel The line's depth in the account hierarchy.
     * @param amount The amount represented by the line.
     * @return A leaf statement line.
     */
    public static StatementLine leaf(
            String accountId,
            String accountCode,
            String accountName,
            AccountType accountType,
            NormalSide normalSide,
            boolean contra,
            String parentId,
            int depthLevel,
            BigDecimal amount
    ) {
        return new StatementLine(
                accountId,
                accountCode,
                accountName,
                accountType,
                normalSide,
                contra,
                parentId,
                depthLevel,
                false,
                amount,
                Collections.emptyList()
        );
    }
}