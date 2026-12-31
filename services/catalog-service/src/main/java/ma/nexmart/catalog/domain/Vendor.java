package ma.nexmart.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "vendors")
public class Vendor {

  @Id private Long id;
  private String keycloakId;
  private String shopName;

  @Enumerated(EnumType.STRING)
  private VendorStatus status;

  protected Vendor() {} // pour JPA

  public Vendor(Long id, String keycloakId, String shopName, VendorStatus status) {
    this.id = id;
    this.keycloakId = keycloakId;
    this.shopName = shopName;
    this.status = status;
  }

  public boolean isActive() {
    return status == VendorStatus.ACTIVE;
  }

  public Long getId() {
    return id;
  }

  public String getKeycloakId() {
    return keycloakId;
  }

  public String getShopName() {
    return shopName;
  }
}
