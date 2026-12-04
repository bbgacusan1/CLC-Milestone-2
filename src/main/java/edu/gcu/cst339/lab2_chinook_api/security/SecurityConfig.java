package edu.gcu.cst339.lab2_chinook_api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;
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

    /** Creates the configuration. Spring instantiates this class at startup. */
    public SecurityConfig() {
    }

    /**
     * Builds the security filter chain. After login, Users who must change their
     * password are held on /change-password until they do. POST /logout ends the 
     * session.
     *
     * @param http the Spring Security HTTP builder
     * @param userRepository used by the login success handler to read the password-change flag
     * @return the configured filter chain
     * @throws Exception if the configuration cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepository userRepository)
            throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                // Only the "ADMIN" authority may reach /admin/**.
                // Rules are checked top to bottom and the first match wins, so this
                // must stay ABOVE anyRequest(), or the broader rule would catch it first.
                .requestMatchers("/admin/**").hasAuthority("ADMIN")
                // Swagger UI and the OpenAPI JSON: any logged-in USER or ADMIN
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                    .hasAnyAuthority("USER", "ADMIN")
                // REST API: reads for USER and ADMIN, everything else ADMIN only
                .requestMatchers(HttpMethod.GET, "/api/**").hasAnyAuthority("USER", "ADMIN")
                .requestMatchers("/api/**").hasAuthority("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(new PasswordChangeRequiredSuccessHandler(userRepository))
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll())
            .httpBasic(Customizer.withDefaults())
            .addFilterAfter(new PasswordChangeRequiredFilter(), AuthorizationFilter.class)
            // REST clients send JSON without a browser CSRF token; browser forms keep CSRF protection.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
        return http.build();
    }

    /**
     * BCrypt password encoder. Spring Security uses it to check login
     * passwords, and {@code UserService} uses it to hash passwords before
     * saving them. Each hash includes a random salt, so hashing the same
     * password twice gives different strings, but {@code matches} still works.
     *
     * @return the BCrypt password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}