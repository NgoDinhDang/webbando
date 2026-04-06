package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.demo.model.Product;
import com.example.demo.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public List<Product> findVisibleProducts() {
        return productRepository.findByVisibleTrueOrderByCreatedAtDesc();
    }

    public Product findById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    public List<Product> search(String keyword) {
        return filterProducts(keyword, null, null, null, null);
    }

    public List<Product> filterProducts(String keyword, Long categoryId, Double minPrice, Double maxPrice, String sort) {
        List<Product> products = findVisibleProducts().stream()
                .filter(product -> matchesKeyword(product, keyword))
                .filter(product -> matchesCategory(product, categoryId))
                .filter(product -> minPrice == null || product.getPrice() == null || product.getPrice() >= minPrice)
                .filter(product -> maxPrice == null || product.getPrice() == null || product.getPrice() <= maxPrice)
                .collect(Collectors.toList());

        Comparator<Product> comparator = Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed();
        if ("priceAsc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("priceDesc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.naturalOrder())).reversed();
        }
        products.sort(comparator);
        return products;
    }

    public List<Product> featuredProducts() {
        List<Product> featured = productRepository.findTop8ByVisibleTrueAndFeaturedTrueOrderByCreatedAtDesc();
        return featured.isEmpty() ? latestProducts() : featured;
    }

    public List<Product> latestProducts() {
        return productRepository.findTop8ByVisibleTrueOrderByCreatedAtDesc();
    }

    public List<Product> relatedProducts(Product product) {
        return findVisibleProducts().stream()
                .filter(item -> !item.getId().equals(product.getId()))
                .filter(item -> product.getCategory() != null && item.getCategory() != null
                        && item.getCategory().getId().equals(product.getCategory().getId()))
                .limit(4)
                .collect(Collectors.toList());
    }

    public Product save(Product product) {
        if (product.getCreatedAt() == null) {
            product.setCreatedAt(LocalDateTime.now());
        }
        if (product.getStockQuantity() == null) {
            product.setStockQuantity(25);
        }
        return productRepository.save(product);
    }

    public void deleteById(Long id) {
        productRepository.deleteById(id);
    }

    public void adjustStock(Product product, int quantity) {
        if (product == null) {
            return;
        }
        int current = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        product.setStockQuantity(Math.max(current - quantity, 0));
        productRepository.save(product);
    }

    private boolean matchesKeyword(Product product, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return product.getName() != null && product.getName().toLowerCase(Locale.ROOT).contains(normalized);
    }

    private boolean matchesCategory(Product product, Long categoryId) {
        if (categoryId == null) {
            return true;
        }
        if (product.getCategory() == null) {
            return false;
        }
        if (product.getCategory().getId().equals(categoryId)) {
            return true;
        }
        return product.getCategory().getParentCategory() != null
                && product.getCategory().getParentCategory().getId().equals(categoryId);
    }
}
