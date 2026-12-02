package com.ledger_core.ledger_core.v2.accounts.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The type of an account in the ledger. Each account type has a default normal
 * side and belongs to a financial statement. This enum takes care of all such 
 * things.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public enum AccountType {

    ASSET(NormalSide.DEBIT,      FinancialStatement.BALANCE_SHEET),
    LIABILITY(NormalSide.CREDIT, FinancialStatement.BALANCE_SHEET),
    EQUITY(NormalSide.CREDIT,    FinancialStatement.BALANCE_SHEET),
    REVENUE(NormalSide.CREDIT,   FinancialStatement.INCOME_STATEMENT),
    EXPENSE(NormalSide.DEBIT,    FinancialStatement.INCOME_STATEMENT);

    /**
     * The financial statement on which an account type is reported.
     */
    public enum FinancialStatement {
        BALANCE_SHEET,
        INCOME_STATEMENT
    }

    private final NormalSide         normalSide;
    private final FinancialStatement financialStatement;

    AccountType(NormalSide normalSide, FinancialStatement financialStatement) {
        this.financialStatement = financialStatement;
        this.normalSide = normalSide;
    }

    /**
     * Gets the default normal side for this account type.
     *
     * @return The default normal side of the account type.
     */
    public NormalSide getDefaultNormalSide() {
        return normalSide;
    }

    /**
     * Gets the financial statement on which this account type is reported.
     *
     * @return The financial statement for the account type.
     */
    public FinancialStatement getStatement() {
        return financialStatement;
    }

    /**
     * Checks whether an entry side increases this account type.
     *
     * @param entrySide The side of the entry.
     * @return True if the entry side is the default normal side.
     */
    public boolean isIncreasing(NormalSide entrySide) {
        return this.normalSide == entrySide;
    }

    /**
     * Gets the sign of an entry for calculation purposes.
     *
     * @param entrySide The side of the entry.
     * @return The multiplier (+1/-1) representing the factor for calculation.
     */
    public int signFor(NormalSide entrySide) {
        return this.normalSide.signFor(entrySide);
    }

    /**
     * Checks whether this account type belongs to a permanent account
     * reported on the balance sheet.
     *
     * @return True if this is a balance sheet account type.
     */
    public boolean isPermanent() {
        return this.financialStatement == FinancialStatement.BALANCE_SHEET;
    }

    /**
     * Safely parses an account type from a string (case-insensitive).
     *
     * @param rawValue The account type string to parse.
     * @return The matching account type, or an empty optional when no match exists.
     */
    public static Optional<AccountType> fromString(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(type -> type.name().equalsIgnoreCase(rawValue.trim()))
                .findFirst();
    }

}
