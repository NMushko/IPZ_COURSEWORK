package com.coursework.stockkeeper.repository;

import com.coursework.stockkeeper.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    long countByCategory_Id(Long categoryId);

    @EntityGraph(attributePaths = {"category", "productComponents", "productComponents.component", "images"})
    List<Product> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"category", "productComponents", "productComponents.component", "images"})
    Optional<Product> findDetailedById(Long id);
}
