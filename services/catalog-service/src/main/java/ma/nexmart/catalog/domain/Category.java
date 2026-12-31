package ma.nexmart.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Lecture seule pour l'instant : les catégories sont chargées par script. */
@Entity
@Table(name = "categories")
public class Category {

  @Id private Long id;
  private String slug;
  private String name;
  private Long parentId;

  protected Category() {} // pour JPA

  public Long getId() {
    return id;
  }

  public String getSlug() {
    return slug;
  }

  public String getName() {
    return name;
  }

  public Long getParentId() {
    return parentId;
  }
}
