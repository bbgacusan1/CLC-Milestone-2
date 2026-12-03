package edu.gcu.cst339.lab2_chinook_api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import edu.gcu.cst339.lab2_chinook_api.user.Role;
import edu.gcu.cst339.lab2_chinook_api.user.User;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;

/** Unit tests for the User-to-UserDetails mapping in {@link DatabaseUserDetailsService}. */
@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    private Set<String> authorities(UserDetails details) {
        return AuthorityUtils.authorityListToSet(details.getAuthorities());
    }

    @Test
    void mapsUserRoleToUserAuthorityWithoutRolePrefix() {
        when(userRepository.findByUsername("sam")).thenReturn(Optional.of(new User("sam", "pw")));

        UserDetails details = new DatabaseUserDetailsService(userRepository).loadUserByUsername("sam");

        assertEquals("sam", details.getUsername());
        assertEquals("pw", details.getPassword());
        assertEquals(Set.of("USER"), authorities(details));
        assertTrue(details.isEnabled());
    }

    @Test
    void mapsAdminRoleToAdminAuthority() {
        User admin = new User("boss", "pw");
        admin.setRole(Role.ADMIN);
        when(userRepository.findByUsername("boss")).thenReturn(Optional.of(admin));

        UserDetails details = new DatabaseUserDetailsService(userRepository).loadUserByUsername("boss");

        assertEquals(Set.of("ADMIN"), authorities(details));
        assertFalse(details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch(a -> a.startsWith("ROLE_")));
    }

    @Test
    void disabledFlagIsCarriedIntoUserDetails() {
        User disabled = new User("gone", "pw");
        disabled.setEnabled(false);
        when(userRepository.findByUsername("gone")).thenReturn(Optional.of(disabled));

        assertFalse(new DatabaseUserDetailsService(userRepository).loadUserByUsername("gone").isEnabled());
    }

    @Test
    void unknownUserThrowsGenericMessage() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        UsernameNotFoundException e = assertThrows(UsernameNotFoundException.class,
                () -> new DatabaseUserDetailsService(userRepository).loadUserByUsername("ghost"));
        assertEquals("Invalid username or password", e.getMessage());
    }
}