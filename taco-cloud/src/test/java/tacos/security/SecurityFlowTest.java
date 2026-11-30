package tacos.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class SecurityFlowTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  public void unauthenticatedUser_RedirectedToLogin() throws Exception {
    mockMvc.perform(get("/design"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));

    mockMvc.perform(get("/cart"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
  }

  @Test
  public void registerAndLogin_Success() throws Exception {
    mockMvc.perform(post("/register")
            .with(csrf())
            .param("username", "alice")
            .param("password", "secret123")
            .param("fullname", "Alice Wonder")
            .param("street", "123 Main St")
            .param("city", "Bangkok")
            .param("state", "BK")
            .param("zip", "10110")
            .param("phone", "081-234-5678"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));

    mockMvc.perform(formLogin("/login")
            .user("alice")
            .password("secret123"))
        .andExpect(authenticated().withUsername("alice").withRoles("USER"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/design"));
  }

  @Test
  public void loginWithWrongPassword_Fails() throws Exception {
    mockMvc.perform(formLogin("/login")
            .user("unknown")
            .password("wrongpass"))
        .andExpect(unauthenticated())
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?error"));
  }
}