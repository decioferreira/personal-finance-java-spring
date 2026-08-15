package dev.decio.personalfinance.service;

import java.math.BigDecimal;
import java.util.Map;

public record MonthlySummary(
        BigDecimal income,
        BigDecimal totalSpending,
        BigDecimal remaining,
        Map<String, BigDecimal> spendingByCategory) {
}
