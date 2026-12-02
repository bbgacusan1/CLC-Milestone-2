package edu.gcu.cst339.lab2_chinook_api.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.gcu.cst339.lab2_chinook_api.security.PasswordChangeRequiredFilter;
import edu.gcu.cst339.lab2_chinook_api.user.UserRuleException;
import edu.gcu.cst339.lab2_chinook_api.user.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * Spring MVC controller for browser registration, the login page, and the
 * password-change form. All user rules live in {@link UserService}; this
 * class only handles form flow.
 *
 * <p>This controller only <em>renders</em> the login page. Spring Security
 * processes the login POST, checks the credentials against the database
 * and creates the authenticated session (see {@code SecurityConfig}).</p>
 *
 * <p>The password-change form always acts on the logged-in user, identified
 * by the authenticated {@link java.security.Principal}; it never trusts a
 * username sent from the browser. A successful change also clears the
 * forced-change flag set by {@code PasswordChangeRequiredSuccessHandler}.</p>
 */
@Controller
public class UserController {

    /** The one message shown for every failed login, so it never reveals which value was wrong. */
    static final String LOGIN_ERROR = "Invalid username or password";

    private final UserService userService;

    /**
     * Creates the controller.
     *
     * @param userService the user-management service
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Shows an empty registration form.
     *
     * @param model the Spring MVC model
     * @return the registration template
     */
    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        model.addAttribute("register", new RegistrationViewModel());
        return "register";
    }

    /**
     * Registers a new USER account, then redirects to the login page
     * (POST/Redirect/GET). Validation and rule errors redisplay the form.
     *
     * @param form the submitted registration data
     * @param bindingResult validation results for the form
     * @param redirectAttributes flash attributes for the redirect
     * @return the registration template on error, otherwise a redirect to login
     */
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("register") RegistrationViewModel form,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "register";
        }
        try {
            userService.register(form.getUsername(), form.getPassword(), form.getConfirmPassword());
        } catch (UserRuleException e) {
            switch (e.getReason()) {
                case DUPLICATE_USERNAME -> bindingResult.rejectValue("username", "duplicate", e.getMessage());
                case PASSWORD_MISMATCH -> bindingResult.rejectValue("confirmPassword", "mismatch", e.getMessage());
                default -> bindingResult.reject("registration.invalid", e.getMessage());
            }
            return "register";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Registration successful. Please log in.");
        return "redirect:/login";
    }

    /**
     * Shows the login form. Spring Security redirects here with
     * {@code ?error} after a failed login and with {@code ?logout} after
     * logging out. A failed login always shows {@link #LOGIN_ERROR}, whether
     * the username was unknown, the password was wrong, or the account is disabled.
     *
     * @param error present when the previous login attempt failed
     * @param logout present when the user has just logged out
     * @param model the Spring MVC model
     * @return the login template
     */
    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "error", required = false) String error,
                                @RequestParam(value = "logout", required = false) String logout,
                                Model model) {
        if (error != null) {
            model.addAttribute("loginError", LOGIN_ERROR);
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been logged out.");
        }
        return "login";
    }

    /**
     * Shows the password-change form. Spring Security only lets logged-in
     * users reach this page, so no login check is needed here.
     *
     * @param model the Spring MVC model
     * @return the change-password template
     */
    @GetMapping("/change-password")
    public String showChangePasswordForm(Model model) {
        model.addAttribute("passwordChange", new PasswordChangeViewModel());
        return "change-password";
    }

    /**
     * Changes the password of the logged-in user. The account is identified
     * by the authenticated {@link Principal}, never by a username sent from
     * the browser, so a user can only change their own password. On success
     * the forced-change flag is removed from the session and the user goes
     * home (POST/Redirect/GET).
     *
     * @param form the submitted password data
     * @param bindingResult validation results for the form
     * @param principal the logged-in user, supplied by Spring Security
     * @param session the HTTP session, used to clear the forced-change flag
     * @param redirectAttributes flash attributes for the redirect
     * @return the form on error, otherwise a redirect to the home page
     */
    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("passwordChange") PasswordChangeViewModel form,
                                 BindingResult bindingResult,
                                 Principal principal,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "change-password";
        }
        try {
            userService.changePassword(principal.getName(), form.getCurrentPassword(),
                    form.getNewPassword(), form.getConfirmPassword());
        } catch (UserRuleException e) {
            switch (e.getReason()) {
                case INVALID_CURRENT_PASSWORD ->
                        bindingResult.rejectValue("currentPassword", "incorrect", e.getMessage());
                case PASSWORD_MISMATCH ->
                        bindingResult.rejectValue("confirmPassword", "mismatch", e.getMessage());
                default -> bindingResult.reject("password.invalid", e.getMessage());
            }
            return "change-password";
        }
        session.removeAttribute(PasswordChangeRequiredFilter.SESSION_FLAG);
        redirectAttributes.addFlashAttribute("successMessage", "Your password has been changed.");
        return "redirect:/";
    }
}