package com.example.demo.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.model.Chat;
import com.example.demo.model.User;
import com.example.demo.service.ChatService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * Trang chat cho user - hiển thị lịch sử chat với admin
     */
    @GetMapping
    public String chatPage(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("currentUser");
        
        if (currentUser == null) {
            return "redirect:/login";
        }

        // Lấy lịch sử chat
        List<Chat> chatHistory = chatService.getChatHistory(currentUser);
        
        // Đánh dấu tất cả tin nhắn từ admin là đã đọc
        chatService.markAllAsReadForUser(currentUser);

        model.addAttribute("chatHistory", chatHistory);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("pageTitle", "Chat với Admin");

        return "chat/user-chat";
    }

    /**
     * Gửi tin nhắn từ user
     */
    @PostMapping("/send")
    public String sendMessage(
            @RequestParam String message,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        
        User currentUser = (User) session.getAttribute("currentUser");
        
        if (currentUser == null) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng đăng nhập trước");
            return "redirect:/login";
        }

        if (message == null || message.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Tin nhắn không được để trống");
            return "redirect:/chat";
        }

        try {
            chatService.sendMessageFromUser(currentUser, message);
            redirectAttributes.addFlashAttribute("success", "Tin nhắn đã được gửi");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi gửi tin nhắn: " + e.getMessage());
        }

        return "redirect:/chat";
    }
}
