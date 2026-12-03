package edu.gcu.cst339.lab2_chinook_api.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import edu.gcu.cst339.lab2_chinook_api.user.UserRuleException.Reason;

/**
 * Unit tests for Story 5 (least-privilege registration). The repository is a
 * Mockito mock, so no database is used. The encoder is a real BCrypt encoder
 * so the tests prove an actual hash is stored.
 */
class UserServiceRegistrationTest {

    private UserRepository userRepository;   // fake repository (no database)
    private PasswordEncoder passwordEncoder; // real BCrypt encoder
    private UserService userService;         // the class under test

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);          // create the fake repository
        passwordEncoder = new BCryptPasswordEncoder();        // real encoder, same as production
        userService = new UserService(userRepository, passwordEncoder); // inject both (constructor injection)
        // When the service calls save(), hand back the same object it was given
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registerAlwaysCreatesUserRole() {
        // Act: register a normal account
        User saved = userService.register("newuser", "secret123", "secret123");

        // Assert: the server assigned USER, never ADMIN
        assertEquals(Role.USER, saved.getRole());
    }

    @Test
    void registerStoresBcryptHashNotPlainText() {
        // Act: register, then capture the exact User object handed to save()
        userService.register("newuser", "secret123", "secret123");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String stored = captor.getValue().getPassword();

        // Assert: stored value is not the plain password, looks like BCrypt ($2...), and still matches
        assertNotEquals("secret123", stored);
        assertTrue(stored.startsWith("$2"));
        assertTrue(passwordEncoder.matches("secret123", stored));
    }

    @Test
    void duplicateUsernameIsRejectedAndNothingIsSaved() {
        // Arrange: pretend the username already exists
        when(userRepository.existsByUsername("taken")).thenReturn(true);

        // Act + Assert: registration fails with the duplicate-username reason
        UserRuleException ex = assertThrows(UserRuleException.class,
                () -> userService.register("taken", "secret123", "secret123"));
        assertEquals(Reason.DUPLICATE_USERNAME, ex.getReason());

        // Assert: nothing was written to the database
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void mismatchedPasswordsAreRejectedBeforeSaving() {
        UserRuleException ex = assertThrows(UserRuleException.class,
                () -> userService.register("newuser", "secret123", "different"));
        assertEquals(Reason.PASSWORD_MISMATCH, ex.getReason());
        verify(userRepository, never()).save(any(User.class));
    }
}