package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SpendingEntryRepository extends JpaRepository<SpendingEntry, Long> {

    // JOIN FETCH loads the category in the same query: callers (the dashboard's
    // category totals, and the spending list template) always need it, and
    // spring.jpa.open-in-view=false means a plain lazy @ManyToOne would throw
    // LazyInitializationException once this method's transaction has closed.
    @Query("SELECT se FROM SpendingEntry se JOIN FETCH se.category WHERE se.user = :user")
    List<SpendingEntry> findByUser(@Param("user") User user);

    @Query("SELECT se FROM SpendingEntry se JOIN FETCH se.category WHERE se.user = :user "
            + "AND se.date BETWEEN :startInclusive AND :endInclusive")
    List<SpendingEntry> findByUserAndDateBetween(
            @Param("user") User user,
            @Param("startInclusive") LocalDate startInclusive,
            @Param("endInclusive") LocalDate endInclusive);
}
