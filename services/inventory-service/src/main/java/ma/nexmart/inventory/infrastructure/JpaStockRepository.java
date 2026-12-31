package ma.nexmart.inventory.infrastructure;

import ma.nexmart.inventory.application.VendorStock;
import ma.nexmart.inventory.domain.StockItem;
import ma.nexmart.inventory.domain.StockRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** La condition est dans le WHERE : PostgreSQL vérifie et modifie en une seule opération. */
public interface JpaStockRepository
    extends JpaRepository<StockItem, Long>, StockRepository, VendorStock {

  @Override
  @Modifying
  @Query(
      """
      UPDATE StockItem s SET s.reserved = s.reserved + :quantity
      WHERE s.productId = :productId AND s.onHand - s.reserved >= :quantity
      """)
  int tryReserve(@Param("productId") Long productId, @Param("quantity") int quantity);

  @Override
  @Modifying
  @Query(
      """
      UPDATE StockItem s SET s.reserved = s.reserved - :quantity
      WHERE s.productId = :productId
      """)
  int release(@Param("productId") Long productId, @Param("quantity") int quantity);

  @Override
  @Modifying
  @Query(
      """
      UPDATE StockItem s
      SET s.onHand = s.onHand - :quantity, s.reserved = s.reserved - :quantity
      WHERE s.productId = :productId
      """)
  int commit(@Param("productId") Long productId, @Param("quantity") int quantity);

  @Override
  @Modifying
  @Query(
      value =
          """
          INSERT INTO stock_items (product_id, vendor_id, owner_id, on_hand)
          VALUES (:productId, :vendorId, :ownerId, 0)
          ON CONFLICT (product_id) DO NOTHING
          """,
      nativeQuery = true)
  int createIfAbsent(
      @Param("productId") Long productId,
      @Param("vendorId") Long vendorId,
      @Param("ownerId") String ownerId);

  @Override
  @Modifying
  @Query(
      """
      UPDATE StockItem s SET s.onHand = :onHand
      WHERE s.productId = :productId AND s.ownerId = :ownerId AND s.reserved <= :onHand
      """)
  int setOnHand(
      @Param("productId") Long productId,
      @Param("ownerId") String ownerId,
      @Param("onHand") int onHand);

  @Override
  @Modifying
  @Query(
      """
      UPDATE StockItem s SET s.onHand = s.onHand + :delta
      WHERE s.productId = :productId AND s.ownerId = :ownerId AND s.reserved <= s.onHand + :delta
      """)
  int adjustOnHand(
      @Param("productId") Long productId,
      @Param("ownerId") String ownerId,
      @Param("delta") int delta);
}
