package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserRepository userRepository;

    public AdminUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    private boolean isAdmin(HttpSession session) {
        Object userObj = session.getAttribute("loggedInUser");
        if (userObj == null) {
            return false;
        }
        User user = (User) userObj;
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    @GetMapping
    public String listUsers(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("activeMenu", "users");
        return "admin/users";
    }

    @GetMapping("/make-admin/{id}")
public String makeAdmin(@PathVariable Long id, HttpSession session) {
    if (!isAdmin(session)) {
        return "redirect:/access-denied";
    }

    try {
        User user = userRepository.findById(id).orElseThrow();
        user.setRole("ADMIN");
        userRepository.save(user);
        return "redirect:/admin/users?success=admin";
    } catch (Exception e) {
        e.printStackTrace();
        return "redirect:/admin/users?error=1";
    }
}

@GetMapping("/make-user/{id}")
public String makeUser(@PathVariable Long id, HttpSession session) {
    if (!isAdmin(session)) {
        return "redirect:/access-denied";
    }

    try {
        User user = userRepository.findById(id).orElseThrow();
        user.setRole("USER");
        userRepository.save(user);
        return "redirect:/admin/users?success=user";
    } catch (Exception e) {
        e.printStackTrace();
        return "redirect:/admin/users?error=1";
    }
}
}