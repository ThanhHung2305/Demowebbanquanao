package com.example.demowebbanquanao.controller;

import com.example.demowebbanquanao.entity.Product;
import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductRepository productRepository;

    public AdminProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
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
    public String listProducts(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("activeMenu", "products");
        return "admin/products";
    }

    @GetMapping("/add")
    public String showAddForm(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        model.addAttribute("product", new Product());
        model.addAttribute("pageTitle", "Thêm sản phẩm");
        model.addAttribute("activeMenu", "products");
        return "admin/product-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        Product product = productRepository.findById(id).orElseThrow();
        model.addAttribute("product", product);
        model.addAttribute("pageTitle", "Cập nhật sản phẩm");
        model.addAttribute("activeMenu", "products");
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam("imageFile") MultipartFile imageFile,
                              @RequestParam(value = "oldImage", required = false) String oldImage,
                              HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String originalFilename = imageFile.getOriginalFilename();
                String extension = "";

                if (originalFilename != null && originalFilename.contains(".")) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }

                String newFileName = UUID.randomUUID() + extension;

                String uploadDir = System.getProperty("user.dir") + "/src/main/resources/static/images";
                File dir = new File(uploadDir);
                if (!dir.exists()) {
                    dir.mkdirs();
                }

                File destination = new File(dir, newFileName);
                imageFile.transferTo(destination);

                product.setImage(newFileName);
            } else {
                product.setImage(oldImage);
            }

            if (product.getStock() == null || product.getStock() <= 0) {
                product.setStock(0);
                product.setStatus("Hết hàng");
            } else if (product.getStock() <= 5) {
                product.setStatus("Sắp hết");
            } else {
                product.setStatus("Còn hàng");
            }

            productRepository.save(product);

        } catch (IOException e) {
            e.printStackTrace();
            return "redirect:/admin/products?error=upload";
        }

        return "redirect:/admin/products?success";
    }

    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/access-denied";
        }

        productRepository.deleteById(id);
        return "redirect:/admin/products";
    }
}