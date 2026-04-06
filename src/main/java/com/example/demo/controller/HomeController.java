package com.example.demo.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.service.CategoryService;
import com.example.demo.service.ProductService;

import jakarta.servlet.http.HttpSession;

@Controller
public class HomeController {

    private static final int PAGE_SIZE = 8;

    private final ProductService productService;
    private final CategoryService categoryService;

    public HomeController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Double minPrice,
                       @RequestParam(required = false) Double maxPrice,
                       @RequestParam(required = false) String sort,
                       @RequestParam(defaultValue = "1") int page,
                       Model model,
                       HttpSession session) {
        List<Product> allProducts = productService.filterProducts(keyword, categoryId, minPrice, maxPrice, sort);
        int totalPages = Math.max(1, (int) Math.ceil((double) allProducts.size() / PAGE_SIZE));
        int currentPage = Math.min(Math.max(page, 1), totalPages);
        int fromIndex = Math.min((currentPage - 1) * PAGE_SIZE, allProducts.size());
        int toIndex = Math.min(fromIndex + PAGE_SIZE, allProducts.size());

        model.addAttribute("products", allProducts.subList(fromIndex, toIndex));
        model.addAttribute("featuredProducts", productService.featuredProducts());
        model.addAttribute("latestProducts", productService.latestProducts());
        model.addAttribute("categories", categoryService.findRootCategories());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sort", sort == null ? "latest" : sort);
        model.addAttribute("page", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalProducts", allProducts.size());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("successMessage", session.getAttribute("successMessage"));
        model.addAttribute("errorMessage", session.getAttribute("errorMessage"));
        session.removeAttribute("successMessage");
        session.removeAttribute("errorMessage");
        model.addAttribute("pageTitle", "Trang chu");
        return "home/index";
    }

    public static boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }

    public static boolean isLoggedIn(HttpSession session) {
        return session.getAttribute("currentUser") != null;
    }
}
