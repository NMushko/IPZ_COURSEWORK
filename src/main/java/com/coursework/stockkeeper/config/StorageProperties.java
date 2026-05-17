package com.coursework.stockkeeper.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.upload")
public class StorageProperties {

    private String productImagesDir = "uploads/products";

    public String getProductImagesDir() {
        return productImagesDir;
    }

    public void setProductImagesDir(String productImagesDir) {
        this.productImagesDir = productImagesDir;
    }
}
