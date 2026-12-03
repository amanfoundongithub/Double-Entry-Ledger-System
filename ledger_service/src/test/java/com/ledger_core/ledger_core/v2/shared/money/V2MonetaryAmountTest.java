package com.ledger_core.ledger_core.v2.shared.money;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class V2MonetaryAmountTest {

    @Test
    void roundsAndCalculatesAmountsIndependentlyOfV1() {
        MonetaryAmount rounded = MonetaryAmount.of("2.505");
        MonetaryAmount total = rounded.add(MonetaryAmount.of("10.00"));

        assertEquals(new BigDecimal("2.50"), rounded.value());
        assertEquals(new BigDecimal("12.50"), total.value());
        assertEquals(2, MonetaryAmount.SCALE);
    }
}
