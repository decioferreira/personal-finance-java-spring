package dev.decio.personalfinance.repository;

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
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesAUserWithGeneratedIdAndTimestamp() {
        User user = new User("alice@example.com", "hashed-password");

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed-password");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void rejectsDuplicateEmail() {
        userRepository.saveAndFlush(new User("bob@example.com", "hashed-password-1"));

        User duplicate = new User("bob@example.com", "hashed-password-2");

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsUserByEmail() {
        userRepository.saveAndFlush(new User("carol@example.com", "hashed-password"));

        assertThat(userRepository.findByEmail("carol@example.com")).isPresent();
        assertThat(userRepository.findByEmail("unknown@example.com")).isEmpty();
    }
}
