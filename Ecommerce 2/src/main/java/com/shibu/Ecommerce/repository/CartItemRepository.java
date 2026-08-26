package com.shibu.Ecommerce.repository;

import com.shibu.Ecommerce.entity.Cart;
import com.shibu.Ecommerce.entity.CartItem;
import com.shibu.Ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByCart(Cart cart);

    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);

    Optional<CartItem> findByIdAndCart(Long id, Cart cart);

    void deleteByCart(Cart cart);
}