package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SpendingEntryRepository extends JpaRepository<SpendingEntry, Long> {

    List<SpendingEntry> findByUser(User user);

    List<SpendingEntry> findByUserAndDateBetween(User user, LocalDate startInclusive, LocalDate endInclusive);
}
