package com.example.demowebbanquanao.repository;

import com.example.demowebbanquanao.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
}