package ma.nexmart.inventory.application;

import ma.nexmart.chassis.web.BusinessRuleException;
import ma.nexmart.chassis.web.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VendorStockService {

  private static final Logger log = LoggerFactory.getLogger(VendorStockService.class);

  private final VendorStock stock;

  public VendorStockService(VendorStock stock) {
    this.stock = stock;
  }

  @Transactional
  public void createIfAbsent(Long productId, Long vendorId, String ownerId) {
    stock.createIfAbsent(productId, vendorId, ownerId);
  }

  @Transactional
  public void setOnHand(String userId, Long productId, int onHand) {
    check(stock.setOnHand(productId, userId, onHand), productId, userId);
  }

  @Transactional
  public void adjust(String userId, Long productId, int delta, String reason) {
    check(stock.adjustOnHand(productId, userId, delta), productId, userId);
    log.info("Stock du produit {} ajusté de {} : {}", productId, delta, reason);
  }

  private void check(int updated, Long productId, String userId) {
    if (updated == 1) {
      return;
    }
    if (!stock.existsByProductIdAndOwnerId(productId, userId)) {
      throw new NotFoundException("Aucun stock pour le produit " + productId);
    }
    throw new BusinessRuleException(
        "stock-below-reserved", "Le stock ne peut pas passer sous la quantité déjà réservée");
  }
}
