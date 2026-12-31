package ma.souqly.catalog.application;

import ma.souqly.catalog.domain.CategoryRepository;
import ma.souqly.catalog.domain.Product;
import ma.souqly.catalog.domain.ProductDetails;
import ma.souqly.catalog.domain.ProductRepository;
import ma.souqly.catalog.domain.Vendor;
import ma.souqly.catalog.domain.VendorRepository;
import ma.souqly.chassis.messaging.Outbox;
import ma.souqly.chassis.web.BusinessRuleException;
import ma.souqly.chassis.web.NotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestion des produits par leur vendeur. {@code userId} est le "sub" du jeton Keycloak. */
@Service
public class ProductService {

  private static final String TOPIC = "catalog.product.v1";

  private final ProductRepository products;
  private final CategoryRepository categories;
  private final VendorRepository vendors;
  private final Outbox outbox;

  public ProductService(
      ProductRepository products,
      CategoryRepository categories,
      VendorRepository vendors,
      Outbox outbox) {
    this.products = products;
    this.categories = categories;
    this.vendors = vendors;
    this.outbox = outbox;
  }

  /** L'événement ProductCreated fait créer la ligne de stock, à zéro, dans inventory-service. */
  @Transactional
  public Product create(String userId, ProductDetails details) {
    Vendor vendor = activeVendor(userId);
    checkCategory(details);
    Product product = products.add(new Product(vendor.getId(), details));
    outbox.publish(
        TOPIC,
        "catalog.ProductCreated",
        product.getId().toString(),
        new ProductCreated(product.getId(), vendor.getId(), vendor.getKeycloakId()));
    return product;
  }

  @Transactional
  public Product update(String userId, Long productId, ProductDetails details) {
    checkCategory(details);
    Product product = ownProduct(userId, productId);
    product.update(details);
    return product;
  }

  @Transactional
  public void archive(String userId, Long productId) {
    ownProduct(userId, productId).archive();
  }

  private Product ownProduct(String userId, Long productId) {
    return products
        .findByIdAndVendorId(productId, activeVendor(userId).getId())
        .orElseThrow(() -> new NotFoundException("Produit introuvable : " + productId));
  }

  private Vendor activeVendor(String userId) {
    return vendors
        .findByKeycloakId(userId)
        .filter(Vendor::isActive)
        .orElseThrow(() -> new AccessDeniedException("Boutique absente ou non validée"));
  }

  private void checkCategory(ProductDetails details) {
    if (!categories.existsById(details.categoryId())) {
      throw new BusinessRuleException(
          "unknown-category", "Catégorie inconnue : " + details.categoryId());
    }
  }

  record ProductCreated(Long productId, Long vendorId, String ownerId) {}
}
