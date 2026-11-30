package tacos.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tacos.data.IngredientRepository;

import tacos.Ingredient;
import tacos.Ingredient.Type;
import tacos.Taco;
import tacos.TacoOrder;
import tacos.User;
import tacos.data.UserRepository;
import tacos.security.SecurityConfig;


@WebMvcTest(CartController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "testuser", roles = "USER")
public class CartControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private IngredientRepository ingredientRepository;

  @MockitoBean
  private UserRepository userRepository;

  private TacoOrder populatedOrder;

  @BeforeEach
  public void setup() {
    Ingredient flourTortilla = new Ingredient("FLTO", "Flour Tortilla", Type.WRAP, new BigDecimal("1.50"));
    Ingredient groundBeef = new Ingredient("GRBF", "Ground Beef", Type.PROTEIN, new BigDecimal("2.50"));
    Ingredient cheddar = new Ingredient("CHED", "Cheddar", Type.CHEESE, new BigDecimal("1.00"));

    Taco taco1 = new Taco();
    taco1.setName("Classic Beef Taco");
    taco1.setIngredients(List.of(flourTortilla, groundBeef)); // 4.00

    Taco taco2 = new Taco();
    taco2.setName("Cheesy Taco");
    taco2.setIngredients(List.of(flourTortilla, cheddar)); // 2.50

    populatedOrder = new TacoOrder();
    populatedOrder.addTaco(taco1);
    populatedOrder.addTaco(taco2);
  }

  User testUser = new User("testuser", "pw", "Test User", "Street", "City", "ST", "12345", "123456");

  @Test
  public void showCart_EmptyOrder() throws Exception {
    mockMvc.perform(get("/cart")
        .with(user(testUser)))
        .andExpect(status().isOk())
        .andExpect(view().name("cart"))
        .andExpect(model().attributeExists("tacoOrder"))
        .andExpect(content().string(containsString("Your cart is currently empty.")));
  }

  @Test
  public void showCart_WithTacosInSession() throws Exception {
    mockMvc.perform(get("/cart")
        .with(user(testUser))
        .sessionAttr("tacoOrder", populatedOrder))
        .andExpect(status().isOk())
        .andExpect(view().name("cart"))
        .andExpect(content().string(containsString("Classic Beef Taco")))
        .andExpect(content().string(containsString("Cheesy Taco")))
        .andExpect(content().string(containsString("6.50")));
  }

  @Test
  public void removeTaco_ValidIndex() throws Exception {
    mockMvc.perform(post("/cart/remove")
            .with(user(testUser))
            .with(csrf())
            .param("index", "0")
            .sessionAttr("tacoOrder", populatedOrder))
        .andExpect(status().is3xxRedirection())
        .andExpect(header().string("Location", "/cart"));

    assertThat(populatedOrder.getTacos()).hasSize(1);
    assertThat(populatedOrder.getTacos().get(0).getName()).isEqualTo("Cheesy Taco");
    assertThat(populatedOrder.getTotalPrice()).isEqualByComparingTo(new BigDecimal("2.50"));
  }

  @Test
  public void removeTaco_OutOfBoundsIndex() throws Exception {
    mockMvc.perform(post("/cart/remove")
            .with(user(testUser))
            .with(csrf())
            .param("index", "99")
            .sessionAttr("tacoOrder", populatedOrder))
        .andExpect(status().is3xxRedirection())
        .andExpect(header().string("Location", "/cart"));

    assertThat(populatedOrder.getTacos()).hasSize(2);
  }
}