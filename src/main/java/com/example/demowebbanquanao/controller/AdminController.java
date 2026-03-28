package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.entity.OrderEntity;
import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.OrderRepository;
import com.example.demowebbanquanao.repository.ProductRepository;
import com.example.demowebbanquanao.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class AdminController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public AdminController(ProductRepository productRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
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

    @GetMapping("/admin")
public String adminDashboard(HttpSession session, Model model) {
    if (!isAdmin(session)) {
        return "redirect:/access-denied";
    }

    List<OrderEntity> orders = orderRepository.findAll();

    double totalRevenue = orders.stream()
        .filter(order -> "Hoàn thành".equalsIgnoreCase(order.getStatus()))
        .mapToDouble(order -> order.getTotalPrice() != null ? order.getTotalPrice() : 0.0)
        .sum();

    long pendingOrders = orders.stream()
            .filter(order -> "Chờ xác nhận".equalsIgnoreCase(order.getStatus()))
            .count();

    long shippingOrders = orders.stream()
            .filter(order -> "Đang giao".equalsIgnoreCase(order.getStatus()))
            .count();

    long completedOrders = orders.stream()
            .filter(order -> "Hoàn thành".equalsIgnoreCase(order.getStatus()))
            .count();

    long cancelledOrders = orders.stream()
            .filter(order -> "Đã hủy".equalsIgnoreCase(order.getStatus()))
            .count();

    double averageOrderValue = completedOrders == 0 ? 0 : totalRevenue / completedOrders;

    model.addAttribute("totalProducts", productRepository.count());
    model.addAttribute("totalOrders", orderRepository.count());
    model.addAttribute("totalUsers", userRepository.count());

    model.addAttribute("totalRevenue", totalRevenue);
    model.addAttribute("pendingOrders", pendingOrders);
    model.addAttribute("shippingOrders", shippingOrders);
    model.addAttribute("completedOrders", completedOrders);
    model.addAttribute("cancelledOrders", cancelledOrders);
    model.addAttribute("averageOrderValue", averageOrderValue);

    model.addAttribute("latestOrders", orders);
    model.addAttribute("activeMenu", "dashboard");

    return "admin/dashboard";
}
}