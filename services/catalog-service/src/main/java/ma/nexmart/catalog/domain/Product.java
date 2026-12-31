package ma.nexmart.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long vendorId;
  private Long categoryId;
  private String name;
  private String description;
  private String imageUrl;
  private BigDecimal price;

  @Enumerated(EnumType.STRING)
  private ProductStatus status;

  private Instant createdAt;
  @Version private Long version;

  protected Product() {} // pour JPA

  public Product(Long vendorId, ProductDetails details) {
    this.vendorId = vendorId;
    this.status = ProductStatus.ACTIVE;
    this.createdAt = Instant.now();
    update(details);
  }

  public final void update(ProductDetails details) {
    categoryId = details.categoryId();
    name = details.name();
    description = details.description();
    imageUrl = details.imageUrl();
    price = details.price();
  }

  /** Jamais supprimé : d'anciennes commandes y font référence. */
  public void archive() {
    status = ProductStatus.ARCHIVED;
  }

  public Long getId() {
    return id;
  }

  public Long getVendorId() {
    return vendorId;
  }

  public Long getCategoryId() {
    return categoryId;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public String getImageUrl() {
    return imageUrl;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public ProductStatus getStatus() {
    return status;
  }
}
