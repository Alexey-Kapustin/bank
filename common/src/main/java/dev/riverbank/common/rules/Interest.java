package dev.riverbank.common.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Interest {
    private Interest() {}

    /** Simple ACT/365 interest in major currency units, rounded once at the end of the period. */
    public static BigDecimal calculate(BigDecimal principal, int annualPercent, long days) {
        return principal
                .multiply(BigDecimal.valueOf(annualPercent))
                .multiply(BigDecimal.valueOf(days))
                .divide(BigDecimal.valueOf(36_500), 2, RoundingMode.HALF_UP);
    }
}
