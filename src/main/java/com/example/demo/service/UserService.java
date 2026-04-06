package com.example.demo.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;

    public UserService(UserRepository userRepository, PasswordService passwordService) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public List<User> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String normalized = keyword.trim();
        return userRepository.findByEmailContainingIgnoreCaseOrUsernameContainingIgnoreCase(normalized, normalized);
    }

    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    public User findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmail(email.trim()).orElse(null);
    }

    public boolean existsByUsername(String username) {
        return userRepository.findByUsername(username).isPresent();
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return userRepository.findByEmail(email.trim()).isPresent();
    }

    public User register(User user) {
        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("USER");
        }
        user.setActive(true);
        user.setPassword(passwordService.encode(user.getPassword()));
        return userRepository.save(user);
    }

    public User login(String username, String password) {
        return userRepository.findByUsername(username)
                .filter(User::isActive)
                .filter(user -> passwordService.matches(password, user.getPassword()))
                .orElse(null);
    }

    public User updateProfile(Long userId, String fullName, String email, String phone, String address) {
        User user = findById(userId);
        if (user == null) {
            return null;
        }
        user.setFullName(fullName);
        user.setEmail(email == null || email.isBlank() ? null : email.trim());
        user.setPhone(phone);
        user.setAddress(address);
        return userRepository.save(user);
    }

    public boolean changePassword(Long userId, String currentPassword, String newPassword) {
        User user = findById(userId);
        if (user == null || !passwordService.matches(currentPassword, user.getPassword())) {
            return false;
        }
        user.setPassword(passwordService.encode(newPassword));
        userRepository.save(user);
        return true;
    }

    public String generateResetToken(String email) {
        User user = findByEmail(email);
        if (user == null) {
            return null;
        }
        String token = UUID.randomUUID().toString();
        user.setAddress((user.getAddress() == null ? "" : user.getAddress() + "\n") + "RESET_TOKEN:" + token);
        userRepository.save(user);
        return token;
    }

    public boolean resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            return false;
        }
        for (User user : userRepository.findAll()) {
            String address = user.getAddress();
            if (address != null && address.contains("RESET_TOKEN:" + token)) {
                user.setPassword(passwordService.encode(newPassword));
                user.setAddress(address.replace("RESET_TOKEN:" + token, "").trim());
                userRepository.save(user);
                return true;
            }
        }
        return false;
    }

    public User save(User user) {
        return userRepository.save(user);
    }

    public void toggleActive(Long id) {
        User user = findById(id);
        if (user != null) {
            user.setActive(!user.isActive());
            userRepository.save(user);
        }
    }

    public void updateRole(Long id, String role) {
        User user = findById(id);
        if (user != null && role != null && !role.isBlank()) {
            user.setRole(role);
            userRepository.save(user);
        }
    }

    public void deleteById(Long id) {
        userRepository.deleteById(id);
    }
}
