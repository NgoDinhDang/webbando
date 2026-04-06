package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.CartEntry;

public interface CartEntryRepository extends JpaRepository<CartEntry, Long> {

    List<CartEntry> findByUserId(Long userId);

    Optional<CartEntry> findByUserIdAndProductId(Long userId, Long productId);

    void deleteByUserId(Long userId);

    long countByUserId(Long userId);
}
