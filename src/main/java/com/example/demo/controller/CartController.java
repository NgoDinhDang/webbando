package com.example.demo.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.CartItem;
import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.service.CartService;
import com.example.demo.service.ProductService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final ProductService productService;
    private final CartService cartService;

    public CartController(ProductService productService, CartService cartService) {
        this.productService = productService;
        this.cartService = cartService;
    }

    @PostMapping("/add/{productId}")
    public String addToCart(@PathVariable Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        Product product = productService.findById(productId);
        if (product == null || !product.isVisible()) {
            redirectAttributes.addFlashAttribute("errorMessage", "San pham khong ton tai.");
            return "redirect:/product";
        }

        int stock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        if (stock <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "San pham tam het hang.");
            return "redirect:/product/" + productId;
        }

        User currentUser = (User) session.getAttribute("currentUser");
        int safeQuantity = Math.max(quantity, 1);
        List<CartItem> currentCart = cartService.getCart(currentUser, session);
        int existingQuantity = currentCart.stream()
                .filter(item -> item.getProductId().equals(productId))
                .mapToInt(CartItem::getQuantity)
                .findFirst()
                .orElse(0);

        if (existingQuantity + safeQuantity > stock) {
            redirectAttributes.addFlashAttribute("errorMessage", "So luong vuot qua ton kho hien co.");
            return "redirect:/product/" + productId;
        }

        cartService.addItem(currentUser, session, product, safeQuantity);
        redirectAttributes.addFlashAttribute("successMessage", "Them vao gio hang thanh cong.");
        return "redirect:/cart";
    }

    @GetMapping
    public String viewCart(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        List<CartItem> cart = cartService.getCart(currentUser, session);
        model.addAttribute("cartItems", cart);
        model.addAttribute("total", cart.stream().mapToDouble(CartItem::getSubtotal).sum());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Gio hang");
        return "cart/view";
    }

    @PostMapping("/update/{productId}")
    public String update(@PathVariable Long productId,
                         @RequestParam int quantity,
                         RedirectAttributes redirectAttributes,
                         HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        Product product = productService.findById(productId);
        int stock = product != null && product.getStockQuantity() != null ? product.getStockQuantity() : 0;

        if (quantity > stock && stock > 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "So luong cap nhat vuot qua ton kho hien co.");
            return "redirect:/cart";
        }

        cartService.updateItem(currentUser, session, productId, quantity);
        redirectAttributes.addFlashAttribute("successMessage", "Cap nhat gio hang thanh cong.");
        return "redirect:/cart";
    }

    @GetMapping("/remove/{productId}")
    public String remove(@PathVariable Long productId, RedirectAttributes redirectAttributes, HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        cartService.removeItem(currentUser, session, productId);
        redirectAttributes.addFlashAttribute("successMessage", "Da xoa san pham khoi gio hang.");
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clear(HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            User currentUser = (User) session.getAttribute("currentUser");
            cartService.clearCart(currentUser, session);
            redirectAttributes.addFlashAttribute("successMessage", "Da xoa toan bo gio hang.");
        } catch (Exception e) {
            System.err.println("Error clearing cart: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Co loi khi xoa gio hang. Vui long thu lai.");
        }
        return "redirect:/cart";
    }
}
