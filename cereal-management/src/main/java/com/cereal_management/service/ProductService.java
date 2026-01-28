package com.cereal_management.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.cereal_management.model.Product;
import com.cereal_management.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    @Autowired
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> getProductsById(Long productId) {
        return productRepository.findByProductId(productId);
    }

    public List<Product> getProductsByName(String productName) {
        return productRepository.findByProductName(productName);
    }
}