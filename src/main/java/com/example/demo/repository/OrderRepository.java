package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.model.Order;
import com.example.demo.model.User;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserOrderByOrderDateDesc(User user);

    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);

    @Query("select case when count(o) > 0 then true else false end from Order o join o.orderDetails d where o.user.id = :userId and d.product.id = :productId and o.status <> 'CANCELLED'")
    boolean existsPurchasedProduct(@Param("userId") Long userId, @Param("productId") Long productId);
}
