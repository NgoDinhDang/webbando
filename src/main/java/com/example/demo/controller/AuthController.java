package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.User;
import com.example.demo.service.CartService;
import com.example.demo.service.UserService;

import jakarta.servlet.http.HttpSession;

@Controller
public class AuthController {

    private final UserService userService;
    private final CartService cartService;

    public AuthController(UserService userService, CartService cartService) {
        this.userService = userService;
        this.cartService = cartService;
    }

    @GetMapping("/login")
    public String loginPage(Model model, HttpSession session) {
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Dang nhap");
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        User user = userService.login(username, password);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sai ten dang nhap, mat khau hoac tai khoan dang bi khoa.");
            return "redirect:/login";
        }
        cartService.mergeSessionCartToUser(user, session);
        session.setAttribute("currentUser", user);
        session.setAttribute("successMessage", "Dang nhap thanh cong voi quyen " + user.getRole() + ".");
        return "redirect:/";
    }

    @GetMapping("/register")
    public String registerPage(Model model, HttpSession session) {
        model.addAttribute("user", new User());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Dang ky");
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        if (userService.existsByUsername(user.getUsername())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ten dang nhap da ton tai.");
            return "redirect:/register";
        }
        if (user.getEmail() != null && !user.getEmail().isBlank() && userService.existsByEmail(user.getEmail())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email da ton tai.");
            return "redirect:/register";
        }
        user.setRole("USER");
        userService.register(user);
        redirectAttributes.addFlashAttribute("successMessage", "Dang ky thanh cong. Hay dang nhap.");
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/profile")
    public String profile(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            return "redirect:/login";
        }
        model.addAttribute("profile", userService.findById(currentUser.getId()));
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Tai khoan cua toi");
        return "auth/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam String email,
                                @RequestParam String phone,
                                @RequestParam String address,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            return "redirect:/login";
        }

        User existingByEmail = userService.findByEmail(email);
        if (existingByEmail != null && !existingByEmail.getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email da duoc su dung boi tai khoan khac.");
            return "redirect:/profile";
        }

        User updatedUser = userService.updateProfile(currentUser.getId(), fullName, email, phone, address);
        session.setAttribute("currentUser", updatedUser);
        redirectAttributes.addFlashAttribute("successMessage", "Cap nhat thong tin thanh cong.");
        return "redirect:/profile";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            return "redirect:/login";
        }
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Xac nhan mat khau moi khong khop.");
            return "redirect:/profile";
        }
        boolean changed = userService.changePassword(currentUser.getId(), currentPassword, newPassword);
        if (!changed) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mat khau hien tai khong dung.");
            return "redirect:/profile";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Doi mat khau thanh cong.");
        return "redirect:/profile";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model, HttpSession session) {
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Quen mat khau");
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email, RedirectAttributes redirectAttributes) {
        String token = userService.generateResetToken(email);
        if (token == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Khong tim thay tai khoan voi email nay.");
            return "redirect:/forgot-password";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Da tao link reset cho moi truong demo. Token: " + token);
        return "redirect:/reset-password?token=" + token;
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam String token, Model model, HttpSession session) {
        model.addAttribute("token", token);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Dat lai mat khau");
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam String token,
                                @RequestParam String newPassword,
                                @RequestParam String confirmPassword,
                                RedirectAttributes redirectAttributes) {
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Xac nhan mat khau moi khong khop.");
            return "redirect:/reset-password?token=" + token;
        }
        boolean reset = userService.resetPassword(token, newPassword);
        if (!reset) {
            redirectAttributes.addFlashAttribute("errorMessage", "Token reset khong hop le hoac da het han.");
            return "redirect:/forgot-password";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Dat lai mat khau thanh cong. Hay dang nhap.");
        return "redirect:/login";
    }

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String keyword, Model model, HttpSession session) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        model.addAttribute("users", userService.search(keyword));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("pageTitle", "Quan ly nguoi dung");
        return "auth/users";
    }

    @PostMapping("/users/toggle/{id}")
    public String toggleUser(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser != null && currentUser.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Khong the khoa tai khoan dang dang nhap.");
            return "redirect:/users";
        }
        userService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Da cap nhat trang thai tai khoan.");
        return "redirect:/users";
    }

    @PostMapping("/users/role/{id}")
    public String updateRole(@PathVariable Long id,
                             @RequestParam String role,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        userService.updateRole(id, role);
        redirectAttributes.addFlashAttribute("successMessage", "Da cap nhat vai tro nguoi dung.");
        return "redirect:/users";
    }

    @GetMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!HomeController.isAdmin(session)) {
            return "redirect:/login";
        }
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser != null && currentUser.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Khong the xoa tai khoan dang dang nhap.");
            return "redirect:/users";
        }
        userService.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Da xoa nguoi dung.");
        return "redirect:/users";
    }
}
