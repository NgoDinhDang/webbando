package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.model.Chat;
import com.example.demo.model.User;
import com.example.demo.repository.ChatRepository;

@Service
@Transactional
public class ChatService {

    private final ChatRepository chatRepository;

    public ChatService(ChatRepository chatRepository) {
        this.chatRepository = chatRepository;
    }

    /**
     * Gửi tin nhắn từ user
     */
    public Chat sendMessageFromUser(User user, String message) {
        if (user == null || message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException("User và message không được để trống");
        }
        
        Chat chat = new Chat(user, message.trim(), "USER");
        return chatRepository.save(chat);
    }

    /**
     * Gửi tin nhắn từ admin
     */
    public Chat sendMessageFromAdmin(User user, String message) {
        if (user == null || message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException("User và message không được để trống");
        }
        
        Chat chat = new Chat(user, message.trim(), "ADMIN");
        return chatRepository.save(chat);
    }

    /**
     * Lấy toàn bộ cuộc chat của một user
     */
    public List<Chat> getChatHistory(User user) {
        return chatRepository.findByUserOrderByCreatedAtAsc(user);
    }

    /**
     * Lấy tin nhắn chưa đọc từ user
     */
    public List<Chat> getUnreadMessagesFromUser(User user) {
        return chatRepository.findUnreadMessagesFromUser(user);
    }

    /**
     * Đánh dấu thư đã đọc
     */
    public void markAsRead(Long chatId) {
        chatRepository.findById(chatId).ifPresent(chat -> {
            chat.setIsRead(true);
            chatRepository.save(chat);
        });
    }

    /**
     * Đánh dấu tất cả tin nhắn từ user là đã đọc
     */
    public void markAllAsReadForUser(User user) {
        List<Chat> unreadMessages = chatRepository.findAllUnreadByUser(user);
        unreadMessages.forEach(chat -> chat.setIsRead(true));
        chatRepository.saveAll(unreadMessages);
    }

    /**
     * Lấy số lượng tin nhắn chưa đọc (cho admin dashboard)
     */
    public Long countUnreadMessages() {
        return chatRepository.countUnreadMessages();
    }

    /**
     * Lấy danh sách tất cả user có tin nhắn
     */
    public List<User> getAllUsersWithMessages() {
        return chatRepository.findAllUsersWithMessages();
    }

    /**
     * Lấy danh sách user với số lượng tin nhắn chưa đọc
     */
    public List<Chat> getLatestMessagePerUser() {
        List<User> users = getAllUsersWithMessages();
        return users.stream()
                .map(user -> chatRepository.findByUserOrderByCreatedAtDesc(user).stream().findFirst().orElse(null))
                .filter(chat -> chat != null)
                .toList();
    }

    /**
     * Xóa một tin nhắn
     */
    public void deleteChat(Long chatId) {
        chatRepository.deleteById(chatId);
    }

    /**
     * Lấy tin nhắn theo ID
     */
    public Chat getChatById(Long chatId) {
        return chatRepository.findById(chatId).orElse(null);
    }
}
