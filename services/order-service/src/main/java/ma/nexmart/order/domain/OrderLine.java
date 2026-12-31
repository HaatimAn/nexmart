package ma.nexmart.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "order_lines")
public class OrderLine {

  private static final int MAX_QUANTITY = 10; // RG-04

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "order_id")
  private Order order;

  private Long productId;
  private Long vendorId;
  private String productName;
  private BigDecimal unitPrice;
  private int quantity;

  protected OrderLine() {} // pour JPA

  public OrderLine(ProductSnapshot product, int quantity) {
    if (quantity < 1 || quantity > MAX_QUANTITY) {
      throw new InvalidOrderException("La quantité par ligne va de 1 à " + MAX_QUANTITY);
    }
    this.productId = product.productId();
    this.vendorId = product.vendorId();
    this.productName = product.name();
    this.unitPrice = product.unitPrice();
    this.quantity = quantity;
  }

  void attachTo(Order owner) {
    this.order = owner;
  }

  public BigDecimal subtotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity));
  }

  public Long getProductId() {
    return productId;
  }

  public Long getVendorId() {
    return vendorId;
  }

  public String getProductName() {
    return productName;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public int getQuantity() {
    return quantity;
  }
}
