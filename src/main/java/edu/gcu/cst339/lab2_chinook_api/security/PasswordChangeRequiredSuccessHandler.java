package edu.gcu.cst339.lab2_chinook_api.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

import edu.gcu.cst339.lab2_chinook_api.user.User;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Post-authentication handling for form login. Spring Security calls this
 * after the username and password have been accepted.
 *
 * <p>If the user's {@code passwordChangeRequired} flag is set, the handler
 * marks the session with {@link PasswordChangeRequiredFilter#SESSION_FLAG}
 * and sends the user to {@code /change-password}. Otherwise it behaves like
 * Spring Security's default: it returns the user to the page they originally
 * asked for, or to {@code /}.</p>
 */
public class PasswordChangeRequiredSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final SavedRequestAwareAuthenticationSuccessHandler defaultHandler;

    /**
     * Creates the handler.
     *
     * @param userRepository used to read the logged-in user's password-change flag
     */
    public PasswordChangeRequiredSuccessHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.defaultHandler = new SavedRequestAwareAuthenticationSuccessHandler();
        this.defaultHandler.setDefaultTargetUrl("/");
    }

    /**
     * Sends a flagged user to the password-change page, or continues normally.
     *
     * @param request the login request
     * @param response the login response
     * @param authentication the successful authentication
     * @throws IOException if the redirect cannot be written
     * @throws ServletException if the default handler fails
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        boolean mustChange = userRepository.findByUsername(authentication.getName())
                .map(User::isPasswordChangeRequired)
                .orElse(false);

        if (mustChange) {
            request.getSession().setAttribute(PasswordChangeRequiredFilter.SESSION_FLAG, Boolean.TRUE);
            response.sendRedirect(request.getContextPath() + "/change-password");
            return;
        }
        defaultHandler.onAuthenticationSuccess(request, response, authentication);
    }
}