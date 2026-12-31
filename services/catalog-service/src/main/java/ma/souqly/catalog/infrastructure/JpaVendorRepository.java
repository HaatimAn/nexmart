package ma.souqly.catalog.infrastructure;

import ma.souqly.catalog.domain.Vendor;
import ma.souqly.catalog.domain.VendorRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaVendorRepository extends JpaRepository<Vendor, Long>, VendorRepository {}
