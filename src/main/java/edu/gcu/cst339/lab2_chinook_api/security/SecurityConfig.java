package edu.gcu.cst339.lab2_chinook_api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration. The filter chain defined here runs before
 * the {@code DispatcherServlet}, so every browser and REST request is
 * checked before any controller sees it.
 *
 * <p>Browser users log in through the existing Thymeleaf page at
 * {@code /login}; the page only renders the form and Spring Security
 * processes the POST. API clients such as Postman may send HTTP Basic
 * credentials. Both paths load users through {@link DatabaseUserDetailsService}.</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** Pages anyone may open without logging in. */
    private static final String[] PUBLIC_PATHS = {
            "/", "/login", "/register", "/error", "/index.html", "/favicon.ico"
    };

    /**
     * Builds the security filter chain.
     *
     * @param http the Spring Security HTTP builder
     * @return the configured filter chain
     * @throws Exception if the configuration cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", false)
                .failureUrl("/login?error")
                .permitAll())
            .httpBasic(Customizer.withDefaults())
            // REST clients send JSON without a browser CSRF token; browser forms keep CSRF protection.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
        return http.build();
    }

    /**
     * Password encoder used to compare submitted passwords with stored ones.
     *
     * <p><strong>Temporary:</strong> existing accounts still hold plain-text
     * passwords, so this story keeps a no-op encoder to let them log in.
     * User Story 2 replaces this bean with {@code BCryptPasswordEncoder}.</p>
     *
     * @return the password encoder
     */
    @Bean
    @SuppressWarnings("deprecation")
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }
}