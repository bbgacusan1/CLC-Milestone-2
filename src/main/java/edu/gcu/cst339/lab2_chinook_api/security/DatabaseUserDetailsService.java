package edu.gcu.cst339.lab2_chinook_api.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.gcu.cst339.lab2_chinook_api.user.User;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;

/**
 * Bridges the application {@link User} entity to Spring Security. Spring
 * Security calls {@link #loadUserByUsername(String)} during form or HTTP
 * Basic login, then compares the submitted password with the stored BCrypt hash
 * using the configured {@code PasswordEncoder}.
 *
 * <p>The stored role ({@code USER} or {@code ADMIN}) is granted as an
 * authority with exactly the same name, so security rules use
 * {@code hasAuthority("ADMIN")}, not {@code hasRole}. The {@code enabled}
 * column maps to {@link UserDetails#isEnabled()}, so disabled accounts are
 * rejected by Spring Security.</p>
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Creates the service.
     *
     * @param userRepository the repository holding application users
     */
    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Loads a user from the PostgreSQL {@code users} table.
     *
     * @param username the submitted username
     * @return the Spring Security view of the user
     * @throws UsernameNotFoundException if no user has that username; Spring
     *         Security reports this as the same generic "bad credentials"
     *         failure as a wrong password
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String name = username == null ? "" : username.trim();
        User user = userRepository.findByUsername(name)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username or password"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(new SimpleGrantedAuthority(user.getRole().name()))
                .disabled(!user.isEnabled())
                .build();
    }
}