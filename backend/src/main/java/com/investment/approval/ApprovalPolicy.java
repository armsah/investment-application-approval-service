package com.investment.approval;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ApprovalPolicy {

    private ApprovalPolicy() {}

    public static int requiredApprovers(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");

        return amount.divide(
                BigDecimal.valueOf(1000),
                0,
                RoundingMode.CEILING
        ).intValueExact();
    }
}