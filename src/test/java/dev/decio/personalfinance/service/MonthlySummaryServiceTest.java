package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.MonthlyIncomeRepository;
import dev.decio.personalfinance.repository.SpendingEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonthlySummaryServiceTest {

    @Mock
    private SpendingEntryRepository spendingEntryRepository;

    @Mock
    private MonthlyIncomeRepository monthlyIncomeRepository;

    @Test
    void queriesTheFullTargetMonthAndCombinesIncomeWithSpending() {
        MonthlySummaryService realService = new MonthlySummaryService(
                spendingEntryRepository, monthlyIncomeRepository, new MonthlySummaryCalculator());

        User user = new User("alice@example.com", "hashed-password");
        Category food = new Category(user, "Food");
        YearMonth august = YearMonth.of(2026, 8);

        List<SpendingEntry> entries = List.of(
                new SpendingEntry(user, food, LocalDate.of(2026, 8, 1), new BigDecimal("320.50"), "Groceries"));
        when(spendingEntryRepository.findByUserAndDateBetween(
                        eq(user), eq(LocalDate.of(2026, 8, 1)), eq(LocalDate.of(2026, 8, 31))))
                .thenReturn(entries);
        when(monthlyIncomeRepository.findByUserAndMonth(user, august))
                .thenReturn(Optional.of(new MonthlyIncome(user, august, new BigDecimal("2500.00"))));

        MonthlySummary summary = realService.summarize(user, august);

        verify(spendingEntryRepository)
                .findByUserAndDateBetween(user, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));
        assertThat(summary.income()).isEqualByComparingTo("2500.00");
        assertThat(summary.totalSpending()).isEqualByComparingTo("320.50");
        assertThat(summary.remaining()).isEqualByComparingTo("2179.50");
    }

    @Test
    void treatsMissingIncomeRecordAsZeroIncome() {
        MonthlySummaryService realService = new MonthlySummaryService(
                spendingEntryRepository, monthlyIncomeRepository, new MonthlySummaryCalculator());

        User user = new User("bob@example.com", "hashed-password");
        YearMonth august = YearMonth.of(2026, 8);
        when(spendingEntryRepository.findByUserAndDateBetween(eq(user), eq(LocalDate.of(2026, 8, 1)), eq(LocalDate.of(2026, 8, 31))))
                .thenReturn(List.of());
        when(monthlyIncomeRepository.findByUserAndMonth(user, august)).thenReturn(Optional.empty());

        MonthlySummary summary = realService.summarize(user, august);

        assertThat(summary.income()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.remaining()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
