package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlySummaryCalculatorTest {

    private final MonthlySummaryCalculator calculator = new MonthlySummaryCalculator();

    private final User user = new User("alice@example.com", "hashed-password");
    private final Category food = new Category(user, "Food");
    private final Category transport = new Category(user, "Transport");

    private SpendingEntry entry(Category category, String amount) {
        return new SpendingEntry(user, category, LocalDate.of(2026, 8, 15), new BigDecimal(amount), "test");
    }

    @Test
    void noSpendingAndNoIncomeYieldsAllZeros() {
        MonthlySummary summary = calculator.calculate(List.of(), Optional.empty());

        assertThat(summary.income()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.totalSpending()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.remaining()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.spendingByCategory()).isEmpty();
    }

    @Test
    void incomeButNoSpendingLeavesFullIncomeRemaining() {
        MonthlySummary summary = calculator.calculate(List.of(), Optional.of(new BigDecimal("2500.00")));

        assertThat(summary.totalSpending()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.remaining()).isEqualByComparingTo("2500.00");
    }

    @Test
    void spendingGreaterThanIncomeYieldsNegativeRemaining() {
        List<SpendingEntry> entries = List.of(entry(food, "3000.00"));

        MonthlySummary summary = calculator.calculate(entries, Optional.of(new BigDecimal("2500.00")));

        assertThat(summary.totalSpending()).isEqualByComparingTo("3000.00");
        assertThat(summary.remaining()).isEqualByComparingTo("-500.00");
    }

    @Test
    void computesTotalSpendingAndRemainingAcrossCategories() {
        List<SpendingEntry> entries = List.of(
                entry(food, "320.50"),
                entry(food, "0.20"),
                entry(transport, "85.20"));

        MonthlySummary summary = calculator.calculate(entries, Optional.of(new BigDecimal("2500.00")));

        assertThat(summary.totalSpending()).isEqualByComparingTo("405.90");
        assertThat(summary.remaining()).isEqualByComparingTo("2094.10");
    }

    @Test
    void groupsSpendingByCategoryName() {
        List<SpendingEntry> entries = List.of(
                entry(food, "320.50"),
                entry(food, "10.00"),
                entry(transport, "85.20"));

        MonthlySummary summary = calculator.calculate(entries, Optional.empty());

        assertThat(summary.spendingByCategory())
                .hasSize(2)
                .hasEntrySatisfying("Food", amount -> assertThat(amount).isEqualByComparingTo("330.50"))
                .hasEntrySatisfying("Transport", amount -> assertThat(amount).isEqualByComparingTo("85.20"));
    }
}
