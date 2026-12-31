package ma.nexmart.catalog.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import ma.nexmart.catalog.application.ProductSearch;
import ma.nexmart.catalog.application.ProductService;
import ma.nexmart.catalog.domain.CategoryRepository;
import ma.nexmart.catalog.domain.Product;
import ma.nexmart.catalog.domain.ProductRepository;
import ma.nexmart.catalog.domain.ProductStatus;
import ma.nexmart.catalog.domain.Vendor;
import ma.nexmart.catalog.domain.VendorRepository;
import ma.nexmart.chassis.web.NotFoundException;
import ma.nexmart.chassis.web.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class ProductController {

  private final ProductService service;
  private final ProductSearch search;
  private final ProductRepository products;
  private final VendorRepository vendors;
  private final CategoryRepository categories;

  ProductController(
      ProductService service,
      ProductSearch search,
      ProductRepository products,
      VendorRepository vendors,
      CategoryRepository categories) {
    this.service = service;
    this.search = search;
    this.products = products;
    this.vendors = vendors;
    this.categories = categories;
  }

  @GetMapping("/products")
  PageResponse<ProductResponse> list(
      @RequestParam(defaultValue = "") String category,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "0") BigDecimal minPrice,
      @RequestParam(defaultValue = "9999999999") BigDecimal maxPrice,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "price,asc") @Pattern(regexp = "(price|name),(asc|desc)")
          String sort) {
    String[] parts = sort.split(",");
    // "id" départage les prix égaux : sans lui, un produit pourrait apparaître sur deux pages.
    Sort order = Sort.by(Sort.Direction.fromString(parts[1]), parts[0]).and(Sort.by("id"));
    return PageResponse.from(
        search
            .search(category, q, minPrice, maxPrice, PageRequest.of(page, size, order))
            .map(ProductResponse::from));
  }

  @GetMapping("/products/{id}")
  ProductPage get(@PathVariable Long id) {
    Product product =
        products
            .findByIdAndStatus(id, ProductStatus.ACTIVE)
            .orElseThrow(() -> new NotFoundException("Produit introuvable : " + id));
    String shop = vendors.findById(product.getVendorId()).map(Vendor::getShopName).orElse(null);
    return new ProductPage(ProductResponse.from(product), shop);
  }

  @PostMapping("/products")
  @PreAuthorize("hasRole('VENDOR')")
  ResponseEntity<ProductResponse> create(
      @Valid @RequestBody ProductRequest request, @AuthenticationPrincipal Jwt jwt) {
    Product product = service.create(jwt.getSubject(), request.toDetails());
    return ResponseEntity.created(URI.create("/api/v1/products/" + product.getId()))
        .body(ProductResponse.from(product));
  }

  @PutMapping("/products/{id}")
  @PreAuthorize("hasRole('VENDOR')")
  ProductResponse update(
      @PathVariable Long id,
      @Valid @RequestBody ProductRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return ProductResponse.from(service.update(jwt.getSubject(), id, request.toDetails()));
  }

  @DeleteMapping("/products/{id}")
  @PreAuthorize("hasRole('VENDOR')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void archive(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
    service.archive(jwt.getSubject(), id);
  }

  @GetMapping("/categories")
  List<CategoryResponse> categories() {
    return categories.findAllByOrderByName().stream()
        .map(c -> new CategoryResponse(c.getId(), c.getSlug(), c.getName(), c.getParentId()))
        .toList();
  }

  record ProductPage(ProductResponse product, String shopName) {}

  record CategoryResponse(Long id, String slug, String name, Long parentId) {}
}
