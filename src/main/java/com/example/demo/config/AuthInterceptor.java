package com.example.demo.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.demo.model.User;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        User currentUser = session == null ? null : (User) session.getAttribute("currentUser");
        String path = request.getRequestURI();

        if (currentUser != null && !currentUser.isActive()) {
            session.invalidate();
            response.sendRedirect("/login");
            return false;
        }

        if (path.startsWith("/product/admin")
                || path.startsWith("/category/admin")
                || path.startsWith("/order/admin")
                || path.startsWith("/users")) {
            if (currentUser == null) {
                response.sendRedirect("/login");
                return false;
            }
            if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
                if (session != null) {
                    session.setAttribute("errorMessage", "Ban khong co quyen truy cap khu vuc quan tri.");
                }
                response.sendRedirect("/");
                return false;
            }
        }

        if ((path.startsWith("/order/") || path.startsWith("/profile"))
                && !path.startsWith("/order/admin")
                && currentUser == null) {
            response.sendRedirect("/login");
            return false;
        }

        return true;
    }
}
