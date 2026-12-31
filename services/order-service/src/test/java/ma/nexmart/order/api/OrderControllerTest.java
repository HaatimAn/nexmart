package ma.nexmart.order.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.nexmart.chassis.security.ResourceServerAutoConfiguration;
import ma.nexmart.chassis.web.ApiExceptionHandler;
import ma.nexmart.chassis.web.DependencyUnavailableException;
import ma.nexmart.order.application.OrderQueries;
import ma.nexmart.order.application.PlaceOrderUseCase;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderLine;
import ma.nexmart.order.domain.OrderRepository;
import ma.nexmart.order.domain.ProductSnapshot;
import ma.nexmart.order.domain.ShippingAddress;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(OrderController.class)
@Import({ApiExceptionHandler.class, ResourceServerAutoConfiguration.class})
class OrderControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean PlaceOrderUseCase placeOrder;
  @MockitoBean OrderRepository orders;
  @MockitoBean OrderQueries queries;
  @MockitoBean JwtDecoder jwtDecoder;

  @Test
  void ordering_requires_a_token_then_the_customer_role() throws Exception {
    mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(body(1)))
        .andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/orders").with(as("VENDOR", "vendeur-1")))
        .andExpect(status().isForbidden());
  }

  @Test
  void accepts_an_order_with_202_and_a_location() throws Exception {
    Order order = pendingOrder();
    when(placeOrder.place(any())).thenReturn(order);

    mvc.perform(postOrder(1))
        .andExpect(status().isAccepted())
        .andExpect(header().string("Location", "/api/v1/orders/" + order.getId()))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.total.amount").value("1200.00"));
  }

  @Test
  void refuses_a_quantity_above_10_with_a_problem_json() throws Exception {
    mvc.perform(postOrder(11))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
  }

  @Test
  void requires_an_idempotency_key() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .with(as("CUSTOMER", "client-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(1)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void answers_503_when_the_catalog_is_down() throws Exception {
    when(placeOrder.place(any()))
        .thenThrow(new DependencyUnavailableException("catalog-service", null));

    mvc.perform(postOrder(1)).andExpect(status().isServiceUnavailable());
  }

  @Test
  void hides_the_order_of_another_customer_behind_a_404() throws Exception {
    UUID id = UUID.randomUUID();
    when(orders.findByIdAndCustomerId(id, "client-2")).thenReturn(Optional.empty());

    mvc.perform(get("/api/v1/orders/{id}", id).with(as("CUSTOMER", "client-2")))
        .andExpect(status().isNotFound());
  }

  private static JwtRequestPostProcessor as(String role, String userId) {
    return jwt()
        .jwt(token -> token.subject(userId))
        .authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }

  private static MockHttpServletRequestBuilder postOrder(int quantity) {
    return post("/api/v1/orders")
        .header("Idempotency-Key", UUID.randomUUID())
        .with(as("CUSTOMER", "client-1"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(body(quantity));
  }

  private static String body(int quantity) {
    return """
        {
          "lines": [ { "productId": 1, "quantity": %d } ],
          "paymentToken": "tok_ok",
          "shippingAddress": {
            "fullName": "Sara Test", "street": "1 rue A", "city": "Oujda",
            "postalCode": "60000", "phone": "+212600000000"
          }
        }
        """
        .formatted(quantity);
  }

  private static Order pendingOrder() {
    var snapshot = new ProductSnapshot(1L, 7L, "Tapis", new BigDecimal("1200.00"));
    return Order.place(
        new Customer("client-1", "sara@example.ma"),
        List.of(new OrderLine(snapshot, 1)),
        new ShippingAddress("Sara Test", "1 rue A", "Oujda", "60000", "+212600000000"));
  }
}
