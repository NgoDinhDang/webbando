package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.demo.model.Chat;
import com.example.demo.model.User;

@Repository
public interface ChatRepository extends JpaRepository<Chat, Long> {

    /**
     * Lấy tất cả tin nhắn của một user với admin
     * Sắp xếp theo thời gian tạo descending
     */
    List<Chat> findByUserOrderByCreatedAtDesc(User user);

    /**
     * Lấy tất cả tin nhắn của một user, sắp xếp ascending
     */
    List<Chat> findByUserOrderByCreatedAtAsc(User user);

    /**
     * Lấy tất cả tin nhắn chưa đọc của admin từ một user
     */
    @Query("SELECT c FROM Chat c WHERE c.user = :user AND c.senderType = 'USER' AND c.isRead = false ORDER BY c.createdAt ASC")
    List<Chat> findUnreadMessagesFromUser(@Param("user") User user);

    /**
     * Lấy số lượng tin nhắn chưa đọc từ tất cả user
     */
    @Query("SELECT COUNT(c) FROM Chat c WHERE c.senderType = 'USER' AND c.isRead = false")
    Long countUnreadMessages();

    /**
     * Lấy tất cả user có tin nhắn
     */
    @Query("SELECT c.user FROM Chat c GROUP BY c.user.id ORDER BY c.user.id")
    List<User> findAllUsersWithMessages();

    /**
     * Lấy tất cả tin nhắn chưa đọc từ một user
     */
    @Query("SELECT c FROM Chat c WHERE c.user = :user AND c.isRead = false")
    List<Chat> findAllUnreadByUser(@Param("user") User user);
}
