package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.dto.CartItem;
import com.example.demowebbanquanao.entity.CartItemEntity;
import com.example.demowebbanquanao.entity.Product;
import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.CartItemRepository;
import com.example.demowebbanquanao.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
public class CartController {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;

    public CartController(ProductRepository productRepository,
                          CartItemRepository cartItemRepository) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
    }

    @GetMapping("/add-to-cart/{id}")
    public String addToCart(@PathVariable Long id, HttpSession session) {
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        Optional<Product> productOptional = productRepository.findById(id);
        if (productOptional.isEmpty()) {
            return "redirect:/products";
        }

        Optional<CartItemEntity> existingCartItem =
                cartItemRepository.findByUserIdAndProductId(userId, id);

        if (existingCartItem.isPresent()) {
            CartItemEntity cartItemEntity = existingCartItem.get();
            cartItemEntity.setQuantity(cartItemEntity.getQuantity() + 1);
            cartItemRepository.save(cartItemEntity);
        } else {
            CartItemEntity newCartItem = new CartItemEntity(userId, id, 1);
            cartItemRepository.save(newCartItem);
        }

        updateCartCount(session, userId);
        return "redirect:/cart";
    }

    @GetMapping("/cart")
    public String cart(Model model, HttpSession session) {
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            model.addAttribute("cartItems", new ArrayList<CartItem>());
            model.addAttribute("totalPrice", 0);
            model.addAttribute("currentPage", "cart");
            return "cart";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        List<CartItemEntity> cartItemEntities = cartItemRepository.findByUserId(userId);
        List<CartItem> cartItems = new ArrayList<>();

        double total = 0;

        for (CartItemEntity entity : cartItemEntities) {
            Optional<Product> productOptional = productRepository.findById(entity.getProductId());

            if (productOptional.isPresent()) {
                Product product = productOptional.get();

                CartItem item = new CartItem(
                        product.getId(),
                        product.getName(),
                        product.getPrice(),
                        product.getImage(),
                        entity.getQuantity()
                );

                cartItems.add(item);
                total += item.getTotalPrice();
            }
        }

        updateCartCount(session, userId);

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("totalPrice", total);
        model.addAttribute("currentPage", "cart");

        return "cart";
    }

    @GetMapping("/cart/increase/{id}")
    public String increaseQuantity(@PathVariable Long id, HttpSession session) {
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        Optional<CartItemEntity> cartItemOptional =
                cartItemRepository.findByUserIdAndProductId(userId, id);

        if (cartItemOptional.isPresent()) {
            CartItemEntity cartItem = cartItemOptional.get();
            cartItem.setQuantity(cartItem.getQuantity() + 1);
            cartItemRepository.save(cartItem);
        }

        updateCartCount(session, userId);
        return "redirect:/cart";
    }

    @GetMapping("/cart/decrease/{id}")
    public String decreaseQuantity(@PathVariable Long id, HttpSession session) {
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        Optional<CartItemEntity> cartItemOptional =
                cartItemRepository.findByUserIdAndProductId(userId, id);

        if (cartItemOptional.isPresent()) {
            CartItemEntity cartItem = cartItemOptional.get();
            int newQuantity = cartItem.getQuantity() - 1;

            if (newQuantity <= 0) {
                cartItemRepository.delete(cartItem);
            } else {
                cartItem.setQuantity(newQuantity);
                cartItemRepository.save(cartItem);
            }
        }

        updateCartCount(session, userId);
        return "redirect:/cart";
    }

    @GetMapping("/cart/remove/{id}")
    public String removeFromCart(@PathVariable Long id, HttpSession session) {
        Object loggedInUserObj = session.getAttribute("loggedInUser");

        if (loggedInUserObj == null) {
            return "redirect:/login";
        }

        User loggedInUser = (User) loggedInUserObj;
        Long userId = loggedInUser.getId();

        cartItemRepository.deleteByUserIdAndProductId(userId, id);

        updateCartCount(session, userId);
        return "redirect:/cart";
    }

    private void updateCartCount(HttpSession session, Long userId) {
        List<CartItemEntity> cartItemEntities = cartItemRepository.findByUserId(userId);

        int cartCount = 0;
        for (CartItemEntity item : cartItemEntities) {
            cartCount += item.getQuantity();
        }

        session.setAttribute("cartCount", cartCount);
    }
}