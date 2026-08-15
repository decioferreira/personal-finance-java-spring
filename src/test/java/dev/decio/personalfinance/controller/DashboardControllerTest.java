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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardControllerTest {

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
    void unauthenticatedRequestRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void dashboardShowsIncomeSpendingAndRemainingForSelectedMonth() throws Exception {
        User user = registerUser("alice@example.com");
        Category food = categoryRepository.saveAndFlush(new Category(user, "Food"));
        spendingEntryRepository.saveAndFlush(
                new SpendingEntry(user, food, LocalDate.of(2026, 8, 14), new BigDecimal("320.50"), "Groceries"));
        MockHttpSession session = loginAs("alice@example.com");

        mockMvc.perform(post("/income")
                        .session(session)
                        .param("month", "2026-08")
                        .param("amount", "2500.00")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/").session(session).param("month", "2026-08"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("income", org.hamcrest.Matchers.comparesEqualTo(new BigDecimal("2500.00"))))
                .andExpect(model().attribute("totalSpending", org.hamcrest.Matchers.comparesEqualTo(new BigDecimal("320.50"))))
                .andExpect(model().attribute("remaining", org.hamcrest.Matchers.comparesEqualTo(new BigDecimal("2179.50"))));
    }

    @Test
    void dashboardOnlyShowsTheAuthenticatedUsersData() throws Exception {
        User owner = registerUser("bob@example.com");
        registerUser("carol@example.com");
        Category food = categoryRepository.saveAndFlush(new Category(owner, "Food"));
        spendingEntryRepository.saveAndFlush(
                new SpendingEntry(owner, food, LocalDate.of(2026, 8, 14), new BigDecimal("500.00"), "Groceries"));

        MockHttpSession otherSession = loginAs("carol@example.com");

        mockMvc.perform(get("/").session(otherSession).param("month", "2026-08"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalSpending", org.hamcrest.Matchers.comparesEqualTo(BigDecimal.ZERO)));
    }
}
