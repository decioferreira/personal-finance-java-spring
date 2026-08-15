package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.Optional;

public interface MonthlyIncomeRepository extends JpaRepository<MonthlyIncome, Long> {

    Optional<MonthlyIncome> findByUserAndMonth(User user, YearMonth month);
}
