package ma.nexmart.cart.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import ma.nexmart.cart.application.CartService;
import ma.nexmart.chassis.security.ResourceServerAutoConfiguration;
import ma.nexmart.chassis.web.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(CartController.class)
@Import({ApiExceptionHandler.class, ResourceServerAutoConfiguration.class})
class CartControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean CartService carts;
  @MockitoBean JwtDecoder jwtDecoder;

  @Test
  void the_cart_requires_a_token_then_the_customer_role() throws Exception {
    mvc.perform(get("/api/v1/carts/me")).andExpect(status().isUnauthorized());
    mvc.perform(
            get("/api/v1/carts/me")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void a_customer_fills_the_cart() throws Exception {
    when(carts.setQuantity(any(), any(), anyInt())).thenReturn(Map.of(1L, 2));

    mvc.perform(putQuantity(2))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].quantity").value(2));
  }

  @Test
  void refuses_a_quantity_outside_1_to_10() throws Exception {
    mvc.perform(putQuantity(0)).andExpect(status().isBadRequest());
    mvc.perform(putQuantity(11)).andExpect(status().isBadRequest());
  }

  private static MockHttpServletRequestBuilder putQuantity(int quantity) {
    return put("/api/v1/carts/me/items/1")
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{ \"quantity\": " + quantity + " }");
  }
}
