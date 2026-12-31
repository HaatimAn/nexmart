package ma.nexmart.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import ma.nexmart.catalog.domain.Category;
import ma.nexmart.catalog.domain.CategoryRepository;
import ma.nexmart.catalog.domain.Product;
import ma.nexmart.catalog.domain.ProductDetails;
import ma.nexmart.catalog.domain.ProductRepository;
import ma.nexmart.catalog.domain.ProductStatus;
import ma.nexmart.catalog.domain.Vendor;
import ma.nexmart.catalog.domain.VendorRepository;
import ma.nexmart.catalog.domain.VendorStatus;
import ma.nexmart.chassis.web.BusinessRuleException;
import ma.nexmart.chassis.web.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class ProductServiceTest {

  private static final Long PRODUCT_ID = 5L;

  private final Product existing = new Product(1L, details("Tapis", 1L));
  private final List<String> events = new ArrayList<>();
  private final ProductService service =
      new ProductService(
          new FakeProducts(),
          new FakeCategories(),
          new FakeVendors(),
          (topic, type, aggregateId, payload) -> events.add(type));

  @Test
  void a_vendor_updates_his_own_product() {
    service.update("active", PRODUCT_ID, details("Tapis rouge", 1L));

    assertThat(existing.getName()).isEqualTo("Tapis rouge");
  }

  @Test
  void a_vendor_cannot_see_or_change_the_product_of_another() {
    assertThatThrownBy(() -> service.update("other", PRODUCT_ID, details("Volé", 1L)))
        .isInstanceOf(NotFoundException.class);
    assertThatThrownBy(() -> service.archive("other", PRODUCT_ID))
        .isInstanceOf(NotFoundException.class);
    assertThat(existing.getName()).isEqualTo("Tapis");
    assertThat(existing.getStatus()).isEqualTo(ProductStatus.ACTIVE);
  }

  @Test
  void a_vendor_waiting_for_approval_cannot_create_a_product() {
    assertThatThrownBy(() -> service.create("pending", details("Tapis", 1L)))
        .isInstanceOf(AccessDeniedException.class);
    assertThat(events).isEmpty();
  }

  @Test
  void refuses_an_unknown_category() {
    assertThatThrownBy(() -> service.create("active", details("Tapis", 99L)))
        .isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void archiving_keeps_the_product_but_stops_selling_it() {
    service.archive("active", PRODUCT_ID);

    assertThat(existing.getStatus()).isEqualTo(ProductStatus.ARCHIVED);
  }

  private static ProductDetails details(String name, Long categoryId) {
    return new ProductDetails(categoryId, name, "", null, new BigDecimal("10.00"));
  }

  private class FakeProducts implements ProductRepository {
    @Override
    public Product add(Product product) {
      return product;
    }

    @Override
    public Optional<Product> findByIdAndStatus(Long id, ProductStatus status) {
      return Optional.empty();
    }

    @Override
    public Optional<Product> findByIdAndVendorId(Long id, Long vendorId) {
      return PRODUCT_ID.equals(id) && existing.getVendorId().equals(vendorId)
          ? Optional.of(existing)
          : Optional.empty();
    }

    @Override
    public List<Product> findByIdInAndStatus(Collection<Long> ids, ProductStatus status) {
      return List.of();
    }
  }

  private static class FakeCategories implements CategoryRepository {
    @Override
    public boolean existsById(Long id) {
      return id == 1L;
    }

    @Override
    public List<Category> findAllByOrderByName() {
      return List.of();
    }
  }

  private static class FakeVendors implements VendorRepository {
    @Override
    public Optional<Vendor> findByKeycloakId(String keycloakId) {
      return switch (keycloakId) {
        case "active" -> Optional.of(new Vendor(1L, keycloakId, "A", VendorStatus.ACTIVE));
        case "other" -> Optional.of(new Vendor(2L, keycloakId, "B", VendorStatus.ACTIVE));
        case "pending" -> Optional.of(new Vendor(3L, keycloakId, "C", VendorStatus.PENDING));
        default -> Optional.empty();
      };
    }

    @Override
    public Optional<Vendor> findById(Long id) {
      return Optional.empty();
    }
  }
}
