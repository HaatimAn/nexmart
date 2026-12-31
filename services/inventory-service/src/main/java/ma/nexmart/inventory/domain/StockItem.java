package ma.nexmart.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Stock d'un produit. Les quantités changent uniquement par les requêtes de StockRepository. */
@Entity
@Table(name = "stock_items")
public class StockItem {

  @Id private Long productId;
  private Long vendorId;
  private String ownerId;
  private int onHand;
  private int reserved;

  protected StockItem() {} // pour JPA

  public StockItem(Long productId, Long vendorId, String ownerId, int onHand) {
    this.productId = productId;
    this.vendorId = vendorId;
    this.ownerId = ownerId;
    this.onHand = onHand;
  }

  /** Ce qu'un client peut encore commander. */
  public int available() {
    return onHand - reserved;
  }

  public Long getProductId() {
    return productId;
  }

  public Long getVendorId() {
    return vendorId;
  }

  public String getOwnerId() {
    return ownerId;
  }

  public int getOnHand() {
    return onHand;
  }

  public int getReserved() {
    return reserved;
  }
}
