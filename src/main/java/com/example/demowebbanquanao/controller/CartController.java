package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.dto.CartItem;
import com.example.demowebbanquanao.entity.Product;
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

    public CartController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/add-to-cart/{id}")
    public String addToCart(@PathVariable Long id, HttpSession session) {
        Optional<Product> productOptional = productRepository.findById(id);

        if (productOptional.isEmpty()) {
            return "redirect:/products";
        }

        Product product = productOptional.get();

        List<CartItem> cart = getCart(session);

        boolean found = false;

        for (CartItem item : cart) {
            if (item.getProductId().equals(id)) {
                item.setQuantity(item.getQuantity() + 1);
                found = true;
                break;
            }
        }

        if (!found) {
            CartItem cartItem = new CartItem(
                    product.getId(),
                    product.getName(),
                    product.getPrice(),
                    product.getImage(),
                    1
            );
            cart.add(cartItem);
        }

        updateCartSession(session, cart);

        return "redirect:/cart";
    }

    @GetMapping("/cart")
public String cart(Model model, HttpSession session) {
    List<CartItem> cart = getCart(session);

    double total = 0;
    for (CartItem item : cart) {
        total += item.getTotalPrice();
    }

    model.addAttribute("cartItems", cart);
    model.addAttribute("totalPrice", total);
    model.addAttribute("currentPage", "cart");

    return "cart";
}

    @GetMapping("/cart/increase/{id}")
    public String increaseQuantity(@PathVariable Long id, HttpSession session) {
        List<CartItem> cart = getCart(session);

        for (CartItem item : cart) {
            if (item.getProductId().equals(id)) {
                item.setQuantity(item.getQuantity() + 1);
                break;
            }
        }

        updateCartSession(session, cart);

        return "redirect:/cart";
    }

    @GetMapping("/cart/decrease/{id}")
    public String decreaseQuantity(@PathVariable Long id, HttpSession session) {
        List<CartItem> cart = getCart(session);

        cart.removeIf(item -> {
            if (item.getProductId().equals(id)) {
                item.setQuantity(item.getQuantity() - 1);
                return item.getQuantity() <= 0;
            }
            return false;
        });

        updateCartSession(session, cart);

        return "redirect:/cart";
    }

    @GetMapping("/cart/remove/{id}")
    public String removeFromCart(@PathVariable Long id, HttpSession session) {
        List<CartItem> cart = getCart(session);

        cart.removeIf(item -> item.getProductId().equals(id));

        updateCartSession(session, cart);

        return "redirect:/cart";
    }

    private List<CartItem> getCart(HttpSession session) {
        List<CartItem> cart = (List<CartItem>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
        }
        return cart;
    }

    private void updateCartSession(HttpSession session, List<CartItem> cart) {
        session.setAttribute("cart", cart);

        int cartCount = 0;
        for (CartItem item : cart) {
            cartCount += item.getQuantity();
        }

        session.setAttribute("cartCount", cartCount);
    }
}