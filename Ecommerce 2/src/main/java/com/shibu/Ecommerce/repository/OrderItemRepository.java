package com.shibu.Ecommerce.repository;

import com.shibu.Ecommerce.entity.Order;
import com.shibu.Ecommerce.entity.OrderItem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository
        extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrder(Order order);

    void deleteByOrder(Order order);
}