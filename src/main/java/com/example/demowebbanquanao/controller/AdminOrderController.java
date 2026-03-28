package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.entity.OrderEntity;
import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.OrderRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderRepository orderRepository;

    public AdminOrderController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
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
    public String listOrders(@RequestParam(value = "status", required = false) String status,
                             HttpSession session,
                             Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        List<OrderEntity> allOrders = orderRepository.findAll();

        long pendingCount = allOrders.stream()
                .filter(order -> "Chờ xác nhận".equalsIgnoreCase(order.getStatus()))
                .count();

        long shippingCount = allOrders.stream()
                .filter(order -> "Đang giao".equalsIgnoreCase(order.getStatus()))
                .count();

        long completedCount = allOrders.stream()
                .filter(order -> "Hoàn thành".equalsIgnoreCase(order.getStatus()))
                .count();

        long cancelledCount = allOrders.stream()
                .filter(order -> "Đã hủy".equalsIgnoreCase(order.getStatus()))
                .count();

        List<OrderEntity> orders = allOrders;
        if (status != null && !status.isBlank()) {
            orders = allOrders.stream()
                    .filter(order -> status.equalsIgnoreCase(order.getStatus()))
                    .toList();
        }

        model.addAttribute("orders", orders);
        model.addAttribute("selectedStatus", status);

        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("shippingCount", shippingCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("cancelledCount", cancelledCount);
        model.addAttribute("allCount", allOrders.size());
        model.addAttribute("activeMenu", "orders");
        return "admin/orders";
    }

    @GetMapping("/{id}")
    public String orderDetail(@PathVariable Long id, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        OrderEntity order = orderRepository.findById(id).orElseThrow();
        model.addAttribute("order", order);
        model.addAttribute("activeMenu", "products");
        return "admin/order-detail";
    }

    @GetMapping("/update-status/{id}")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam String status,
                                    HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        try {
            OrderEntity order = orderRepository.findById(id).orElseThrow();
            order.setStatus(status);
            orderRepository.save(order);

            return "redirect:/admin/orders/" + id + "?success=1";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/orders/" + id + "?error=1";
        }
    }
}