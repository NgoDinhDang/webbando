package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.Category;
import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.service.CategoryService;
import com.example.demo.service.ProductService;
import com.example.demo.service.ReviewService;

import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/product")
public class ProductController {

    private static final String UPLOAD_DIR = "uploads";
    private static final String DEFAULT_IMAGE = "/images/product-placeholder.svg";
    private static final int PAGE_SIZE = 9;

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;

    public ProductController(ProductService productService, CategoryService categoryService, ReviewService reviewService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.reviewService = reviewService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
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
        model.addAttribute("pageTitle", "San pham");
        return "product/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, HttpSession session) {
        Product product = productService.findById(id);
        if (product == null || !product.isVisible()) {
            return "redirect:/product";
        }
        User currentUser = (User) session.getAttribute("currentUser");
        List<Product> relatedProducts = productService.relatedProducts(product);
        var reviews = reviewService.findByProduct(id);

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", relatedProducts == null ? Collections.emptyList() : relatedProducts);
        model.addAttribute("reviews", reviews == null ? Collections.emptyList() : reviews);
        model.addAttribute("averageRating", reviewService.averageRating(id));
        model.addAttribute("canReview", currentUser != null && reviewService.canReview(currentUser.getId(), id));
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Chi tiet san pham");
        return "product/detail";
    }

    @PostMapping("/{id}/review")
    public String addReview(@PathVariable Long id,
                            @RequestParam int rating,
                            @RequestParam String comment,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui long dang nhap de danh gia san pham.");
            return "redirect:/login";
        }
        Product product = productService.findById(id);
        if (product == null) {
            return "redirect:/product";
        }
        if (!reviewService.canReview(currentUser.getId(), id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ban chi co the danh gia sau khi da mua san pham va moi san pham chi danh gia mot lan.");
            return "redirect:/product/" + id;
        }
        int safeRating = Math.max(1, Math.min(5, rating));
        reviewService.saveReview(currentUser, product, safeRating, comment);
        redirectAttributes.addFlashAttribute("successMessage", "Danh gia san pham thanh cong.");
        return "redirect:/product/" + id;
    }

    @GetMapping("/admin")
    public String adminList(Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("products", productService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Quan ly san pham");
        return "product/admin-list";
    }

    @GetMapping("/admin/create")
    public String createForm(Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        Product product = new Product();
        product.setVisible(true);
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Them san pham");
        return "product/form";
    }

    @GetMapping("/admin/edit/{id}")
    public String editForm(@PathVariable Long id, Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        Product product = productService.findById(id);
        if (product == null) {
            return "redirect:/product/admin";
        }
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Sua san pham");
        return "product/form";
    }

    @PostMapping("/admin/save")
    public String save(@ModelAttribute Product product,
                       @RequestParam Long categoryId,
                       @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
                       RedirectAttributes redirectAttributes,
                       HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }

        Category category = categoryService.findById(categoryId);
        if (category == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Danh muc khong ton tai.");
            return "redirect:/product/admin";
        }
        product.setCategory(category);

        Product existingProduct = product.getId() != null ? productService.findById(product.getId()) : null;
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                product.setImage(storeImage(imageFile));
            } else if (existingProduct != null && existingProduct.getImage() != null && !existingProduct.getImage().isBlank()) {
                product.setImage(existingProduct.getImage());
            } else {
                product.setImage(DEFAULT_IMAGE);
            }
        } catch (IOException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Khong the tai anh len. Vui long thu lai.");
            return product.getId() == null ? "redirect:/product/admin/create" : "redirect:/product/admin/edit/" + product.getId();
        }

        if (existingProduct != null && product.getCreatedAt() == null) {
            product.setCreatedAt(existingProduct.getCreatedAt());
        }

        productService.save(product);
        redirectAttributes.addFlashAttribute("successMessage", "Luu san pham thanh cong.");
        return "redirect:/product/admin";
    }

    @GetMapping("/admin/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        productService.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Xoa san pham thanh cong.");
        return "redirect:/product/admin";
    }

    private String storeImage(MultipartFile imageFile) throws IOException {
        String originalFilename = imageFile.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String fileName = UUID.randomUUID() + extension;
        Path uploadPath = Paths.get(UPLOAD_DIR).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
        Files.copy(imageFile.getInputStream(), uploadPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + fileName;
    }
}
