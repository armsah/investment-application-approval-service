package com.investment.approval;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ApprovalPolicyTest {

    @ParameterizedTest
    @CsvSource({
        "0.01,1",
        "1000,1",
        "1000.01,2",
        "2000,2",
        "2000.01,3",
        "5500,6"
    })
    void roundsUpAtEveryStartedThousand(
            String amount, int expected) {

        assertEquals(
            expected,
            ApprovalPolicy.requiredApprovers(
                new BigDecimal(amount))
        );
    }

    @Test
    void rejectsNonPositive() {

        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovalPolicy.requiredApprovers(
                BigDecimal.ZERO)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> ApprovalPolicy.requiredApprovers(
                BigDecimal.ONE.negate())
        );
    }
}