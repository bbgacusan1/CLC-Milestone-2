package edu.gcu.cst339.lab2_chinook_api.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import edu.gcu.cst339.lab2_chinook_api.security.DatabaseUserDetailsService;
import edu.gcu.cst339.lab2_chinook_api.security.SecurityConfig;
import edu.gcu.cst339.lab2_chinook_api.user.UserRepository;

@WebMvcTest(HomeController.class)
@Import({SecurityConfig.class, DatabaseUserDetailsService.class})
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void homePageRendersWithSharedNavbar() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("Login")))
                .andExpect(content().string(containsString("Register")))
                .andExpect(content().string(containsString("User Admin")));
    }
}