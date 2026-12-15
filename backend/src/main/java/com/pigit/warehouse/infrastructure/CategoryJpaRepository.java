package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryJpaRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByCategoryIdAsc();

    boolean existsByCategoryNameIgnoreCase(String categoryName);
}
