package ma.nexmart.inventory.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import ma.nexmart.chassis.security.ResourceServerAutoConfiguration;
import ma.nexmart.chassis.web.ApiExceptionHandler;
import ma.nexmart.chassis.web.NotFoundException;
import ma.nexmart.inventory.application.VendorStockService;
import ma.nexmart.inventory.domain.StockItem;
import ma.nexmart.inventory.domain.StockRepository;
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

@WebMvcTest(StockItemController.class)
@Import({ApiExceptionHandler.class, ResourceServerAutoConfiguration.class})
class StockItemControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean StockRepository stock;
  @MockitoBean VendorStockService vendorStock;
  @MockitoBean JwtDecoder jwtDecoder;

  @Test
  void anyone_can_read_the_availability() throws Exception {
    when(stock.findByProductId(1L)).thenReturn(Optional.of(new StockItem(1L, 7L, "v", 3)));

    mvc.perform(get("/api/v1/stock-items/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.available").value(3));
  }

  @Test
  void changing_the_stock_requires_a_token_then_the_vendor_role() throws Exception {
    mvc.perform(putStock()).andExpect(status().isUnauthorized());
    mvc.perform(putStock().with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void the_stock_of_another_vendor_is_a_404() throws Exception {
    doThrow(new NotFoundException("Introuvable")).when(vendorStock).setOnHand(any(), any(), anyInt());

    mvc.perform(putStock().with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
        .andExpect(status().isNotFound());
  }

  private static MockHttpServletRequestBuilder putStock() {
    return put("/api/v1/stock-items/1")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{ \"onHand\": 5 }");
  }
}
