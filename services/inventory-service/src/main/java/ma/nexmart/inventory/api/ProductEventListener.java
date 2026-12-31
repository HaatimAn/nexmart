package ma.nexmart.inventory.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.nexmart.chassis.messaging.Envelope;
import ma.nexmart.inventory.application.VendorStockService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Un nouveau produit au catalogue reçoit sa ligne de stock, à zéro. */
@Component
class ProductEventListener {

  private final ObjectMapper json;
  private final VendorStockService stock;

  ProductEventListener(ObjectMapper json, VendorStockService stock) {
    this.json = json;
    this.stock = stock;
  }

  @KafkaListener(topics = "catalog.product.v1")
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    if ("catalog.ProductCreated".equals(envelope.type())) {
      var product = json.treeToValue(envelope.payload(), ProductCreated.class);
      stock.createIfAbsent(product.productId(), product.vendorId(), product.ownerId());
    }
  }

  record ProductCreated(Long productId, Long vendorId, String ownerId) {}
}
