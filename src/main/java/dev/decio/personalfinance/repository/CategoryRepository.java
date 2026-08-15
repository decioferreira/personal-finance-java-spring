package dev.decio.personalfinance.repository;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUser(User user);

    Optional<Category> findByUserAndName(User user, String name);
}
