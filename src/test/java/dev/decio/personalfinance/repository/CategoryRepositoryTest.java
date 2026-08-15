package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    private User persistUser(String email) {
        return userRepository.saveAndFlush(new User(email, "hashed-password"));
    }

    @Test
    void savesACategoryWithGeneratedIdAndTimestamp() {
        User user = persistUser("alice@example.com");

        Category saved = categoryRepository.saveAndFlush(new Category(user, "Food"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUser().getId()).isEqualTo(user.getId());
        assertThat(saved.getName()).isEqualTo("Food");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void rejectsDuplicateCategoryNameForSameUser() {
        User user = persistUser("bob@example.com");
        categoryRepository.saveAndFlush(new Category(user, "Food"));

        Category duplicate = new Category(user, "Food");

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsSameCategoryNameForDifferentUsers() {
        User first = persistUser("carol@example.com");
        User second = persistUser("dave@example.com");
        categoryRepository.saveAndFlush(new Category(first, "Food"));

        Category sameNameOtherUser = categoryRepository.saveAndFlush(new Category(second, "Food"));

        assertThat(sameNameOtherUser.getId()).isNotNull();
    }

    @Test
    void findsCategoriesForAUser() {
        User user = persistUser("erin@example.com");
        User otherUser = persistUser("frank@example.com");
        categoryRepository.saveAndFlush(new Category(user, "Food"));
        categoryRepository.saveAndFlush(new Category(user, "Transport"));
        categoryRepository.saveAndFlush(new Category(otherUser, "Food"));

        assertThat(categoryRepository.findByUser(user))
                .extracting(Category::getName)
                .containsExactlyInAnyOrder("Food", "Transport");
    }
}
