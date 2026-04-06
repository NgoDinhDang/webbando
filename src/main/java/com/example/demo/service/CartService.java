package com.example.demo.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.model.CartEntry;
import com.example.demo.model.CartItem;
import com.example.demo.model.Product;
import com.example.demo.model.User;
import com.example.demo.repository.CartEntryRepository;
import com.example.demo.repository.ProductRepository;

import jakarta.servlet.http.HttpSession;

@Service
@Transactional
public class CartService {

    private final CartEntryRepository cartEntryRepository;
    private final ProductRepository productRepository;

    public CartService(CartEntryRepository cartEntryRepository, ProductRepository productRepository) {
        this.cartEntryRepository = cartEntryRepository;
        this.productRepository = productRepository;
    }

    @SuppressWarnings("unchecked")
    public List<CartItem> getCart(User user, HttpSession session) {
        if (user != null) {
            return cartEntryRepository.findByUserId(user.getId()).stream()
                    .map(this::toCartItem)
                    .toList();
        }
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    public int countItems(User user, HttpSession session) {
        return getCart(user, session).stream().mapToInt(CartItem::getQuantity).sum();
    }

    public void addItem(User user, HttpSession session, Product product, int quantity) {
        if (user == null) {
            List<CartItem> cart = getCart(null, session);
            for (CartItem item : cart) {
                if (item.getProductId().equals(product.getId())) {
                    item.setQuantity(item.getQuantity() + quantity);
                    item.setAvailableStock(product.getStockQuantity() == null ? 0 : product.getStockQuantity());
                    return;
                }
            }
            cart.add(new CartItem(product, quantity));
            return;
        }

        CartEntry entry = cartEntryRepository.findByUserIdAndProductId(user.getId(), product.getId()).orElse(null);
        if (entry == null) {
            entry = new CartEntry();
            entry.setUser(user);
            entry.setProduct(product);
            entry.setQuantity(quantity);
        } else {
            entry.setQuantity(entry.getQuantity() + quantity);
        }
        cartEntryRepository.save(entry);
    }

    public void updateItem(User user, HttpSession session, Long productId, int quantity) {
        if (user == null) {
            List<CartItem> cart = getCart(null, session);
            cart.removeIf(item -> {
                if (item.getProductId().equals(productId)) {
                    if (quantity > 0) {
                        item.setQuantity(quantity);
                        return false;
                    }
                    return true;
                }
                return false;
            });
            return;
        }

        CartEntry entry = cartEntryRepository.findByUserIdAndProductId(user.getId(), productId).orElse(null);
        if (entry == null) {
            return;
        }
        if (quantity > 0) {
            entry.setQuantity(quantity);
            cartEntryRepository.save(entry);
        } else {
            cartEntryRepository.delete(entry);
        }
    }

    public void removeItem(User user, HttpSession session, Long productId) {
        if (user == null) {
            getCart(null, session).removeIf(item -> item.getProductId().equals(productId));
            return;
        }
        cartEntryRepository.findByUserIdAndProductId(user.getId(), productId)
                .ifPresent(cartEntryRepository::delete);
    }

    @Transactional
    public void clearCart(User user, HttpSession session) {
        System.out.println("=== CLEARING CART ===");
        System.out.println("User: " + (user != null ? user.getId() + " (" + user.getUsername() + ")" : "Anonymous"));
        
        try {
            // Always clear session cart first
            List<CartItem> emptyCart = new ArrayList<>();
            session.setAttribute("cart", emptyCart);
            System.out.println("Session cart cleared");
            
            // Then clear database cart if user is logged in
            if (user != null && user.getId() != null) {
                List<CartEntry> entries = cartEntryRepository.findByUserId(user.getId());
                System.out.println("Found " + entries.size() + " cart entries for user " + user.getId());
                
                if (!entries.isEmpty()) {
                    cartEntryRepository.deleteAll(entries);
                    System.out.println("Deleted all cart entries");
                }
                
                long countAfter = cartEntryRepository.countByUserId(user.getId());
                System.out.println("Cart entries after delete: " + countAfter);
                System.out.println("Database cart cleared successfully");
            }
            
            System.out.println("=== CART CLEARED SUCCESSFULLY ===");
        } catch (Exception e) {
            System.err.println("=== ERROR CLEARING CART ===");
            System.err.println("Error message: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to clear cart: " + e.getMessage(), e);
        }
    }

    public void mergeSessionCartToUser(User user, HttpSession session) {
        if (user == null) {
            return;
        }
        List<CartItem> sessionCart = getCart(null, session);
        if (sessionCart.isEmpty()) {
            return;
        }
        for (CartItem item : new ArrayList<>(sessionCart)) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product == null || !product.isVisible()) {
                continue;
            }
            addItem(user, session, product, item.getQuantity());
        }
        session.setAttribute("cart", new ArrayList<CartItem>());
    }

    private CartItem toCartItem(CartEntry entry) {
        CartItem item = new CartItem(entry.getProduct(), entry.getQuantity() == null ? 0 : entry.getQuantity());
        item.setAvailableStock(entry.getProduct() != null && entry.getProduct().getStockQuantity() != null ? entry.getProduct().getStockQuantity() : 0);
        return item;
    }
}
