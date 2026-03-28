package com.example.demowebbanquanao.config;

import com.example.demowebbanquanao.entity.User;
import com.example.demowebbanquanao.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initAdmin(UserRepository userRepository) {
        return args -> {
            if (userRepository.findByEmail("admin@gmail.com").isEmpty()) {
                User admin = new User();
                admin.setFullName("Quản trị viên");
                admin.setEmail("admin@gmail.com");
                admin.setPassword("123456");
                admin.setRole("ADMIN");
                userRepository.save(admin);

                System.out.println("=== ĐÃ TẠO TÀI KHOẢN ADMIN ===");
                System.out.println("Email: admin@gmail.com");
                System.out.println("Password: 123456");
            }
        };
    }
}