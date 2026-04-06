package com.example.demo.model;

public class CartItem {

    private Long productId;
    private String productName;
    private String productImage;
    private String categoryName;
    private double price;
    private int quantity;
    private int availableStock;

    public CartItem() {
    }

    public CartItem(Product product, int quantity) {
        this.productId = product.getId();
        this.productName = product.getName();
        this.productImage = product.getImage();
        this.categoryName = product.getCategory() != null ? product.getCategory().getName() : "San pham the thao";
        this.price = product.getPrice() == null ? 0 : product.getPrice();
        this.quantity = quantity;
        this.availableStock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductImage() {
        return productImage;
    }

    public void setProductImage(String productImage) {
        this.productImage = productImage;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public void setAvailableStock(int availableStock) {
        this.availableStock = availableStock;
    }

    public double getSubtotal() {
        return price * quantity;
    }
}
