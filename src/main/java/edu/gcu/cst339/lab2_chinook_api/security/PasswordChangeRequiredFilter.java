package edu.gcu.cst339.lab2_chinook_api.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Keeps a user who must change their password on the password-change page.
 *
 * <p>{@link PasswordChangeRequiredSuccessHandler} sets {@link #SESSION_FLAG}
 * in the session when a flagged user logs in. While that flag is present,
 * every request except the password-change page, logout and the error page
 * is redirected to {@code /change-password}. {@code UserController} removes
 * the flag after a successful change.</p>
 *
 * <p>This class is deliberately not a Spring bean: {@code SecurityConfig}
 * adds it to the security filter chain itself. Annotating it with
 * {@code @Component} would make Spring Boot register it a second time as a
 * plain servlet filter.</p>
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    /** Session attribute present while the logged-in user must change their password. */
    public static final String SESSION_FLAG = "PASSWORD_CHANGE_REQUIRED";

    /** Paths a flagged user may still reach. */
    private static final Set<String> ALLOWED_PATHS = Set.of("/change-password", "/logout", "/error");

    /** Creates the filter. */
    public PasswordChangeRequiredFilter() {
    }

    /**
     * Redirects a flagged user to the password-change page, or lets the
     * request continue.
     *
     * @param request the current request
     * @param response the current response
     * @param filterChain the rest of the filter chain
     * @throws ServletException if a later filter fails
     * @throws IOException if the redirect cannot be written
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean mustChange = session != null && Boolean.TRUE.equals(session.getAttribute(SESSION_FLAG));

        if (mustChange && !ALLOWED_PATHS.contains(path)) {
            response.sendRedirect(request.getContextPath() + "/change-password");
            return;
        }
        filterChain.doFilter(request, response);
    }
}