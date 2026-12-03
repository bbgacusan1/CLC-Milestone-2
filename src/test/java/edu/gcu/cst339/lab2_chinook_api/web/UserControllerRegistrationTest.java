package edu.gcu.cst339.lab2_chinook_api.web;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import edu.gcu.cst339.lab2_chinook_api.user.UserRuleException;
import edu.gcu.cst339.lab2_chinook_api.user.UserRuleException.Reason;
import edu.gcu.cst339.lab2_chinook_api.user.UserService;

/** Unit tests for the registration handler in {@link UserController} (Story 5). */
class UserControllerRegistrationTest {

    private final UserService userService = mock(UserService.class); // fake service, no database
    private final UserController controller = new UserController(userService);

    /** Builds a valid registration form. */
    private RegistrationViewModel form() {
        RegistrationViewModel form = new RegistrationViewModel();
        form.setUsername("newuser");
        form.setPassword("secret123");
        form.setConfirmPassword("secret123");
        return form;
    }

    @Test
    void successfulRegistrationSendsOnlyThreeValuesToServiceAndRedirectsToLogin() {
        RegistrationViewModel form = form();
        BindingResult result = new BeanPropertyBindingResult(form, "register");

        String view = controller.register(form, result, new RedirectAttributesModelMap());

        assertEquals("redirect:/login", view);
        // The service receives username, password and confirmation only. There is no role
        // argument at all, so the browser has no way to influence the role.
        verify(userService).register("newuser", "secret123", "secret123");
    }

    @Test
    void registrationFormHasNoRoleProperty() {
        // A forged "role=ADMIN" request parameter can only bind if the form has a role property.
        // Prove that neither a role field nor a setRole method exists.
        assertThrows(NoSuchFieldException.class,
                () -> RegistrationViewModel.class.getDeclaredField("role"));
        boolean hasSetRole = Arrays.stream(RegistrationViewModel.class.getMethods())
                .anyMatch(m -> m.getName().equals("setRole"));
        assertTrue(!hasSetRole);
    }

    @Test
    void duplicateUsernameShowsErrorOnUsernameField() {
        when(userService.register(any(), any(), any()))
                .thenThrow(new UserRuleException(Reason.DUPLICATE_USERNAME, "Username is already taken"));
        RegistrationViewModel form = form();
        BindingResult result = new BeanPropertyBindingResult(form, "register");

        String view = controller.register(form, result, new RedirectAttributesModelMap());

        assertEquals("register", view); // stays on the form
        assertTrue(result.hasFieldErrors("username"));
    }

    @Test
    void mismatchedPasswordsShowErrorOnConfirmField() {
        when(userService.register(any(), any(), any()))
                .thenThrow(new UserRuleException(Reason.PASSWORD_MISMATCH, "Passwords do not match"));
        RegistrationViewModel form = form();
        BindingResult result = new BeanPropertyBindingResult(form, "register");

        String view = controller.register(form, result, new RedirectAttributesModelMap());

        assertEquals("register", view);
        assertTrue(result.hasFieldErrors("confirmPassword"));
    }
}
