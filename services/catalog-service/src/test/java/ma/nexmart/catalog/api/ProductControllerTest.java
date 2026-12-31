package ma.nexmart.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ma.nexmart.catalog.application.ProductSearch;
import ma.nexmart.catalog.application.ProductService;
import ma.nexmart.catalog.domain.CategoryRepository;
import ma.nexmart.catalog.domain.ProductRepository;
import ma.nexmart.catalog.domain.VendorRepository;
import ma.nexmart.chassis.security.ResourceServerAutoConfiguration;
import ma.nexmart.chassis.web.ApiExceptionHandler;
import ma.nexmart.chassis.web.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ProductController.class, InternalPriceController.class})
@Import({ApiExceptionHandler.class, ResourceServerAutoConfiguration.class})
class ProductControllerTest {

  private static final String VALID =
      """
      { "categoryId": 1, "name": "Tapis", "description": "Laine", "price": 1200.00 }
      """;

  @Autowired MockMvc mvc;
  @MockitoBean ProductService service;
  @MockitoBean ProductSearch search;
  @MockitoBean ProductRepository products;
  @MockitoBean VendorRepository vendors;
  @MockitoBean CategoryRepository categories;
  @MockitoBean JwtDecoder jwtDecoder;

  @Test
  void anyone_can_browse() throws Exception {
    when(search.search(any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

    mvc.perform(get("/api/v1/products")).andExpect(status().isOk());
  }

  @Test
  void refuses_a_page_larger_than_100_and_an_unknown_sort() throws Exception {
    mvc.perform(get("/api/v1/products?size=101")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/v1/products?sort=vendorId,asc")).andExpect(status().isBadRequest());
  }

  @Test
  void creating_a_product_requires_a_token_then_the_vendor_role() throws Exception {
    mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(VALID))
        .andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/v1/products")
                .with(as("CUSTOMER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID))
        .andExpect(status().isForbidden());
  }

  @Test
  void refuses_a_negative_price() throws Exception {
    mvc.perform(
            post("/api/v1/products")
                .with(as("VENDOR"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID.replace("1200.00", "-1")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void the_product_of_another_vendor_is_a_404() throws Exception {
    when(service.update(any(), eq(5L), any())).thenThrow(new NotFoundException("Introuvable"));

    mvc.perform(
            put("/api/v1/products/5")
                .with(as("VENDOR"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID))
        .andExpect(status().isNotFound());
  }

  @Test
  void internal_prices_are_only_for_services() throws Exception {
    mvc.perform(get("/internal/v1/products/prices?ids=1")).andExpect(status().isUnauthorized());
    mvc.perform(get("/internal/v1/products/prices?ids=1").with(as("CUSTOMER")))
        .andExpect(status().isForbidden());
    mvc.perform(get("/internal/v1/products/prices?ids=1").with(as("INTERNAL")))
        .andExpect(status().isOk());
  }

  private static JwtRequestPostProcessor as(String role) {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }
}
