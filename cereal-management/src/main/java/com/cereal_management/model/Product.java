package com.cereal_management.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Product {

    @Id
    @Column(name = "product_id")
    private Long productId;
    
    @Column(name = "product_name")
    private String productName;

    // @Column(name = "image_path")
    // private String imagePath; 

    // public String getImagePath() {
    //     return imagePath;
    // }

    // public void setImagePath(String imagePath) {
    //     this.imagePath = imagePath;
    // }
    
    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Long getProductId() {
        return productId;
    }
    public void setProductId(Long productId) {
        this.productId = productId;
    }

    
}