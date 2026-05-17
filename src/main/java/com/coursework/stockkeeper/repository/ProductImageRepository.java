package com.coursework.stockkeeper.repository;

import com.coursework.stockkeeper.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findAllByProduct_Id(Long productId);
}
