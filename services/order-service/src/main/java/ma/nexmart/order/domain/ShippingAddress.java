package ma.nexmart.order.domain;

import jakarta.persistence.Embeddable;

@Embeddable
public record ShippingAddress(
    String fullName, String street, String city, String postalCode, String phone) {}
