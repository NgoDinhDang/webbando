package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.Category;
import com.example.demo.service.CategoryService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/category")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/admin")
    public String list(Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Quan ly danh muc");
        return "category/list";
    }

    @GetMapping("/admin/create")
    public String createForm(Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("category", new Category());
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Them danh muc");
        return "category/form";
    }

    @GetMapping("/admin/edit/{id}")
    public String editForm(@PathVariable Long id, Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        Category category = categoryService.findById(id);
        if (category == null) {
            return "redirect:/category/admin";
        }
        model.addAttribute("category", category);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Sua danh muc");
        return "category/form";
    }

    @PostMapping("/admin/save")
    public String save(@ModelAttribute Category category,
                       @RequestParam(required = false) Long parentId,
                       RedirectAttributes redirectAttributes,
                       HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        category.setParentCategory(parentId == null ? null : categoryService.findById(parentId));
        categoryService.save(category);
        redirectAttributes.addFlashAttribute("successMessage", "Luu danh muc thanh cong.");
        return "redirect:/category/admin";
    }

    @GetMapping("/admin/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        categoryService.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Xoa danh muc thanh cong.");
        return "redirect:/category/admin";
    }
}
