package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.MonthlyIncomeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Optional;

@Service
public class MonthlyIncomeService {

    private final MonthlyIncomeRepository monthlyIncomeRepository;

    public MonthlyIncomeService(MonthlyIncomeRepository monthlyIncomeRepository) {
        this.monthlyIncomeRepository = monthlyIncomeRepository;
    }

    public MonthlyIncome setIncome(User user, YearMonth month, BigDecimal amount) {
        return monthlyIncomeRepository.findByUserAndMonth(user, month)
                .map(existing -> {
                    existing.updateAmount(amount);
                    return existing;
                })
                .orElseGet(() -> monthlyIncomeRepository.save(new MonthlyIncome(user, month, amount)));
    }

    public Optional<MonthlyIncome> get(User user, YearMonth month) {
        return monthlyIncomeRepository.findByUserAndMonth(user, month);
    }
}
