package com.example.demo.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.example.demo.model.Product;
import com.example.demo.repository.ProductRepository;

@Component
public class LegacyProductStockInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    public LegacyProductStockInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) {
            return;
        }

        boolean allOutOfStock = products.stream()
                .allMatch(product -> product.getStockQuantity() == null || product.getStockQuantity() <= 0);

        if (!allOutOfStock) {
            return;
        }

        for (Product product : products) {
            product.setStockQuantity(25);
            if (product.getCreatedAt() == null) {
                product.setCreatedAt(java.time.LocalDateTime.now());
            }
        }
        productRepository.saveAll(products);
    }
}
