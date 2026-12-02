package com.ledger_core.ledger_core.v2.accounts.api;

import java.util.List;

/**
 * A node in the hierarchical chart of accounts.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public record AccountTreeNode(
        AccountResponse account,
        List<AccountTreeNode> children
) {
}