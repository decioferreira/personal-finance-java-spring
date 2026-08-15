package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.MonthlyIncome;
import dev.decio.personalfinance.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MonthlyIncomeRepositoryTest {

    @Autowired
    private MonthlyIncomeRepository monthlyIncomeRepository;

    @Autowired
    private UserRepository userRepository;

    private User persistUser(String email) {
        return userRepository.saveAndFlush(new User(email, "hashed-password"));
    }

    @Test
    void savesAMonthlyIncomeWithGeneratedIdAndTimestamp() {
        User user = persistUser("alice@example.com");

        MonthlyIncome saved = monthlyIncomeRepository.saveAndFlush(
                new MonthlyIncome(user, YearMonth.of(2026, 8), new BigDecimal("2500.00")));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUser().getId()).isEqualTo(user.getId());
        assertThat(saved.getMonth()).isEqualTo(YearMonth.of(2026, 8));
        assertThat(saved.getAmount()).isEqualByComparingTo("2500.00");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void rejectsDuplicateMonthForSameUser() {
        User user = persistUser("bob@example.com");
        monthlyIncomeRepository.saveAndFlush(
                new MonthlyIncome(user, YearMonth.of(2026, 8), new BigDecimal("2500.00")));

        MonthlyIncome duplicate = new MonthlyIncome(user, YearMonth.of(2026, 8), new BigDecimal("3000.00"));

        assertThatThrownBy(() -> monthlyIncomeRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsSameMonthForDifferentUsers() {
        User first = persistUser("carol@example.com");
        User second = persistUser("dave@example.com");
        monthlyIncomeRepository.saveAndFlush(
                new MonthlyIncome(first, YearMonth.of(2026, 8), new BigDecimal("2500.00")));

        MonthlyIncome saved = monthlyIncomeRepository.saveAndFlush(
                new MonthlyIncome(second, YearMonth.of(2026, 8), new BigDecimal("1800.00")));

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void findsIncomeForUserAndMonth() {
        User user = persistUser("erin@example.com");
        monthlyIncomeRepository.saveAndFlush(
                new MonthlyIncome(user, YearMonth.of(2026, 8), new BigDecimal("2500.00")));

        assertThat(monthlyIncomeRepository.findByUserAndMonth(user, YearMonth.of(2026, 8)))
                .isPresent()
                .get()
                .extracting(MonthlyIncome::getAmount)
                .satisfies(amount -> assertThat((BigDecimal) amount).isEqualByComparingTo("2500.00"));

        assertThat(monthlyIncomeRepository.findByUserAndMonth(user, YearMonth.of(2026, 7))).isEmpty();
    }
}
