package dev.decio.personalfinance.controller;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.SpendingEntry;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
import dev.decio.personalfinance.repository.SpendingEntryRepository;
import dev.decio.personalfinance.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SpendingEntryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SpendingEntryRepository spendingEntryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User registerUser(String email) {
        return userRepository.saveAndFlush(new User(email, passwordEncoder.encode("secret123")));
    }

    private MockHttpSession loginAs(String email) throws Exception {
        var result = mockMvc.perform(SecurityMockMvcRequestBuilders.formLogin().user(email).password("secret123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void unauthenticatedRequestToSpendingRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/spending"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void authenticatedUserCanCreateAndListSpendingEntries() throws Exception {
        User user = registerUser("alice@example.com");
        Category food = categoryRepository.saveAndFlush(new Category(user, "Food"));
        MockHttpSession session = loginAs("alice@example.com");

        mockMvc.perform(post("/spending")
                        .session(session)
                        .param("date", "2026-08-14")
                        .param("amount", "23.50")
                        .param("description", "Lunch")
                        .param("categoryId", food.getId().toString())
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/spending"));

        mockMvc.perform(get("/spending").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("entries",
                        hasItem(hasProperty("description", is("Lunch")))));
    }

    @Test
    void userCannotCreateSpendingEntryInAnotherUsersCategory() throws Exception {
        User owner = registerUser("carol@example.com");
        registerUser("dave@example.com");
        Category othersCategory = categoryRepository.saveAndFlush(new Category(owner, "Food"));
        MockHttpSession attackerSession = loginAs("dave@example.com");

        mockMvc.perform(post("/spending")
                        .session(attackerSession)
                        .param("date", "2026-08-14")
                        .param("amount", "23.50")
                        .param("description", "Lunch")
                        .param("categoryId", othersCategory.getId().toString())
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());

        assertThat(spendingEntryRepository.findByUser(owner)).isEmpty();
    }

    @Test
    void userCannotEditOrDeleteAnotherUsersSpendingEntry() throws Exception {
        User owner = registerUser("erin@example.com");
        registerUser("frank@example.com");
        Category category = categoryRepository.saveAndFlush(new Category(owner, "Food"));
        SpendingEntry entry = spendingEntryRepository.saveAndFlush(
                new SpendingEntry(owner, category, LocalDate.of(2026, 8, 1), new BigDecimal("10.00"), "Coffee"));

        MockHttpSession attackerSession = loginAs("frank@example.com");

        mockMvc.perform(post("/spending/" + entry.getId())
                        .session(attackerSession)
                        .param("date", "2026-08-02")
                        .param("amount", "999.00")
                        .param("description", "Hacked")
                        .param("categoryId", category.getId().toString())
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/spending/" + entry.getId() + "/delete")
                        .session(attackerSession)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());

        SpendingEntry unchanged = spendingEntryRepository.findById(entry.getId()).orElseThrow();
        assertThat(unchanged.getDescription()).isEqualTo("Coffee");
        assertThat(unchanged.getAmount()).isEqualByComparingTo("10.00");
    }
}
