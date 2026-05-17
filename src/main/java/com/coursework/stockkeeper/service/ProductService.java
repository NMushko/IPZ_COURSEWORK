package com.coursework.stockkeeper.service;

import com.coursework.stockkeeper.dto.ProductComponentRequest;
import com.coursework.stockkeeper.dto.ProductImageRequest;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.entity.ProductImage;

import java.util.List;

public interface ProductService {

    Product createProduct(ProductRequest request);

    Product updateProduct(Long productId, ProductRequest request);

    void deleteProduct(Long productId);

    Product getProductById(Long productId);

    List<Product> getAllProducts();

    List<Product> searchProducts(String query, Long categoryId, Long componentId);

    Product assignCategory(Long productId, Long categoryId);

    Product assignComponents(Long productId, List<ProductComponentRequest> componentRequests);

    ProductImage saveProductImage(Long productId, ProductImageRequest imageRequest);
}
