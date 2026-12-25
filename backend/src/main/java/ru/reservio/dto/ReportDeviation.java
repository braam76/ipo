package ru.reservio.dto;

import java.math.BigDecimal;
import java.math.MathContext;

public record ReportDeviation(long id, String name, String unit, BigDecimal norm, BigDecimal actual,
                              BigDecimal withoutNorm, BigDecimal total, BigDecimal delta, BigDecimal percent) {
    public static BigDecimal delta(BigDecimal norm, BigDecimal actual) {
        return norm == null ? null : actual.subtract(norm);
    }

    public static BigDecimal percent(BigDecimal norm, BigDecimal delta) {
        return norm == null || norm.signum() == 0 ? null
            : delta.movePointRight(2).divide(norm, MathContext.DECIMAL128);
    }
}
