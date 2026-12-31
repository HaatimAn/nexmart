package ma.nexmart.catalog.domain;

import java.util.Optional;

public interface VendorRepository {

  Optional<Vendor> findByKeycloakId(String keycloakId);

  Optional<Vendor> findById(Long id);
}
