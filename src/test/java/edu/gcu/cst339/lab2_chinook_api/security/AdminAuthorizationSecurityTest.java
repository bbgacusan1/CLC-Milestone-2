package edu.gcu.cst339.lab2_chinook_api.security;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;
import edu.gcu.cst339.lab2_chinook_api.user.UserService;
import edu.gcu.cst339.lab2_chinook_api.web.AdminUserController;

/**
 * User Story 4: /admin/** is restricted to the ADMIN authority. Requests run
 * through the real Spring Security filter chain; the repository and service
 * are mocked. Both allowed and denied cases are tested, because an ADMIN
 * success alone would not prove that other users are blocked.
 */
@WebMvcTest(AdminUserController.class)
@Import({SecurityConfig.class, DatabaseUserDetailsService.class})
class AdminAuthorizationSecurityTest {

    @Autowired
    private MockMvc mockMvc; // sends fake HTTP requests through the security filter chain

    @MockitoBean
    private UserRepository userRepository; // needed by the security beans, no real database

    @MockitoBean
    private UserService userService; // fake service so we can check whether it was reached

    // Helper: the stored role is granted as an authority with exactly this name
    private static SimpleGrantedAuthority authority(String name) {
        return new SimpleGrantedAuthority(name);
    }

    // ---------- Anonymous visitor ----------

    @Test
    void anonymousCannotOpenAdministration() throws Exception {
        // Not logged in: Spring Security sends browsers to the login page
        mockMvc.perform(get("/admin/users").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousCannotSubmitAdministrativeChange() throws Exception {
        mockMvc.perform(post("/admin/users/5/role").with(csrf()).accept(MediaType.TEXT_HTML)
                        .param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login"));

        // The request was stopped before it reached the controller and service
        verify(userService, never()).updateRole(any(), any());
    }

    // ---------- Authenticated USER ----------

    @Test
    void userCannotOpenAdministration() throws Exception {
        // Logged in but lacks the ADMIN authority: 403 Forbidden (not a login redirect)
        mockMvc.perform(get("/admin/users").with(user("bob").authorities(authority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotChangeRolesDirectly() throws Exception {
        // Even with a valid CSRF token, a direct POST from a USER is refused
        mockMvc.perform(post("/admin/users/5/role")
                        .with(user("bob").authorities(authority("USER"))).with(csrf())
                        .param("role", "ADMIN"))
                .andExpect(status().isForbidden());

        verify(userService, never()).updateRole(any(), any());
    }

    @Test
    void userCannotDisableAccountsDirectly() throws Exception {
        mockMvc.perform(post("/admin/users/5/enabled")
                        .with(user("bob").authorities(authority("USER"))).with(csrf())
                        .param("enabled", "false"))
                .andExpect(status().isForbidden());

        verify(userService, never()).setEnabled(any(), anyBoolean());
    }

    // ---------- Authenticated ADMIN ----------

    @Test
    void adminCanOpenAdministration() throws Exception {
        mockMvc.perform(get("/admin/users").with(user("root").authorities(authority("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-users"));
    }

    @Test
    void adminCanChangeRoles() throws Exception {
        mockMvc.perform(post("/admin/users/5/role")
                        .with(user("root").authorities(authority("ADMIN"))).with(csrf())
                        .param("role", "USER"))
                .andExpect(redirectedUrl("/admin/users"));

        // The request reached the service
        verify(userService).updateRole(5L, "USER");
    }
}