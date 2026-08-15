package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.SpendingEntry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Pure computation over already-fetched entries. Sums are done with BigDecimal
 * in Java rather than SQL SUM(), since SQLite has no arbitrary-precision decimal
 * type and evaluates SQL-side aggregates as IEEE754 doubles internally.
 */
@Component
public class MonthlySummaryCalculator {

    public MonthlySummary calculate(List<SpendingEntry> entries, Optional<BigDecimal> income) {
        BigDecimal totalSpending = entries.stream()
                .map(SpendingEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> spendingByCategory = entries.stream()
                .collect(Collectors.groupingBy(
                        entry -> entry.getCategory().getName(),
                        Collectors.reducing(BigDecimal.ZERO, SpendingEntry::getAmount, BigDecimal::add)));

        BigDecimal incomeAmount = income.orElse(BigDecimal.ZERO);
        BigDecimal remaining = incomeAmount.subtract(totalSpending);

        return new MonthlySummary(incomeAmount, totalSpending, remaining, spendingByCategory);
    }
}
