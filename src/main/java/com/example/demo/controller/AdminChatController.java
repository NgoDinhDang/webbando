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

import com.example.demo.model.Chat;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.ChatService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin/chat")
public class AdminChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    public AdminChatController(ChatService chatService, UserRepository userRepository) {
        this.chatService = chatService;
        this.userRepository = userRepository;
    }

    /**
     * Trang quản lý chat - liệt kê danh sách user có tin nhắn
     */
    @GetMapping
    public String chatManagement(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            return "redirect:/login";
        }

        // Lấy danh sách user có tin nhắn
        List<User> usersWithMessages = chatService.getAllUsersWithMessages();
        Long unreadCount = chatService.countUnreadMessages();

        model.addAttribute("usersWithMessages", usersWithMessages);
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Quản lý Chat");

        return "admin/chat-management";
    }

    /**
     * Xem chi tiết chat với một user
     */
    @GetMapping("/{userId}")
    public String viewUserChat(
            @PathVariable Long userId,
            Model model,
            HttpSession session) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            return "redirect:/login";
        }

        // Lấy user cần chat
        User chatUser = userRepository.findById(userId).orElse(null);
        if (chatUser == null) {
            return "redirect:/admin/chat";
        }

        // Lấy lịch sử chat
        List<Chat> chatHistory = chatService.getChatHistory(chatUser);
        
        // Đánh dấu tất cả tin nhắn từ user là đã đọc
        chatService.markAllAsReadForUser(chatUser);

        // Số lượng tin nhắn chưa đọc
        Long unreadCount = chatService.countUnreadMessages();

        model.addAttribute("chatUser", chatUser);
        model.addAttribute("chatHistory", chatHistory);
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Chat với " + chatUser.getFullName());

        return "admin/chat-detail";
    }

    /**
     * Admin gửi tin nhắn
     */
    @PostMapping("/{userId}/send")
    public String sendMessageToUser(
            @PathVariable Long userId,
            @RequestParam String message,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            redirectAttributes.addFlashAttribute("error", "Bạn không có quyền thực hiện hành động này");
            return "redirect:/login";
        }

        User chatUser = userRepository.findById(userId).orElse(null);
        if (chatUser == null) {
            redirectAttributes.addFlashAttribute("error", "User không tồn tại");
            return "redirect:/admin/chat";
        }

        if (message == null || message.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Tin nhắn không được để trống");
            return "redirect:/admin/chat/" + userId;
        }

        try {
            chatService.sendMessageFromAdmin(chatUser, message);
            redirectAttributes.addFlashAttribute("success", "Tin nhắn đã được gửi");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi gửi tin nhắn: " + e.getMessage());
        }

        return "redirect:/admin/chat/" + userId;
    }
}
