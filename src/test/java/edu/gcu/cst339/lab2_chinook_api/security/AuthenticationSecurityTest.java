package edu.gcu.cst339.lab2_chinook_api.security;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.gcu.cst339.lab2_chinook_api.user.Role;
import edu.gcu.cst339.lab2_chinook_api.user.User;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;
import edu.gcu.cst339.lab2_chinook_api.user.UserService;
import edu.gcu.cst339.lab2_chinook_api.web.UserController;

/**
 * User Stories 1 and 2: database-backed authentication through the real
 * Spring Security filter chain, with BCrypt-hashed stored passwords. The
 * repository is mocked, so these tests exercise {@link SecurityConfig} and
 * {@link DatabaseUserDetailsService} without a database.
 */
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, DatabaseUserDetailsService.class})
class AuthenticationSecurityTest {

    /** Stored passwords are BCrypt hashes, exactly as they are in the users table. */
    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserService userService;

    /** Spring Security 7 also adds a FACTOR_PASSWORD authority, so check membership, not equality. */
    private static void assertHasAuthority(Authentication auth, String authority) {
        assertTrue(AuthorityUtils.authorityListToSet(auth.getAuthorities()).contains(authority),
                () -> "expected authority " + authority + " in " + auth.getAuthorities());
    }

    @BeforeEach
    void setUp() {
        User sam = new User("sam", ENCODER.encode("pw1"));
        User admin = new User("boss", ENCODER.encode("pw2"));
        admin.setRole(Role.ADMIN);
        User disabled = new User("gone", ENCODER.encode("pw3"));
        disabled.setEnabled(false);
        User legacy = new User("legacy", "pw4");   // plain text, as before the migration
        when(userRepository.findByUsername("sam")).thenReturn(Optional.of(sam));
        when(userRepository.findByUsername("boss")).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername("gone")).thenReturn(Optional.of(disabled));
        when(userRepository.findByUsername("legacy")).thenReturn(Optional.of(legacy));
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());
    }

    @Test
    void unmigratedPlainTextPasswordNoLongerLogsIn() throws Exception {
        // Why the migration script is required: BCrypt cannot match a plain-text stored value.
        mockMvc.perform(formLogin("/login").user("legacy").password("pw4"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void submittingTheStoredHashAsThePasswordFails() throws Exception {
        // Knowing the hash is not the same as knowing the password.
        String storedHash = userRepository.findByUsername("sam").orElseThrow().getPassword();
        mockMvc.perform(formLogin("/login").user("sam").password(storedHash))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void validUserLogsInWithUserAuthority() throws Exception {
        mockMvc.perform(formLogin("/login").user("sam").password("pw1"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("sam")
                        .withAuthentication(a -> assertHasAuthority(a, "USER")));
    }

    @Test
    void adminLogsInWithAdminAuthority() throws Exception {
        mockMvc.perform(formLogin("/login").user("boss").password("pw2"))
                .andExpect(authenticated().withUsername("boss")
                        .withAuthentication(a -> assertHasAuthority(a, "ADMIN")));
    }

    @Test
    void wrongPasswordFailsWithGenericError() throws Exception {
        mockMvc.perform(formLogin("/login").user("sam").password("wrong"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void unknownUserFailsWithSameGenericError() throws Exception {
        mockMvc.perform(formLogin("/login").user("ghost").password("pw1"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void disabledUserFailsWithSameGenericError() throws Exception {
        mockMvc.perform(formLogin("/login").user("gone").password("pw3"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void loginPostWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/login").param("username", "sam").param("password", "pw1"))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void loginPostWithCsrfTokenIsHandledBySpringSecurity() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "sam").param("password", "pw1"))
                .andExpect(authenticated().withUsername("sam"));
    }

    @Test
    void publicPagesAreOpenToAnonymousVisitors() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void anonymousBrowserIsRedirectedToCustomLoginPage() throws Exception {
        mockMvc.perform(get("/change-password").accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousApiClientGets401() throws Exception {
        mockMvc.perform(get("/api/artists").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiClientWithBadBasicCredentialsGets401() throws Exception {
        mockMvc.perform(get("/api/artists").with(httpBasic("sam", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiClientWithValidBasicCredentialsIsAuthenticated() throws Exception {
        // No API controller is loaded in this slice, so 404 proves the request got past security.
        mockMvc.perform(get("/api/artists").with(httpBasic("sam", "pw1")))
                .andExpect(status().isNotFound())
                .andExpect(authenticated().withUsername("sam"));
    }
}