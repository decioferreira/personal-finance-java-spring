package dev.decio.personalfinance.service;

import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserDetails principal;

    private CurrentUserService currentUserService;

    @BeforeEach
    void setUp() {
        currentUserService = new CurrentUserService(userRepository);
    }

    @Test
    void resolvesTheDomainUserForTheAuthenticatedPrincipal() {
        User user = new User("alice@example.com", "hash");
        when(principal.getUsername()).thenReturn("alice@example.com");
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        User resolved = currentUserService.resolve(principal);

        assertThat(resolved).isSameAs(user);
    }

    @Test
    void throwsWhenAuthenticatedPrincipalHasNoMatchingDomainUser() {
        when(principal.getUsername()).thenReturn("ghost@example.com");
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> currentUserService.resolve(principal))
                .isInstanceOf(IllegalStateException.class);
    }
}
