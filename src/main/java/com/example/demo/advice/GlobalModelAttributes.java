package com.example.demo.advice;

import java.util.List;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.example.demo.model.CartItem;
import com.example.demo.model.User;
import com.example.demo.service.CartService;
import com.example.demo.service.CategoryService;

import jakarta.servlet.http.HttpSession;

@ControllerAdvice
public class GlobalModelAttributes {

    private final CategoryService categoryService;
    private final CartService cartService;

    public GlobalModelAttributes(CategoryService categoryService, CartService cartService) {
        this.categoryService = categoryService;
        this.cartService = cartService;
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        return cartService.countItems(currentUser, session);
    }

    @ModelAttribute("cartItemsHeader")
    public List<CartItem> cartItemsHeader(HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        return cartService.getCart(currentUser, session);
    }

    @ModelAttribute("headerCategories")
    public Object headerCategories() {
        return categoryService.findRootCategories();
    }

    @ModelAttribute("sessionUser")
    public User sessionUser(HttpSession session) {
        return (User) session.getAttribute("currentUser");
    }
}
