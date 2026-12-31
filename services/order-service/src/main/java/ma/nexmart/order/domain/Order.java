package ma.nexmart.order.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Commande et sa machine à états : une transition non prévue est refusée. */
@Entity
@Table(name = "orders")
public class Order {

  private static final int MAX_LINES = 20; // RG-04
  private static final BigDecimal MAX_AMOUNT = new BigDecimal("50000.00"); // RG-04

  @Id private UUID id;
  private String customerId;
  private String customerEmail;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  private String failureReason;

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<OrderLine> lines = new ArrayList<>();

  private BigDecimal totalAmount;
  @Embedded private ShippingAddress shippingAddress;
  private Instant createdAt;

  /**
   * Verrou optimiste : deux réponses simultanées ne s'écrasent pas. {@code Long} et non {@code
   * long} : tant que la version est nulle, Spring Data sait que la commande est nouvelle.
   */
  @Version private Long version;

  protected Order() {} // pour JPA

  public static Order place(Customer customer, List<OrderLine> lines, ShippingAddress address) {
    if (lines.isEmpty() || lines.size() > MAX_LINES) {
      throw new InvalidOrderException("Une commande contient de 1 à " + MAX_LINES + " lignes");
    }
    if (lines.stream().map(OrderLine::getProductId).distinct().count() < lines.size()) {
      throw new InvalidOrderException("Un produit ne peut apparaître que sur une seule ligne");
    }
    BigDecimal total =
        lines.stream().map(OrderLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    if (total.compareTo(MAX_AMOUNT) > 0) {
      throw new InvalidOrderException("Le montant maximum est de " + MAX_AMOUNT + " MAD");
    }

    Order order = new Order();
    order.id = UUID.randomUUID();
    order.customerId = customer.id();
    order.customerEmail = customer.email();
    order.status = OrderStatus.PENDING;
    order.totalAmount = total;
    order.shippingAddress = address;
    order.createdAt = Instant.now();
    lines.forEach(line -> line.attachTo(order));
    order.lines.addAll(lines);
    return order;
  }

  public void markStockReserved() {
    transition(status == OrderStatus.PENDING, OrderStatus.STOCK_RESERVED);
  }

  public void confirm() {
    transition(status == OrderStatus.STOCK_RESERVED, OrderStatus.CONFIRMED);
  }

  public void reject(String reason) {
    transition(status == OrderStatus.PENDING, OrderStatus.REJECTED);
    failureReason = reason;
  }

  public void cancel(String reason) {
    transition(status.isCancellable(), OrderStatus.CANCELLED);
    failureReason = reason;
  }

  private void transition(boolean allowed, OrderStatus next) {
    if (!allowed) {
      throw new IllegalOrderTransitionException(id, status, next);
    }
    status = next;
  }

  public UUID getId() {
    return id;
  }

  public String getCustomerId() {
    return customerId;
  }

  public String getCustomerEmail() {
    return customerEmail;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public List<OrderLine> getLines() {
    return Collections.unmodifiableList(lines);
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
