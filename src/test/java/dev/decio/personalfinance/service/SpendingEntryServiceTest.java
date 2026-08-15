package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
import dev.decio.personalfinance.repository.SpendingEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpendingEntryServiceTest {

    @Mock
    private SpendingEntryRepository spendingEntryRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private SpendingEntryService spendingEntryService;

    private final User user = withId(new User("alice@example.com", "hash"), 1L);
    private final User otherUser = withId(new User("bob@example.com", "hash"), 2L);
    private final Category category = withId(new Category(user, "Food"), 10L);

    @BeforeEach
    void setUp() {
        spendingEntryService = new SpendingEntryService(spendingEntryRepository, categoryRepository);
    }

    @Test
    void listsEntriesForUser() {
        List<SpendingEntry> entries = List.of(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"));
        when(spendingEntryRepository.findByUser(user)).thenReturn(entries);

        assertThat(spendingEntryService.listForUser(user)).isEqualTo(entries);
    }

    @Test
    void createsEntryForOwnedCategory() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));
        when(spendingEntryRepository.save(any(SpendingEntry.class))).thenAnswer(i -> i.getArgument(0));

        SpendingEntry created = spendingEntryService.create(
                user, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee", 10L);

        assertThat(created.getUser()).isEqualTo(user);
        assertThat(created.getCategory()).isEqualTo(category);
        assertThat(created.getAmount()).isEqualByComparingTo("10.00");
    }

    @Test
    void refusesToCreateEntryForAnotherUsersCategory() {
        Category othersCategory = withId(new Category(otherUser, "Food"), 20L);
        when(categoryRepository.findById(20L)).thenReturn(Optional.of(othersCategory));

        assertThatThrownBy(() -> spendingEntryService.create(
                        user, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee", 20L))
                .isInstanceOf(CategoryNotFoundException.class);

        verify(spendingEntryRepository, never()).save(any());
    }

    @Test
    void getsOwnedEntry() {
        SpendingEntry entry = withId(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"), 25L);
        when(spendingEntryRepository.findById(25L)).thenReturn(Optional.of(entry));

        assertThat(spendingEntryService.get(user, 25L)).isEqualTo(entry);
    }

    @Test
    void refusesToGetAnotherUsersEntry() {
        SpendingEntry othersEntry = withId(
                new SpendingEntry(otherUser, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"),
                26L);
        when(spendingEntryRepository.findById(26L)).thenReturn(Optional.of(othersEntry));

        assertThatThrownBy(() -> spendingEntryService.get(user, 26L))
                .isInstanceOf(SpendingEntryNotFoundException.class);
    }

    @Test
    void updatesOwnedEntry() {
        SpendingEntry entry = withId(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"), 30L);
        when(spendingEntryRepository.findById(30L)).thenReturn(Optional.of(entry));
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));

        spendingEntryService.update(
                user, 30L, LocalDate.of(2026, 8, 2), new BigDecimal("15.00"), "Lunch", 10L);

        assertThat(entry.getAmount()).isEqualByComparingTo("15.00");
        assertThat(entry.getDescription()).isEqualTo("Lunch");
    }

    @Test
    void refusesToUpdateAnotherUsersEntry() {
        SpendingEntry othersEntry = withId(
                new SpendingEntry(otherUser, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"),
                40L);
        when(spendingEntryRepository.findById(40L)).thenReturn(Optional.of(othersEntry));

        assertThatThrownBy(() -> spendingEntryService.update(
                        user, 40L, LocalDate.of(2026, 8, 2), new BigDecimal("15.00"), "Lunch", 10L))
                .isInstanceOf(SpendingEntryNotFoundException.class);
    }

    @Test
    void deletesOwnedEntry() {
        SpendingEntry entry = withId(
                new SpendingEntry(user, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"), 50L);
        when(spendingEntryRepository.findById(50L)).thenReturn(Optional.of(entry));

        spendingEntryService.delete(user, 50L);

        verify(spendingEntryRepository).delete(entry);
    }

    @Test
    void refusesToDeleteAnotherUsersEntry() {
        SpendingEntry othersEntry = withId(
                new SpendingEntry(otherUser, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"),
                60L);
        when(spendingEntryRepository.findById(60L)).thenReturn(Optional.of(othersEntry));

        assertThatThrownBy(() -> spendingEntryService.delete(user, 60L))
                .isInstanceOf(SpendingEntryNotFoundException.class);

        verify(spendingEntryRepository, never()).delete(any(SpendingEntry.class));
    }

    private static <T> T withId(T entity, Long id) {
        try {
            var field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
            return entity;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
