package com.example.demo.controller;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model, HttpSession session) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object message = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
        Object exception = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        
        model.addAttribute("status", status);
        model.addAttribute("message", message);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        
        if (exception != null) {
            model.addAttribute("exceptionMessage", ((Exception) exception).getMessage());
        }

        if (status != null) {
            int statusCode = Integer.parseInt(status.toString());
            if (statusCode == 404) {
                model.addAttribute("pageTitle", "Khong tim thay trang");
                return "error/404";
            } else if (statusCode == 500) {
                model.addAttribute("pageTitle", "Loi he thong");
                return "error/500";
            }
        }
        
        model.addAttribute("pageTitle", "Co loi xay ra");
        return "error/500";
    }
}
