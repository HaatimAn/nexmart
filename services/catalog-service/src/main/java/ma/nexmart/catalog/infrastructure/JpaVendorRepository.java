package ma.nexmart.catalog.infrastructure;

import ma.nexmart.catalog.domain.Vendor;
import ma.nexmart.catalog.domain.VendorRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaVendorRepository extends JpaRepository<Vendor, Long>, VendorRepository {}
