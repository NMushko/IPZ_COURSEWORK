package com.coursework.stockkeeper.repository;

import com.coursework.stockkeeper.entity.ProductComponent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductComponentRepository extends JpaRepository<ProductComponent, Long> {

    List<ProductComponent> findAllByProduct_Id(Long productId);

    long countByComponent_Id(Long componentId);
}
