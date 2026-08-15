package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
import dev.decio.personalfinance.repository.SpendingEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class SpendingEntryService {

    private final SpendingEntryRepository spendingEntryRepository;
    private final CategoryRepository categoryRepository;

    public SpendingEntryService(
            SpendingEntryRepository spendingEntryRepository, CategoryRepository categoryRepository) {
        this.spendingEntryRepository = spendingEntryRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<SpendingEntry> listForUser(User user) {
        return spendingEntryRepository.findByUser(user);
    }

    public SpendingEntry get(User user, Long entryId) {
        return getOwnedEntry(user, entryId);
    }

    public SpendingEntry create(
            User user, LocalDate date, BigDecimal amount, String description, Long categoryId) {
        Category category = getOwnedCategory(user, categoryId);
        return spendingEntryRepository.save(new SpendingEntry(user, category, date, amount, description));
    }

    public void update(
            User user, Long entryId, LocalDate date, BigDecimal amount, String description, Long categoryId) {
        SpendingEntry entry = getOwnedEntry(user, entryId);
        Category category = getOwnedCategory(user, categoryId);
        entry.update(date, amount, description, category);
    }

    public void delete(User user, Long entryId) {
        SpendingEntry entry = getOwnedEntry(user, entryId);
        spendingEntryRepository.delete(entry);
    }

    private SpendingEntry getOwnedEntry(User user, Long entryId) {
        SpendingEntry entry = spendingEntryRepository.findById(entryId)
                .orElseThrow(() -> new SpendingEntryNotFoundException(entryId));
        if (!entry.getUser().getId().equals(user.getId())) {
            throw new SpendingEntryNotFoundException(entryId);
        }
        return entry;
    }

    private Category getOwnedCategory(User user, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        if (!category.getUser().getId().equals(user.getId())) {
            throw new CategoryNotFoundException(categoryId);
        }
        return category;
    }
}
