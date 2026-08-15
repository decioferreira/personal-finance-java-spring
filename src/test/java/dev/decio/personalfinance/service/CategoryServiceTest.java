package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    private CategoryService categoryService;

    private final User user = withId(new User("alice@example.com", "hash"), 1L);
    private final User otherUser = withId(new User("bob@example.com", "hash"), 2L);

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository);
    }

    @Test
    void listsCategoriesForUser() {
        List<Category> categories = List.of(new Category(user, "Food"));
        when(categoryRepository.findByUser(user)).thenReturn(categories);

        assertThat(categoryService.listForUser(user)).isEqualTo(categories);
    }

    @Test
    void createsCategoryForUser() {
        when(categoryRepository.findByUserAndName(user, "Food")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Category created = categoryService.create(user, "Food");

        assertThat(created.getUser()).isEqualTo(user);
        assertThat(created.getName()).isEqualTo("Food");
    }

    @Test
    void rejectsDuplicateCategoryName() {
        when(categoryRepository.findByUserAndName(user, "Food"))
                .thenReturn(Optional.of(new Category(user, "Food")));

        assertThatThrownBy(() -> categoryService.create(user, "Food"))
                .isInstanceOf(DuplicateCategoryNameException.class);

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void deletesOwnedCategory() {
        Category category = withId(new Category(user, "Food"), 10L);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));

        categoryService.delete(user, 10L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void refusesToDeleteAnotherUsersCategory() {
        Category othersCategory = withId(new Category(otherUser, "Food"), 20L);
        when(categoryRepository.findById(20L)).thenReturn(Optional.of(othersCategory));

        assertThatThrownBy(() -> categoryService.delete(user, 20L))
                .isInstanceOf(CategoryNotFoundException.class);

        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void throwsWhenDeletingANonExistentCategory() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(user, 99L))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void wrapsForeignKeyViolationAsCategoryInUse() {
        Category category = withId(new Category(user, "Food"), 10L);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));
        doThrow(new DataIntegrityViolationException("FK violation")).when(categoryRepository).flush();

        assertThatThrownBy(() -> categoryService.delete(user, 10L))
                .isInstanceOf(CategoryInUseException.class);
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
