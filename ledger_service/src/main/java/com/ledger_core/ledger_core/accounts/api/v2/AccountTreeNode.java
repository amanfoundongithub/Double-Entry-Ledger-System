package com.ledger_core.ledger_core.accounts.api.v2;

import java.util.List;

public record AccountTreeNode(
        AccountResponse account,
        List<AccountTreeNode> children
) {}