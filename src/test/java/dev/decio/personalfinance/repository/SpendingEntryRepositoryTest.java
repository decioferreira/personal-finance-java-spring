package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SpendingEntryRepositoryTest {

    @Autowired
    private SpendingEntryRepository spendingEntryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesASpendingEntryWithGeneratedIdAndTimestamp() {
        User user = userRepository.saveAndFlush(new User("alice@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));

        SpendingEntry entry = new SpendingEntry(
                user, category, LocalDate.of(2026, 8, 14), new BigDecimal("23.50"), "Lunch");
        SpendingEntry saved = spendingEntryRepository.saveAndFlush(entry);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUser().getId()).isEqualTo(user.getId());
        assertThat(saved.getCategory().getId()).isEqualTo(category.getId());
        assertThat(saved.getDate()).isEqualTo(LocalDate.of(2026, 8, 14));
        assertThat(saved.getAmount()).isEqualByComparingTo("23.50");
        assertThat(saved.getDescription()).isEqualTo("Lunch");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void preservesExactDecimalAmountAfterReload() {
        User user = userRepository.saveAndFlush(new User("precision@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Shopping"));
        BigDecimal trickyAmount = new BigDecimal("1234.56");

        SpendingEntry saved = spendingEntryRepository.saveAndFlush(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), trickyAmount, "Gadget"));
        Long id = saved.getId();

        // Force a real round trip through JDBC rather than reading from the persistence context cache.
        entityManager.clear();

        SpendingEntry reloaded = spendingEntryRepository.findById(id).orElseThrow();
        assertThat(reloaded.getAmount()).isEqualByComparingTo(trickyAmount);
    }

    @Test
    void reloadedAmountKeepsTwoDecimalPlacesForDisplay() {
        // SQLite's NUMERIC-affinity storage silently converts "320.50" to the REAL
        // value 320.5, and its own value-to-text rendering (used when Hibernate reads
        // the column back) drops the trailing zero - so isEqualByComparingTo above can
        // pass while the value still displays wrong ("320.5" instead of "320.50").
        User user = userRepository.saveAndFlush(new User("ivan@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));

        SpendingEntry saved = spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 8, 1), "Lunch"));
        Long id = saved.getId();
        entityManager.clear();

        SpendingEntry reloaded = spendingEntryRepository.findById(id).orElseThrow();
        assertThat(reloaded.getAmount().scale()).isEqualTo(2);
        assertThat(reloaded.getAmount().toPlainString()).isEqualTo("10.00");
    }

    @Test
    void rejectsNonPositiveAmount() {
        User user = userRepository.saveAndFlush(new User("bob@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));

        SpendingEntry zeroAmount = new SpendingEntry(
                user, category, LocalDate.of(2026, 8, 1), BigDecimal.ZERO, "Free sample");

        assertThatThrownBy(() -> spendingEntryRepository.saveAndFlush(zeroAmount))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsEntriesForAUser() {
        User user = userRepository.saveAndFlush(new User("carol@example.com", "hashed-password"));
        User otherUser = userRepository.saveAndFlush(new User("dave@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));
        Category otherCategory = categoryRepository.saveAndFlush(new Category(otherUser, "Food"));

        spendingEntryRepository.saveAndFlush(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"));
        spendingEntryRepository.saveAndFlush(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 2), new BigDecimal("20.00"), "Lunch"));
        spendingEntryRepository.saveAndFlush(new SpendingEntry(
                otherUser, otherCategory, LocalDate.of(2026, 8, 1), new BigDecimal("30.00"), "Dinner"));

        assertThat(spendingEntryRepository.findByUser(user))
                .extracting(SpendingEntry::getDescription)
                .containsExactlyInAnyOrder("Coffee", "Lunch");
    }

    @Test
    void findsEntriesWithinDateRangeInclusiveOfBoundariesButNotAdjacentMonths() {
        User user = userRepository.saveAndFlush(new User("frank@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));

        spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 7, 31), "Last day of July"));
        spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 8, 1), "First day of August"));
        spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 8, 15), "Mid August"));
        spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 8, 31), "Last day of August"));
        spendingEntryRepository.saveAndFlush(
                entry(user, category, LocalDate.of(2026, 9, 1), "First day of September"));

        assertThat(spendingEntryRepository.findByUserAndDateBetween(
                        user, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31)))
                .extracting(SpendingEntry::getDescription)
                .containsExactlyInAnyOrder("First day of August", "Mid August", "Last day of August");
    }

    @Test
    void updatingFieldsPersistsAfterReload() {
        User user = userRepository.saveAndFlush(new User("grace@example.com", "hashed-password"));
        Category food = categoryRepository.saveAndFlush(new Category(user, "Food"));
        Category transport = categoryRepository.saveAndFlush(new Category(user, "Transport"));

        SpendingEntry saved = spendingEntryRepository.saveAndFlush(
                entry(user, food, LocalDate.of(2026, 8, 1), "Lunch"));
        Long id = saved.getId();

        saved.update(LocalDate.of(2026, 8, 2), new BigDecimal("42.00"), "Taxi", transport);
        spendingEntryRepository.saveAndFlush(saved);
        entityManager.clear();

        SpendingEntry reloaded = spendingEntryRepository.findById(id).orElseThrow();
        assertThat(reloaded.getDate()).isEqualTo(LocalDate.of(2026, 8, 2));
        assertThat(reloaded.getAmount()).isEqualByComparingTo("42.00");
        assertThat(reloaded.getDescription()).isEqualTo("Taxi");
        assertThat(reloaded.getCategory().getId()).isEqualTo(transport.getId());
    }

    @Test
    void loadedEntriesHaveCategoryEagerlyInitialized() {
        // With spring.jpa.open-in-view=false, the Hibernate session behind a repository
        // call closes as soon as the call returns. A caller (e.g. the dashboard's
        // category-total calculation, or a Thymeleaf template) that then lazily
        // accesses entry.getCategory() outside any transaction gets a
        // LazyInitializationException, not a clean fetch - it doesn't fail here in
        // @DataJpaTest because the whole test method shares one open session, which is
        // exactly why this needs an explicit initialization check rather than relying
        // on "it didn't throw" in a test.
        User user = userRepository.saveAndFlush(new User("henry@example.com", "hashed-password"));
        Category category = categoryRepository.saveAndFlush(new Category(user, "Food"));
        spendingEntryRepository.saveAndFlush(entry(user, category, LocalDate.of(2026, 8, 1), "Coffee"));
        entityManager.clear();

        SpendingEntry loaded = spendingEntryRepository.findByUser(user).get(0);

        assertThat(org.hibernate.Hibernate.isInitialized(loaded.getCategory())).isTrue();
    }

    private SpendingEntry entry(User user, Category category, LocalDate date, String description) {
        return new SpendingEntry(user, category, date, new BigDecimal("10.00"), description);
    }
}
