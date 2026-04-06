package com.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.model.CartItem;
import com.example.demo.model.Order;
import com.example.demo.model.OrderDetail;
import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository, ProductService productService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
    }

    public List<Order> findAll() {
        return orderRepository.findAll().stream()
                .sorted(Comparator.comparing(Order::getOrderDate).reversed())
                .collect(Collectors.toList());
    }

    public List<Order> searchOrders(String keyword, LocalDate orderDate) {
        return findAll().stream()
                .filter(order -> keyword == null || keyword.isBlank()
                        || (order.getUser() != null && order.getUser().getUsername() != null
                        && order.getUser().getUsername().toLowerCase().contains(keyword.trim().toLowerCase())))
                .filter(order -> orderDate == null || (order.getOrderDate() != null && order.getOrderDate().toLocalDate().equals(orderDate)))
                .collect(Collectors.toList());
    }

    public List<Order> findByUser(User user) {
        return orderRepository.findByUserOrderByOrderDateDesc(user);
    }

    public Order findById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

    @Transactional
    public Order placeOrder(User user, List<CartItem> cartItems, String shippingAddress, String phoneNumber, String paymentMethod) 
            throws RuntimeException {
        if (user == null) {
            throw new RuntimeException("User khong the null");
        }
        if (cartItems == null || cartItems.isEmpty()) {
            throw new RuntimeException("Gio hang khong the trong");
        }
        if (shippingAddress == null || shippingAddress.trim().isEmpty()) {
            throw new RuntimeException("Dia chi giao hang la bat buoc");
        }
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            throw new RuntimeException("So dien thoai la bat buoc");
        }
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            throw new RuntimeException("Phuong thuc thanh toan la bat buoc");
        }

        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress(shippingAddress.trim());
        order.setPhoneNumber(phoneNumber.trim());
        order.setPaymentMethod(paymentMethod);
        order.setStatus("PENDING");

        List<OrderDetail> details = new ArrayList<>();
        List<Product> productsToUpdate = new ArrayList<>();
        double total = 0;
        
        // Validate and collect all data first
        for (CartItem item : cartItems) {
            if (item.getProductId() == null) {
                throw new RuntimeException("San pham ID khong the null");
            }
            Product product = productService.findById(item.getProductId());
            if (product == null) {
                throw new RuntimeException("San pham voi id " + item.getProductId() + " khong ton tai");
            }
            if (item.getQuantity() <= 0) {
                throw new RuntimeException("So luong phai lon hon 0");
            }
            if (item.getPrice() < 0) {
                throw new RuntimeException("Gia khong theo hop le");
            }
            
            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(product);
            detail.setQuantity(item.getQuantity());
            detail.setUnitPrice(item.getPrice());
            details.add(detail);
            
            // Prepare product stock update
            int currentStock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
            product.setStockQuantity(Math.max(currentStock - item.getQuantity(), 0));
            productsToUpdate.add(product);
            
            total += item.getPrice() * item.getQuantity();
        }

        order.setTotalAmount(total);
        order.setOrderDetails(details);
        
        try {
            // Save order
            Order savedOrder = orderRepository.save(order);
            System.out.println("Order saved: " + savedOrder.getId());
            
            // Update stocks in batch (faster than one by one)
            for (Product product : productsToUpdate) {
                productService.save(product);
            }
            System.out.println("Stock updated for " + productsToUpdate.size() + " products");
            
            return savedOrder;
        } catch (Exception e) {
            System.err.println("Error saving order: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Loi khi luu don hang: " + e.getMessage(), e);
        }
    }

    public boolean cancelOrder(Long orderId, Long userId) {
        Order order = findById(orderId);
        if (order == null || order.getUser() == null || !order.getUser().getId().equals(userId)) {
            return false;
        }
        if (!"PENDING".equalsIgnoreCase(order.getStatus())) {
            return false;
        }
        order.setStatus("CANCELLED");
        orderRepository.save(order);
        return true;
    }

    public boolean updateStatus(Long orderId, String status) {
        Order order = findById(orderId);
        if (order == null || status == null || status.isBlank()) {
            return false;
        }
        order.setStatus(status);
        orderRepository.save(order);
        return true;
    }

    // Revenue Management Methods
    
    /**
     * Calculate total revenue from all orders
     */
    public Double calculateTotalRevenue(List<Order> orders) {
        return orders.stream()
                .mapToDouble(order -> order.getTotalAmount() != null ? order.getTotalAmount() : 0)
                .sum();
    }

    /**
     * Calculate revenue within a date range
     */
    public Double calculateRevenueByDateRange(List<Order> orders, LocalDate startDate, LocalDate endDate) {
        return orders.stream()
                .filter(order -> order.getOrderDate() != null)
                .filter(order -> {
                    LocalDate orderDate = order.getOrderDate().toLocalDate();
                    return !orderDate.isBefore(startDate) && !orderDate.isAfter(endDate);
                })
                .mapToDouble(order -> order.getTotalAmount() != null ? order.getTotalAmount() : 0)
                .sum();
    }

    /**
     * Get top selling products based on order details
     */
    public List<Map<String, Object>> getTopSellingProducts(List<Order> orders, int limit) {
        Map<Long, Integer> productQuantity = new HashMap<>();
        Map<Long, Double> productRevenue = new HashMap<>();
        Map<Long, String> productNames = new HashMap<>();
        
        for (Order order : orders) {
            if (order.getOrderDetails() != null) {
                for (OrderDetail detail : order.getOrderDetails()) {
                    Long productId = detail.getProduct().getId();
                    Integer qty = detail.getQuantity() != null ? detail.getQuantity() : 0;
                    Double revenue = (detail.getUnitPrice() != null ? detail.getUnitPrice() : 0) * qty;
                    
                    productQuantity.merge(productId, qty, Integer::sum);
                    productRevenue.merge(productId, revenue, Double::sum);
                    productNames.putIfAbsent(productId, detail.getProduct().getName());
                }
            }
        }
        
        return productQuantity.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(entry -> {
                    Map<String, Object> productInfo = new LinkedHashMap<>();
                    productInfo.put("productId", entry.getKey());
                    productInfo.put("name", productNames.get(entry.getKey()));
                    productInfo.put("quantity", entry.getValue());
                    productInfo.put("revenue", String.format("%.0f", productRevenue.get(entry.getKey())));
                    return productInfo;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get order status breakdown
     */
    public Map<String, Long> getOrderStatusBreakdown(List<Order> orders) {
        return orders.stream()
                .collect(Collectors.groupingBy(
                        order -> order.getStatus() != null ? order.getStatus() : "UNKNOWN",
                        Collectors.counting()
                ));
    }

    /**
     * Get daily revenue statistics
     */
    public Map<LocalDate, Double> getDailyRevenue(List<Order> orders) {
        return orders.stream()
                .filter(order -> order.getOrderDate() != null && order.getTotalAmount() != null)
                .collect(Collectors.groupingBy(
                        order -> order.getOrderDate().toLocalDate(),
                        LinkedHashMap::new,
                        Collectors.summingDouble(Order::getTotalAmount)
                ));
    }

    /**
     * Get revenue by payment method
     */
    public Map<String, Double> getRevenueByPaymentMethod(List<Order> orders) {
        return orders.stream()
                .filter(order -> order.getPaymentMethod() != null && order.getTotalAmount() != null)
                .collect(Collectors.groupingBy(
                        Order::getPaymentMethod,
                        Collectors.summingDouble(Order::getTotalAmount)
                ));
    }
}
