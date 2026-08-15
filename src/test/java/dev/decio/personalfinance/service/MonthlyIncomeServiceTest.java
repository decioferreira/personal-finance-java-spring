package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.MonthlyIncomeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonthlyIncomeServiceTest {

    @Mock
    private MonthlyIncomeRepository monthlyIncomeRepository;

    private MonthlyIncomeService monthlyIncomeService;

    private final User user = new User("alice@example.com", "hash");

    @BeforeEach
    void setUp() {
        monthlyIncomeService = new MonthlyIncomeService(monthlyIncomeRepository);
    }

    @Test
    void createsIncomeWhenNoneExistsForTheMonth() {
        YearMonth august = YearMonth.of(2026, 8);
        when(monthlyIncomeRepository.findByUserAndMonth(user, august)).thenReturn(Optional.empty());
        when(monthlyIncomeRepository.save(any(MonthlyIncome.class))).thenAnswer(i -> i.getArgument(0));

        MonthlyIncome result = monthlyIncomeService.setIncome(user, august, new BigDecimal("2500.00"));

        assertThat(result.getAmount()).isEqualByComparingTo("2500.00");
        assertThat(result.getMonth()).isEqualTo(august);
    }

    @Test
    void updatesExistingIncomeForTheMonthInstesadOfCreatingASecondRecord() {
        YearMonth august = YearMonth.of(2026, 8);
        MonthlyIncome existing = new MonthlyIncome(user, august, new BigDecimal("2000.00"));
        when(monthlyIncomeRepository.findByUserAndMonth(user, august)).thenReturn(Optional.of(existing));

        monthlyIncomeService.setIncome(user, august, new BigDecimal("2500.00"));

        assertThat(existing.getAmount()).isEqualByComparingTo("2500.00");
        verify(monthlyIncomeRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void getForUserAndMonthReturnsEmptyWhenNoIncomeRecorded() {
        YearMonth august = YearMonth.of(2026, 8);
        when(monthlyIncomeRepository.findByUserAndMonth(user, august)).thenReturn(Optional.empty());

        assertThat(monthlyIncomeService.get(user, august)).isEmpty();
    }
}
