package com.ledger_core.ledger_core.v2.templates.domain;

public enum TemplateAllocationType {
    /** Exact fixed monetary figure specified in the template. */
    FIXED,
    /** Calculated as a percentage (0.01% - 100.00%) of the total transaction amount. */
    PERCENT,
    /** Dynamically computes the remainder amount required to balance total Debits = total Credits. */
    BALANCING
}