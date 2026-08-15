package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.MonthlyIncomeRepository;
import dev.decio.personalfinance.repository.SpendingEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
public class MonthlySummaryService {

    private final SpendingEntryRepository spendingEntryRepository;
    private final MonthlyIncomeRepository monthlyIncomeRepository;
    private final MonthlySummaryCalculator calculator;

    public MonthlySummaryService(
            SpendingEntryRepository spendingEntryRepository,
            MonthlyIncomeRepository monthlyIncomeRepository,
            MonthlySummaryCalculator calculator) {
        this.spendingEntryRepository = spendingEntryRepository;
        this.monthlyIncomeRepository = monthlyIncomeRepository;
        this.calculator = calculator;
    }

    public MonthlySummary summarize(User user, YearMonth month) {
        List<SpendingEntry> entries = spendingEntryRepository.findByUserAndDateBetween(
                user, month.atDay(1), month.atEndOfMonth());

        Optional<BigDecimal> income = monthlyIncomeRepository.findByUserAndMonth(user, month)
                .map(MonthlyIncome::getAmount);

        return calculator.calculate(entries, income);
    }
}
