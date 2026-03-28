package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.dto.CartItem;
import com.example.demowebbanquanao.entity.CartItemEntity;
import com.example.demowebbanquanao.entity.OrderEntity;
import com.example.demowebbanquanao.entity.OrderItem;
import com.example.demowebbanquanao.entity.Product;
import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.CartItemRepository;
import com.example.demowebbanquanao.repository.OrderRepository;
import com.example.demowebbanquanao.repository.ProductRepository;
import com.example.demowebbanquanao.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
public class HomeController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CartItemRepository cartItemRepository;

    public HomeController(ProductRepository productRepository,
                          OrderRepository orderRepository,
                          UserRepository userRepository,
                          CartItemRepository cartItemRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.cartItemRepository = cartItemRepository;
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
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        List<CartItemEntity> cartItemEntities = cartItemRepository.findByUserId(userId);

        double subtotal = 0;
        for (CartItemEntity entity : cartItemEntities) {
            Optional<Product> productOptional = productRepository.findById(entity.getProductId());
            if (productOptional.isPresent()) {
                Product product = productOptional.get();
                subtotal += product.getPrice() * entity.getQuantity();
            }
        }

        model.addAttribute("subtotal", subtotal);
        model.addAttribute("currentPage", "checkout");
        return "checkout";
    }

    @Transactional
    @PostMapping("/checkout")
    public String saveOrder(@RequestParam String customerName,
                            @RequestParam String phone,
                            @RequestParam String address,
                            @RequestParam(required = false) String email,
                            @RequestParam(required = false) String note,
                            @RequestParam(required = false) String paymentMethod,
                            HttpSession session,
                            Model model) {

        Object loggedInUserObj = session.getAttribute("loggedInUser");
        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        List<CartItemEntity> cartItemEntities = cartItemRepository.findByUserId(userId);

        if (cartItemEntities == null || cartItemEntities.isEmpty()) {
            model.addAttribute("message",
                    "Giỏ hàng đang trống. Vui lòng thêm sản phẩm trước khi đặt hàng.");
            model.addAttribute("subtotal", 0);
            model.addAttribute("currentPage", "checkout");
            return "checkout";
        }

        double subtotal = 0;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItemEntity entity : cartItemEntities) {
            Optional<Product> productOptional = productRepository.findById(entity.getProductId());

            if (productOptional.isPresent()) {
                Product product = productOptional.get();

                int currentStock = product.getStock() != null ? product.getStock() : 0;
                int buyQuantity = entity.getQuantity();

                if (currentStock < buyQuantity) {
                    double currentSubtotal = 0;
                    for (CartItemEntity cartEntity : cartItemEntities) {
                        Optional<Product> p = productRepository.findById(cartEntity.getProductId());
                        if (p.isPresent()) {
                            currentSubtotal += p.get().getPrice() * cartEntity.getQuantity();
                        }
                    }

                    model.addAttribute("message",
                            "Sản phẩm '" + product.getName()
                                    + "' không đủ số lượng trong kho. Chỉ còn "
                                    + currentStock + " sản phẩm.");
                    model.addAttribute("subtotal", currentSubtotal);
                    model.addAttribute("currentPage", "checkout");
                    return "checkout";
                }

                int newStock = currentStock - buyQuantity;
                product.setStock(newStock);

                if (newStock == 0) {
                    product.setStatus("Hết hàng");
                } else if (newStock <= 5) {
                    product.setStatus("Sắp hết");
                } else {
                    product.setStatus("Còn hàng");
                }

                productRepository.save(product);

                double itemTotal = product.getPrice() * buyQuantity;
                subtotal += itemTotal;

                OrderItem orderItem = new OrderItem();
                orderItem.setProductId(product.getId());
                orderItem.setProductName(product.getName());
                orderItem.setPrice(product.getPrice());
                orderItem.setQuantity(buyQuantity);
                orderItem.setTotalPrice(itemTotal);

                orderItems.add(orderItem);
            }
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
        order.setStatus("Chờ xác nhận");

        for (OrderItem orderItem : orderItems) {
            orderItem.setOrder(order);
        }

        order.setOrderItems(orderItems);
        orderRepository.save(order);

        cartItemRepository.deleteByUserId(userId);
        session.setAttribute("cartCount", 0);

        model.addAttribute("successMessage",
                "Đơn hàng của bạn đã được ghi nhận thành công. Chúng tôi sẽ liên hệ xác nhận trong thời gian sớm nhất.");
        model.addAttribute("subtotal", 0);
        model.addAttribute("currentPage", "checkout");
        return "checkout";
    }

    @GetMapping("/login")
    public String login(Model model, HttpSession session) {
        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/";
        }

        model.addAttribute("currentPage", "login");
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String email,
                          @RequestParam String password,
                          HttpSession session,
                          Model model) {

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null || !user.getPassword().equals(password)) {
            model.addAttribute("message", "Sai email hoặc mật khẩu.");
            model.addAttribute("currentPage", "login");
            return "login";
        }

        session.setAttribute("loggedInUser", user);

        int cartCount = 0;
        List<CartItemEntity> cartItems = cartItemRepository.findByUserId(user.getId());
        for (CartItemEntity item : cartItems) {
            cartCount += item.getQuantity();
        }
        session.setAttribute("cartCount", cartCount);

        return "redirect:/";
    }

    @GetMapping("/register")
    public String register(Model model, HttpSession session) {
        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/";
        }

        model.addAttribute("currentPage", "register");
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String fullName,
                               @RequestParam String email,
                               @RequestParam String password,
                               Model model,
                               HttpSession session) {

        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/";
        }

        if (userRepository.findByEmail(email).isPresent()) {
            model.addAttribute("message", "Email đã tồn tại. Vui lòng dùng email khác.");
            model.addAttribute("currentPage", "register");
            return "register";
        }

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole("USER");

        userRepository.save(user);

        model.addAttribute("successMessage",
                "Tài khoản của bạn đã được tạo thành công. Hãy đăng nhập để tiếp tục mua sắm.");
        model.addAttribute("currentPage", "login");
        return "login";
    }

    @GetMapping("/profile")
    public String profile(Model model, HttpSession session) {
        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/login";
        }

        model.addAttribute("currentPage", "profile");
        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam String email,
                                HttpSession session,
                                Model model) {

        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;

        Optional<User> existingUserByEmail = userRepository.findByEmail(email);
        if (existingUserByEmail.isPresent()
                && !existingUserByEmail.get().getId().equals(loggedInUser.getId())) {
            model.addAttribute("message", "Email này đã được tài khoản khác sử dụng.");
            model.addAttribute("currentPage", "profile");
            return "profile";
        }

        User user = userRepository.findById(loggedInUser.getId()).orElse(null);
        if (user == null) {
            session.invalidate();
            return "redirect:/login";
        }

        user.setFullName(fullName);
        user.setEmail(email);
        userRepository.save(user);

        session.setAttribute("loggedInUser", user);

        model.addAttribute("successMessage", "Cập nhật thông tin tài khoản thành công.");
        model.addAttribute("currentPage", "profile");
        return "profile";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 HttpSession session,
                                 Model model) {

        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        User user = userRepository.findById(loggedInUser.getId()).orElse(null);

        if (user == null) {
            session.invalidate();
            return "redirect:/login";
        }

        if (!user.getPassword().equals(currentPassword)) {
            model.addAttribute("message", "Mật khẩu hiện tại không đúng.");
            model.addAttribute("currentPage", "profile");
            return "profile";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("message", "Mật khẩu mới và xác nhận mật khẩu không khớp.");
            model.addAttribute("currentPage", "profile");
            return "profile";
        }

        if (newPassword.length() < 6) {
            model.addAttribute("message", "Mật khẩu mới phải có ít nhất 6 ký tự.");
            model.addAttribute("currentPage", "profile");
            return "profile";
        }

        if (newPassword.equals(currentPassword)) {
            model.addAttribute("message", "Mật khẩu mới không được trùng với mật khẩu hiện tại.");
            model.addAttribute("currentPage", "profile");
            return "profile";
        }

        user.setPassword(newPassword);
        userRepository.save(user);

        session.setAttribute("loggedInUser", user);

        model.addAttribute("successMessage", "Đổi mật khẩu thành công.");
        model.addAttribute("currentPage", "profile");
        return "profile";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("currentPage", "");
        return "access-denied";
    }
}