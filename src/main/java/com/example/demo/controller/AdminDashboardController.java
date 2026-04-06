package com.example.demo.controller;

import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.Order;
import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.service.OrderService;
import com.example.demo.service.ProductService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final OrderService orderService;
    private final ProductService productService;

    public AdminDashboardController(OrderService orderService, ProductService productService) {
        this.orderService = orderService;
        this.productService = productService;
    }

    /**
     * Format currency with thousand separators
     * Example: 1000000 -> "1,000,000 đ"
     */
    private String formatCurrency(Double value) {
        if (value == null) return "0 đ";
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(value) + " đ";
    }

    /**
     * Format plain number with thousand separators
     */
    private String formatNumber(Number value) {
        if (value == null) return "0";
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(value);
    }

    /**
     * Escape JSON string values to prevent injection
     */
    private String escapeJsonString(String value) {
        if (value == null) return "";
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // Revenue Management
    @GetMapping("/revenue")
    public String revenueDashboard(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            Model model,
            HttpSession session) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            return "redirect:/login";
        }

        // Default date range: last 30 days
        LocalDate end = LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);
        if (endDate != null) {
            end = endDate;
        }
        final LocalDate finalStart = start;
        final LocalDate finalEnd = end;

        // Get all orders
        List<Order> allOrders = orderService.findAll();
        
        // Calculate revenue metrics
        Double totalRevenue = orderService.calculateTotalRevenue(allOrders);
        Double revenueByDateRange = orderService.calculateRevenueByDateRange(allOrders, finalStart, finalEnd);
        final Integer totalOrders = allOrders.size();
        Integer ordersInRange = (int) allOrders.stream()
                .filter(o -> {
                    LocalDate orderDate = o.getOrderDate().toLocalDate();
                    return !orderDate.isBefore(finalStart) && !orderDate.isAfter(finalEnd);
                })
                .count();
        
        // Get top selling products
        List<Map<String, Object>> topProducts = orderService.getTopSellingProducts(allOrders, 10);
        
        // Calculate average order value
        Double avgOrderValue = totalOrders > 0 ? totalRevenue / totalOrders : 0;
        Double avgOrderValueInRange = ordersInRange > 0 ? revenueByDateRange / ordersInRange : 0;
        
        // Order status breakdown
        final Map<String, Long> statusBreakdown = orderService.getOrderStatusBreakdown(allOrders);
        
        // Calculate additional metrics for template
        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(finalStart, finalEnd.plusDays(1));
        Double avgRevenuePerDay = daysBetween > 0 ? revenueByDateRange / daysBetween : 0;
        String dateRangeDisplay = String.format("%s đến %s", 
                finalStart.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                finalEnd.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        String dateRangeShort = String.format("%s - %s",
                finalStart.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")),
                finalEnd.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")));
        
        // Build status chart data as JSON
        StringBuilder statusChartData = new StringBuilder("[");
        statusBreakdown.forEach((status, count) -> {
            if (statusChartData.length() > 1) statusChartData.append(",");
            statusChartData.append("{\"status\":\"").append(escapeJsonString(status)).append("\",\"count\":").append(count).append("}");
        });
        statusChartData.append("]");
        
        // Build top products chart data as JSON
        StringBuilder productsChartData = new StringBuilder("[");
        for (int i = 0; i < topProducts.size(); i++) {
            if (i > 0) productsChartData.append(",");
            Map<String, Object> product = topProducts.get(i);
            String productName = escapeJsonString(product.get("name").toString());
            Object revenueObj = product.get("revenue");
            String revenueValue = "0";
            
            // Extract numeric value from revenue (remove "đ" and spaces)
            if (revenueObj != null) {
                String revStr = revenueObj.toString().replaceAll("[^\\d.-]", "");
                if (!revStr.isEmpty()) {
                    revenueValue = revStr;
                }
            }
            
            productsChartData.append("{\"name\":\"").append(productName).append("\",")
                    .append("\"quantity\":").append(product.get("quantity")).append(",")
                    .append("\"revenue\":").append(revenueValue).append("}");
        }
        productsChartData.append("]");
        
        model.addAttribute("totalRevenue", formatCurrency(totalRevenue));
        model.addAttribute("revenueByDateRange", formatCurrency(revenueByDateRange));
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("ordersInRange", ordersInRange);
        model.addAttribute("avgOrderValue", formatCurrency(avgOrderValue));
        model.addAttribute("avgOrderValueInRange", formatCurrency(avgOrderValueInRange));
        model.addAttribute("topProducts", topProducts);
        model.addAttribute("statusBreakdown", statusBreakdown);
        model.addAttribute("statusChartData", statusChartData.toString());
        model.addAttribute("productsChartData", productsChartData.toString());
        model.addAttribute("startDate", finalStart);
        model.addAttribute("endDate", finalEnd);
        model.addAttribute("daysBetween", daysBetween);
        model.addAttribute("avgRevenuePerDay", formatCurrency(avgRevenuePerDay));
        model.addAttribute("dateRangeDisplay", dateRangeDisplay);
        model.addAttribute("dateRangeShort", dateRangeShort);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Quán lý doanh thu");
        
        return "admin/revenue";
    }

    // Inventory Management
    @GetMapping("/inventory")
    public String inventoryDashboard(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            Model model,
            HttpSession session) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            return "redirect:/login";
        }

        List<Product> allProducts = productService.findAll();
        
        // Filter by keyword if provided
        if (keyword != null && !keyword.isBlank()) {
            String lowerKeyword = keyword.toLowerCase();
            allProducts = allProducts.stream()
                    .filter(p -> p.getName().toLowerCase().contains(lowerKeyword))
                    .toList();
        }
        
        // Sort by selected option
        if (sortBy != null) {
            switch (sortBy) {
                case "low-stock":
                    allProducts = allProducts.stream()
                            .sorted((a, b) -> Integer.compare(a.getStockQuantity(), b.getStockQuantity()))
                            .toList();
                    break;
                case "high-stock":
                    allProducts = allProducts.stream()
                            .sorted((a, b) -> Integer.compare(b.getStockQuantity(), a.getStockQuantity()))
                            .toList();
                    break;
                case "price-asc":
                    allProducts = allProducts.stream()
                            .sorted((a, b) -> Double.compare(a.getPrice(), b.getPrice()))
                            .toList();
                    break;
                case "price-desc":
                    allProducts = allProducts.stream()
                            .sorted((a, b) -> Double.compare(b.getPrice(), a.getPrice()))
                            .toList();
                    break;
                default:
                    // Default: all products sorted by name
                    allProducts = allProducts.stream()
                            .sorted((a, b) -> a.getName().compareTo(b.getName()))
                            .toList();
            }
        }
        
        // Get low stock products (< 10 units)
        List<Product> lowStockProducts = allProducts.stream()
                .filter(p -> p.getStockQuantity() < 10)
                .toList();
        
        // Calculate total inventory value
        Double totalInventoryValue = allProducts.stream()
                .mapToDouble(p -> p.getPrice() * p.getStockQuantity())
                .sum();
        
        // Calculate total units in stock
        Integer totalUnitsInStock = allProducts.stream()
                .mapToInt(Product::getStockQuantity)
                .sum();
        
        model.addAttribute("products", allProducts);
        model.addAttribute("lowStockProducts", lowStockProducts);
        model.addAttribute("totalProducts", allProducts.size());
        model.addAttribute("totalUnitsInStock", totalUnitsInStock);
        model.addAttribute("totalInventoryValue", String.format("%.0f", totalInventoryValue));
        model.addAttribute("lowStockCount", lowStockProducts.size());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("sortBy", sortBy != null ? sortBy : "name");
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Quản lý tồn kho");
        
        return "admin/inventory";
    }

    // Update product stock
    @PostMapping("/inventory/update/{productId}")
    public String updateInventory(
            @PathVariable Long productId,
            @RequestParam Integer quantity,
            @RequestParam(required = false) String action,
            RedirectAttributes redirectAttributes,
            HttpSession session) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chỉ admin mới có quyền cập nhật tồn kho");
            return "redirect:/admin/inventory";
        }

        Product product = productService.findById(productId);
        if (product == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không tồn tại");
            return "redirect:/admin/inventory";
        }

        try {
            if ("set".equals(action)) {
                // Set exact quantity
                if (quantity < 0) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Số lượng không thể âm");
                    return "redirect:/admin/inventory";
                }
                product.setStockQuantity(quantity);
            } else if ("add".equals(action)) {
                // Add to quantity
                product.setStockQuantity(product.getStockQuantity() + quantity);
            } else if ("reduce".equals(action)) {
                // Reduce quantity
                int newQuantity = product.getStockQuantity() - quantity;
                if (newQuantity < 0) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Số lượng tồn kho không đủ");
                    return "redirect:/admin/inventory";
                }
                product.setStockQuantity(newQuantity);
            }

            productService.save(product);
            redirectAttributes.addFlashAttribute("successMessage", 
                    "Cập nhật tồn kho cho '" + product.getName() + "' thành công");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return "redirect:/admin/inventory";
    }

    // Bulk update inventory
    @PostMapping("/inventory/bulk-update")
    public String bulkUpdateInventory(
            @RequestParam(name = "productId", required = false) List<Long> productIds,
            @RequestParam(required = false) Integer addQuantity,
            @RequestParam(required = false) Integer setQuantity,
            RedirectAttributes redirectAttributes,
            HttpSession session) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chỉ admin mới có quyền cập nhật tồn kho");
            return "redirect:/admin/inventory";
        }

        if (productIds == null || productIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất một sản phẩm");
            return "redirect:/admin/inventory";
        }

        try {
            for (Long productId : productIds) {
                Product product = productService.findById(productId);
                if (product != null) {
                    if (setQuantity != null) {
                        if (setQuantity < 0) {
                            continue;
                        }
                        product.setStockQuantity(setQuantity);
                    } else if (addQuantity != null) {
                        product.setStockQuantity(product.getStockQuantity() + addQuantity);
                    }
                    productService.save(product);
                }
            }
            redirectAttributes.addFlashAttribute("successMessage", 
                    "Cập nhật tồn kho cho " + productIds.size() + " sản phẩm thành công");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return "redirect:/admin/inventory";
    }
}
