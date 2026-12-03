package edu.gcu.cst339.lab2_chinook_api.security;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import edu.gcu.cst339.lab2_chinook_api.user.User;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;
import edu.gcu.cst339.lab2_chinook_api.user.UserService;
import edu.gcu.cst339.lab2_chinook_api.web.UserController;

/**
 * User Story 3: authenticated browser session, logout, forced password
 * change, and a password change tied to the logged-in user. Runs through
 * the real Spring Security filter chain with a mocked repository.
 */
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, DatabaseUserDetailsService.class})
class PasswordChangeFlowSecurityTest {

    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder();
    private static final String FLAG = PasswordChangeRequiredFilter.SESSION_FLAG;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserService userService;

    @BeforeEach
    void setUp() {
        User sam = new User("sam", ENCODER.encode("pw1"));
        User temp = new User("temp", ENCODER.encode("pw2"));
        temp.setPasswordChangeRequired(true);
        when(userRepository.findByUsername("sam")).thenReturn(Optional.of(sam));
        when(userRepository.findByUsername("temp")).thenReturn(Optional.of(temp));
    }

    private MockHttpSession flaggedSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(FLAG, Boolean.TRUE);
        return session;
    }

    // ---------- Session ----------

    @Test
    void successfulLoginCreatesAuthenticatedSession() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login").user("sam").password("pw1"))
                .andExpect(authenticated().withUsername("sam"))
                .andReturn();

        assertNotNull(result.getRequest().getSession(false));
    }

    // ---------- Forced password change ----------

    @Test
    void normalUserGoesHomeAfterLogin() throws Exception {
        mockMvc.perform(formLogin("/login").user("sam").password("pw1"))
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttributeDoesNotExist(FLAG));
    }

    @Test
    void flaggedUserIsSentToChangePasswordAfterLogin() throws Exception {
        mockMvc.perform(formLogin("/login").user("temp").password("pw2"))
                .andExpect(authenticated().withUsername("temp"))
                .andExpect(redirectedUrl("/change-password"))
                .andExpect(request().sessionAttribute(FLAG, Boolean.TRUE));
    }

    @Test
    void flaggedUserCannotBrowseElsewhere() throws Exception {
        mockMvc.perform(get("/").with(user("temp")).session(flaggedSession()))
                .andExpect(redirectedUrl("/change-password"));
        // The user needs the ADMIN authority so the request passes the admin rule
        // and reaches the forced-change filter.
        mockMvc.perform(get("/admin/users")
                        .with(user("temp").authorities(new SimpleGrantedAuthority("ADMIN")))
                        .session(flaggedSession()))
                .andExpect(redirectedUrl("/change-password"));
    }

    @Test
    void flaggedUserCanOpenChangePasswordPage() throws Exception {
        mockMvc.perform(get("/change-password").with(user("temp")).session(flaggedSession()))
                .andExpect(status().isOk())
                .andExpect(view().name("change-password"));
    }

    @Test
    void successfulChangeClearsFlagAndGoesHome() throws Exception {
        MockHttpSession session = flaggedSession();

        mockMvc.perform(post("/change-password").with(user("temp")).with(csrf()).session(session)
                        .param("currentPassword", "pw2")
                        .param("newPassword", "brand-new")
                        .param("confirmPassword", "brand-new"))
                .andExpect(redirectedUrl("/"));

        verify(userService).changePassword("temp", "pw2", "brand-new", "brand-new");
        assertNull(session.getAttribute(FLAG));
    }

    // ---------- Identity comes from the Principal ----------

    @Test
    void passwordChangeUsesLoggedInUserNotSubmittedUsername() throws Exception {
        mockMvc.perform(post("/change-password").with(user("sam")).with(csrf())
                        .param("username", "temp")          // tampered field is ignored
                        .param("currentPassword", "pw1")
                        .param("newPassword", "new")
                        .param("confirmPassword", "new"))
                .andExpect(redirectedUrl("/"));

        verify(userService).changePassword("sam", "pw1", "new", "new");
        verify(userService, never()).changePassword(eq("temp"), any(), any(), any());
    }

    // ---------- Anonymous access ----------

    @Test
    void anonymousCannotOpenChangePasswordPage() throws Exception {
        mockMvc.perform(get("/change-password").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousCannotSubmitPasswordChange() throws Exception {
        mockMvc.perform(post("/change-password").with(csrf()).accept(MediaType.TEXT_HTML)
                        .param("currentPassword", "x")
                        .param("newPassword", "y")
                        .param("confirmPassword", "y"))
                .andExpect(redirectedUrl("/login"));

        verify(userService, never()).changePassword(any(), any(), any(), any());
    }

    // ---------- Logout ----------

    @Test
    void logoutEndsSessionAndClearsCookie() throws Exception {
        MvcResult login = mockMvc.perform(formLogin("/login").user("sam").password("pw1")).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        // A browser (Accept: text/html) is redirected; a non-browser client gets 204 No Content.
        mockMvc.perform(post("/logout").with(csrf()).session(session).accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated())
                .andExpect(cookie().maxAge("JSESSIONID", 0));

        assertTrue(session.isInvalid());
    }

    @Test
    void logoutWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/logout").with(user("sam")))
                .andExpect(status().isForbidden());
    }
}
