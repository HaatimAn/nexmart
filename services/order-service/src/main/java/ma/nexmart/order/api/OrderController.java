package ma.nexmart.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import ma.nexmart.chassis.web.NotFoundException;
import ma.nexmart.chassis.web.PageResponse;
import ma.nexmart.order.application.OrderQueries;
import ma.nexmart.order.application.PlaceOrderUseCase;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@PreAuthorize("hasRole('CUSTOMER')")
class OrderController {

  private final PlaceOrderUseCase placeOrder;
  private final OrderRepository orders;
  private final OrderQueries queries;

  OrderController(PlaceOrderUseCase placeOrder, OrderRepository orders, OrderQueries queries) {
    this.placeOrder = placeOrder;
    this.orders = orders;
    this.queries = queries;
  }

  /** 202 et non 201 : la commande est acceptée, son issue sera connue à la fin de la saga. */
  @PostMapping
  ResponseEntity<OrderResponse> place(
      @RequestHeader("Idempotency-Key") UUID idempotencyKey,
      @Valid @RequestBody CreateOrderRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    var customer = new Customer(jwt.getSubject(), jwt.getClaimAsString("email"));
    Order order = placeOrder.place(request.toCommand(idempotencyKey, customer));
    return ResponseEntity.accepted()
        .location(URI.create("/api/v1/orders/" + order.getId()))
        .body(OrderResponse.from(order));
  }

  /** Commande d'un autre client : 404 et non 403, pour ne pas révéler qu'elle existe. */
  @GetMapping("/{id}")
  OrderResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return orders
        .findByIdAndCustomerId(id, jwt.getSubject())
        .map(OrderResponse::from)
        .orElseThrow(() -> new NotFoundException("Commande introuvable : " + id));
  }

  @GetMapping
  PageResponse<OrderSummary> mine(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PageResponse.from(
        queries
            .findByCustomerIdOrderByCreatedAtDesc(jwt.getSubject(), PageRequest.of(page, size))
            .map(OrderSummary::from));
  }
}
