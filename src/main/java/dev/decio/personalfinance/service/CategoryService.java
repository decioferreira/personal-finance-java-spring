package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> listForUser(User user) {
        return categoryRepository.findByUser(user);
    }

    public Category create(User user, String name) {
        if (categoryRepository.findByUserAndName(user, name).isPresent()) {
            throw new DuplicateCategoryNameException(name);
        }
        return categoryRepository.save(new Category(user, name));
    }

    public void delete(User user, Long categoryId) {
        Category category = getOwned(user, categoryId);
        try {
            categoryRepository.delete(category);
            categoryRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new CategoryInUseException(category.getName());
        }
    }

    private Category getOwned(User user, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        if (!category.getUser().getId().equals(user.getId())) {
            // Reported as "not found" rather than "forbidden" so we don't confirm
            // to a caller that a category with this id exists for another user.
            throw new CategoryNotFoundException(categoryId);
        }
        return category;
    }
}
