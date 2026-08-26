package com.shibu.Ecommerce.controller;

import com.shibu.Ecommerce.dto.AddToCartRequest;
import com.shibu.Ecommerce.dto.CartResponse;
import com.shibu.Ecommerce.dto.UpdateCartItemRequest;
import com.shibu.Ecommerce.service.CartService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            @Valid @RequestBody AddToCartRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        CartResponse response =
                cartService.addToCart(email, request);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart(
            Authentication authentication) {

        String email = authentication.getName();

        CartResponse response =
                cartService.getCart(email);

        return ResponseEntity.ok(response);
    }
    @PutMapping("/items/{cartItemId}")
    public ResponseEntity<CartResponse> updateCartItem(
            @PathVariable Long cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        CartResponse response =
                cartService.updateCartItem(
                        email,
                        cartItemId,
                        request
                );

        return ResponseEntity.ok(response);
    }
    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<Void> removeCartItem(
            @PathVariable Long cartItemId,
            Authentication authentication) {

        String email = authentication.getName();

        cartService.removeCartItem(
                email,
                cartItemId
        );

        return ResponseEntity.noContent().build();
    }
    @DeleteMapping
    public ResponseEntity<Void> clearCart(
            Authentication authentication) {

        String email = authentication.getName();

        cartService.clearCart(email);

        return ResponseEntity.noContent().build();
    }
}