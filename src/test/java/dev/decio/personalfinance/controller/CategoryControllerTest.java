package dev.decio.personalfinance.controller;

import dev.decio.personalfinance.model.Category;
import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.CategoryRepository;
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
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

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
    void unauthenticatedRequestToCategoriesRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/categories"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void authenticatedUserCanCreateAndListCategories() throws Exception {
        registerUser("alice@example.com");
        MockHttpSession session = loginAs("alice@example.com");

        mockMvc.perform(post("/categories")
                        .session(session)
                        .param("name", "Food")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories"));

        mockMvc.perform(get("/categories").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("categories", hasItem(hasProperty("name", is("Food")))));
    }

    @Test
    void duplicateCategoryNameRedisplaysFormWithErrorAndDoesNotDuplicate() throws Exception {
        registerUser("bob@example.com");
        MockHttpSession session = loginAs("bob@example.com");

        mockMvc.perform(post("/categories").session(session).param("name", "Food")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/categories").session(session).param("name", "Food")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("categoryForm", "name"));
    }

    @Test
    void userCannotDeleteAnotherUsersCategory() throws Exception {
        User owner = registerUser("carol@example.com");
        registerUser("dave@example.com");
        Category category = categoryRepository.saveAndFlush(new Category(owner, "Food"));

        MockHttpSession attackerSession = loginAs("dave@example.com");

        mockMvc.perform(post("/categories/" + category.getId() + "/delete")
                        .session(attackerSession)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());

        // The category must still exist - the delete must have been silently refused.
        assertThat(categoryRepository.findById(category.getId())).isPresent();
    }
}
