package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.dto.AddToCartRequest;
import com.shibu.Ecommerce.dto.CartItemResponse;
import com.shibu.Ecommerce.dto.CartResponse;
import com.shibu.Ecommerce.dto.UpdateCartItemRequest;
import com.shibu.Ecommerce.entity.Cart;
import com.shibu.Ecommerce.entity.CartItem;
import com.shibu.Ecommerce.entity.Product;
import com.shibu.Ecommerce.entity.User;
import com.shibu.Ecommerce.exception.CartItemNotFoundException;
import com.shibu.Ecommerce.exception.CartNotFoundException;
import com.shibu.Ecommerce.exception.InsufficientStockException;
import com.shibu.Ecommerce.exception.ProductNotFoundException;
import com.shibu.Ecommerce.exception.ProductUnavailableException;
import com.shibu.Ecommerce.exception.UserNotFoundException;
import com.shibu.Ecommerce.repository.CartItemRepository;
import com.shibu.Ecommerce.repository.CartRepository;
import com.shibu.Ecommerce.repository.ProductRepository;
import com.shibu.Ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CartResponse addToCart(String email, AddToCartRequest request) {
        User user = findUser(email);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        validateProductCanBeAdded(product, request.getQuantity());

        Cart cart = cartRepository.findByUser(user)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUser(user);
                    return cartRepository.save(newCart);
                });

        CartItem cartItem = cartItemRepository.findByCartAndProduct(cart, product)
                .orElse(null);

        if (cartItem == null) {
            cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
        } else {
            int newQuantity = cartItem.getQuantity() + request.getQuantity();
            validateProductCanBeAdded(product, newQuantity);
            cartItem.setQuantity(newQuantity);
        }

        cartItemRepository.save(cartItem);
        return buildCartResponse(cart);
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(String email) {
        User user = findUser(email);
        Cart cart = cartRepository.findByUser(user).orElse(null);

        if (cart == null) {
            return new CartResponse(null, List.of(), BigDecimal.ZERO);
        }

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse updateCartItem(
            String email,
            Long cartItemId,
            UpdateCartItemRequest request) {

        User user = findUser(email);
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new CartNotFoundException("Cart not found"));

        CartItem cartItem = cartItemRepository.findByIdAndCart(cartItemId, cart)
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found"));

        Product product = cartItem.getProduct();
        validateProductCanBeAdded(product, request.getQuantity());

        cartItem.setQuantity(request.getQuantity());
        cartItemRepository.save(cartItem);

        return buildCartResponse(cart);
    }

    @Transactional
    public void removeCartItem(String email, Long cartItemId) {
        User user = findUser(email);
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new CartNotFoundException("Cart not found"));

        CartItem cartItem = cartItemRepository.findByIdAndCart(cartItemId, cart)
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found"));

        cartItemRepository.delete(cartItem);
    }

    @Transactional
    public void clearCart(String email) {
        User user = findUser(email);
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new CartNotFoundException("Cart not found"));
        cartItemRepository.deleteByCart(cart);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private void validateProductCanBeAdded(Product product, int requestedQuantity) {
        if (!Boolean.TRUE.equals(product.getAvailable())) {
            throw new ProductUnavailableException("Product is not available: " + product.getName());
        }
        if (product.getQuantity() == null || requestedQuantity > product.getQuantity()) {
            throw new InsufficientStockException("Insufficient stock for product: " + product.getName());
        }
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItemResponse> items = cartItemRepository.findByCart(cart)
                .stream()
                .map(this::convertToResponse)
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cart.getId(), items, total);
    }

    private CartItemResponse convertToResponse(CartItem item) {
        BigDecimal subtotal = item.getProduct().getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        return new CartItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getProduct().getImageUrl(),
                item.getProduct().getPrice(),
                item.getQuantity(),
                subtotal
        );
    }
}
