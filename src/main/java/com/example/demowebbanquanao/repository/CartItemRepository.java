package com.example.demowebbanquanao.repository;

import com.example.demowebbanquanao.entity.CartItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {

    List<CartItemEntity> findByUserId(Long userId);

    Optional<CartItemEntity> findByUserIdAndProductIdAndSize(Long userId, Long productId, String size);

    @Transactional
    void deleteByUserIdAndProductIdAndSize(Long userId, Long productId, String size);

    @Transactional
    void deleteByUserId(Long userId);
}