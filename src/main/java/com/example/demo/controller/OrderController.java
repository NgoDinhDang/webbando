package com.example.demo.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.CartItem;
import com.example.demo.model.User;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/order")
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    public OrderController(OrderService orderService, CartService cartService) {
        this.orderService = orderService;
        this.cartService = cartService;
    }

    @GetMapping("/checkout")
    public String checkoutPage(Model model, HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return "redirect:/login";
        }
        List<CartItem> cartItems = cartService.getCart(user, session);
        if (cartItems.isEmpty()) {
            return "redirect:/cart";
        }
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("total", cartItems.stream().mapToDouble(CartItem::getSubtotal).sum());
        model.addAttribute("profile", user);
        model.addAttribute("currentUser", user);
        model.addAttribute("pageTitle", "Thanh toan");
        return "order/checkout";
    }

    @PostMapping("/checkout")
    public String checkout(@RequestParam(required = false) String shippingAddress,
                           @RequestParam(required = false) String phoneNumber,
                           @RequestParam(required = false) String paymentMethod,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        System.out.println("=== CHECKOUT START ===");
        long startTime = System.currentTimeMillis();
        
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            System.out.println("User is null, redirecting to login");
            redirectAttributes.addFlashAttribute("errorMessage", "Vui long dang nhap truoc khi dat hang.");
            return "redirect:/login";
        }

        List<CartItem> cartItems = cartService.getCart(user, session);
        System.out.println("Cart items count: " + cartItems.size());
        if (cartItems.isEmpty()) {
            System.out.println("Cart is empty");
            redirectAttributes.addFlashAttribute("errorMessage", "Gio hang dang trong.");
            return "redirect:/cart";
        }

        // Validate input
        if (shippingAddress == null || shippingAddress.trim().isEmpty()) {
            System.out.println("Address is empty");
            redirectAttributes.addFlashAttribute("errorMessage", "Vui long nhap dia chi giao hang.");
            return "redirect:/order/checkout";
        }
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            System.out.println("Phone is empty");
            redirectAttributes.addFlashAttribute("errorMessage", "Vui long nhap so dien thoai.");
            return "redirect:/order/checkout";
        }
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            System.out.println("Payment method is empty");
            redirectAttributes.addFlashAttribute("errorMessage", "Vui long chon phuong thuc thanh toan.");
            return "redirect:/order/checkout";
        }

        try {
            System.out.println("Creating order...");
            long orderStart = System.currentTimeMillis();
            orderService.placeOrder(user, cartItems, shippingAddress.trim(), phoneNumber.trim(), paymentMethod);
            long orderEnd = System.currentTimeMillis();
            System.out.println("Order created successfully in " + (orderEnd - orderStart) + "ms");
            
            System.out.println("Clearing cart...");
            long cartStart = System.currentTimeMillis();
            cartService.clearCart(user, session);
            long cartEnd = System.currentTimeMillis();
            System.out.println("Cart cleared in " + (cartEnd - cartStart) + "ms");
            
            long totalTime = System.currentTimeMillis() - startTime;
            System.out.println("=== CHECKOUT SUCCESS === Total time: " + totalTime + "ms");
            redirectAttributes.addFlashAttribute("successMessage", "Dat hang thanh cong!");
            return "redirect:/order/my-orders";
        } catch (Exception e) {
            System.err.println("Error during checkout: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Co loi xay ra: " + e.getMessage());
            return "redirect:/order/checkout";
        }
    }

    @GetMapping("/my-orders")
    public String myOrders(Model model, HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("orders", orderService.findByUser(user));
        model.addAttribute("currentUser", user);
        model.addAttribute("pageTitle", "Don hang cua toi");
        return "order/my-orders";
    }

    @GetMapping("/my-orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return "redirect:/login";
        }
        var order = orderService.findById(id);
        if (order == null || order.getUser() == null || !order.getUser().getId().equals(user.getId())) {
            return "redirect:/order/my-orders";
        }
        model.addAttribute("order", order);
        model.addAttribute("currentUser", user);
        model.addAttribute("pageTitle", "Chi tiet don hang");
        return "order/detail";
    }

    @GetMapping("/my-orders/{id}/invoice")
    public String myInvoice(@PathVariable Long id, Model model, HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return "redirect:/login";
        }
        var order = orderService.findById(id);
        if (order == null || order.getUser() == null || !order.getUser().getId().equals(user.getId())) {
            return "redirect:/order/my-orders";
        }
        model.addAttribute("order", order);
        model.addAttribute("currentUser", user);
        model.addAttribute("pageTitle", "Hoa don");
        return "order/invoice";
    }

    @PostMapping("/cancel/{id}")
    public String cancelOrder(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return "redirect:/login";
        }
        boolean cancelled = orderService.cancelOrder(id, user.getId());
        if (!cancelled) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chi co the huy don dang cho xac nhan.");
            return "redirect:/order/my-orders";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Huy don hang thanh cong.");
        return "redirect:/order/my-orders/" + id;
    }

    @GetMapping("/admin")
    public String adminOrders(@RequestParam(required = false) String keyword,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate orderDate,
                              Model model,
                              HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        List<com.example.demo.model.Order> orders = orderService.searchOrders(keyword, orderDate);
        model.addAttribute("orders", orders);
        model.addAttribute("orderCount", orders.size());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("orderDate", orderDate);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Quan ly don hang");
        return "order/admin-list";
    }

    @GetMapping("/admin/{id}")
    public String adminOrderDetail(@PathVariable Long id, Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        var order = orderService.findById(id);
        if (order == null) {
            return "redirect:/order/admin";
        }
        model.addAttribute("order", order);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Chi tiet don hang");
        return "order/admin-detail";
    }

    @GetMapping("/admin/{id}/invoice")
    public String adminInvoice(@PathVariable Long id, Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        var order = orderService.findById(id);
        if (order == null) {
            return "redirect:/order/admin";
        }
        model.addAttribute("order", order);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Hoa don");
        return "order/invoice";
    }

    @PostMapping("/admin/status/{id}")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        orderService.updateStatus(id, status);
        redirectAttributes.addFlashAttribute("successMessage", "Da cap nhat trang thai don hang.");
        return "redirect:/order/admin/" + id;
    }
}
