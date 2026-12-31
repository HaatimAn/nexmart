package ma.nexmart.order.domain;

public enum OrderStatus {
  PENDING,
  STOCK_RESERVED,
  CONFIRMED,
  SHIPPED,
  DELIVERED,
  REJECTED,
  CANCELLED;

  /** Annulation possible une fois le stock réservé et avant l'expédition (RG-06). */
  public boolean isCancellable() {
    return this == STOCK_RESERVED || this == CONFIRMED;
  }
}
