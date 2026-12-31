package ma.souqly.catalog.domain;

import java.util.List;

public interface CategoryRepository {

  boolean existsById(Long id);

  List<Category> findAllByOrderByName();
}
