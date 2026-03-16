package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.dto.CartItem;
import com.example.demowebbanquanao.entity.OrderEntity;
import com.example.demowebbanquanao.entity.OrderItem;
import com.example.demowebbanquanao.repository.OrderRepository;
import com.example.demowebbanquanao.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller
public class HomeController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public HomeController(ProductRepository productRepository,
                          OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("featuredProducts",
                productRepository.findAll().stream().limit(4).toList());
        model.addAttribute("currentPage", "home");
        return "index";
    }

    @GetMapping("/checkout")
    public String checkout(Model model, HttpSession session) {
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");

        if (cart == null) {
            cart = new ArrayList<>();
        }

        double subtotal = 0;
        for (CartItem item : cart) {
            subtotal += item.getTotalPrice();
        }

        model.addAttribute("subtotal", subtotal);
        model.addAttribute("currentPage", "checkout");
        return "checkout";
    }

    @PostMapping("/checkout")
    public String saveOrder(@RequestParam String customerName,
                            @RequestParam String phone,
                            @RequestParam String address,
                            @RequestParam(required = false) String email,
                            @RequestParam(required = false) String note,
                            @RequestParam(required = false) String paymentMethod,
                            HttpSession session,
                            Model model) {

        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");

        if (cart == null || cart.isEmpty()) {
            model.addAttribute("message",
                    "Giỏ hàng đang trống. Vui lòng thêm sản phẩm trước khi đặt hàng.");
            model.addAttribute("subtotal", 0);
            model.addAttribute("currentPage", "checkout");
            return "checkout";
        }

        double subtotal = 0;
        for (CartItem item : cart) {
            subtotal += item.getTotalPrice();
        }

        double shippingFee = "cod".equals(paymentMethod) ? 30000 : 0;
        double total = subtotal + shippingFee;

        OrderEntity order = new OrderEntity();
        order.setCustomerName(customerName);
        order.setPhone(phone);
        order.setAddress(address);
        order.setEmail(email);
        order.setNote(note);
        order.setPaymentMethod(paymentMethod);
        order.setTotalPrice(total);
        order.setOrderDate(LocalDateTime.now());

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem item : cart) {
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(item.getProductId());
            orderItem.setProductName(item.getName());
            orderItem.setPrice(item.getPrice());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setTotalPrice(item.getTotalPrice());
            orderItem.setOrder(order);

            orderItems.add(orderItem);
        }

        order.setOrderItems(orderItems);
        orderRepository.save(order);

        session.setAttribute("cart", new ArrayList<CartItem>());
        session.setAttribute("cartCount", 0);

        model.addAttribute("successMessage",
                "Đơn hàng của bạn đã được ghi nhận thành công. Chúng tôi sẽ liên hệ xác nhận trong thời gian sớm nhất.");
        model.addAttribute("subtotal", 0);
        model.addAttribute("currentPage", "checkout");

        return "checkout";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("currentPage", "login");
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("currentPage", "register");
        return "register";
    }
}