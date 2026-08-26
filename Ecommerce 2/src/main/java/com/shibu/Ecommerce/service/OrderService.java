package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.dto.OrderItemResponse;
import com.shibu.Ecommerce.dto.OrderResponse;
import com.shibu.Ecommerce.entity.Cart;
import com.shibu.Ecommerce.entity.CartItem;
import com.shibu.Ecommerce.entity.Order;
import com.shibu.Ecommerce.entity.OrderItem;
import com.shibu.Ecommerce.entity.Product;
import com.shibu.Ecommerce.entity.User;
import com.shibu.Ecommerce.enums.OrderStatus;
import com.shibu.Ecommerce.enums.PaymentStatus;
import com.shibu.Ecommerce.exception.CartEmptyException;
import com.shibu.Ecommerce.exception.CartNotFoundException;
import com.shibu.Ecommerce.exception.InsufficientStockException;
import com.shibu.Ecommerce.exception.OrderNotFoundException;
import com.shibu.Ecommerce.exception.OrderStateException;
import com.shibu.Ecommerce.exception.ProductUnavailableException;
import com.shibu.Ecommerce.exception.UserNotFoundException;
import com.shibu.Ecommerce.repository.CartItemRepository;
import com.shibu.Ecommerce.repository.CartRepository;
import com.shibu.Ecommerce.repository.OrderItemRepository;
import com.shibu.Ecommerce.repository.OrderRepository;
import com.shibu.Ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryService inventoryService;

    public OrderService(
            UserRepository userRepository,
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            InventoryService inventoryService) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional
    public OrderResponse createOrder(String email) {
        User user = findUser(email);
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new CartNotFoundException("Cart not found"));

        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        if (cartItems.isEmpty()) {
            throw new CartEmptyException("Cart is empty");
        }

        // Validate current stock. Stock is reserved only immediately before PayPal capture,
        // so an abandoned PENDING order does not block inventory indefinitely.
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            if (!Boolean.TRUE.equals(product.getAvailable())) {
                throw new ProductUnavailableException(
                        "Product is not available: " + product.getName());
            }
            if (product.getQuantity() == null || cartItem.getQuantity() > product.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + product.getName());
            }
        }

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setCreatedAt(LocalDateTime.now());
        order.setTotalAmount(BigDecimal.ZERO);
        order.setInventoryReserved(false);

        Order savedOrder = orderRepository.save(order);
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            BigDecimal price = product.getPrice();
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(price);
            orderItemRepository.save(orderItem);

            total = total.add(subtotal);
        }

        savedOrder.setTotalAmount(total);
        orderRepository.save(savedOrder);

        // Cart is consumed once an order is created.
        cartItemRepository.deleteByCart(cart);

        return convertOrderToResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String email) {
        User user = findUser(email);
        return orderRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::convertOrderToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(String email, Long orderId) {
        User user = findUser(email);
        Order order = orderRepository.findByIdAndUser(orderId, user)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        return convertOrderToResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(String email, Long orderId) {
        User user = findUser(email);
        Order order = orderRepository.findByIdAndUser(orderId, user)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new OrderStateException("A paid order cannot be cancelled by this endpoint");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return convertOrderToResponse(order);
        }

        if (order.getPaypalOrderId() != null && !order.getPaypalOrderId().isBlank()) {
            throw new OrderStateException(
                    "A PayPal payment exists for this order. Use POST /api/payments/"
                            + orderId + "/cancel so PayPal status is checked first"
            );
        }

        if (order.isInventoryReserved()) {
            inventoryService.releaseReservation(order.getId());
            order = orderRepository.findByIdAndUser(orderId, user)
                    .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setPaymentStatus(PaymentStatus.CANCELLED);
        orderRepository.save(order);
        return convertOrderToResponse(order);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private OrderResponse convertOrderToResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrder(order)
                .stream()
                .map(this::convertItemToResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getTotalAmount(),
                order.getStatus().name(),
                normalizedPaymentStatus(order).name(),
                order.getCreatedAt(),
                items
        );
    }

    private OrderItemResponse convertItemToResponse(OrderItem item) {
        BigDecimal subtotal = item.getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        return new OrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                (item.getProductName() == null ? item.getProduct().getName() : item.getProductName()),
                item.getProduct().getImageUrl(),
                item.getQuantity(),
                item.getPrice(),
                subtotal
        );
    }

    private PaymentStatus normalizedPaymentStatus(Order order) {
        return order.getPaymentStatus() == null
                ? PaymentStatus.NOT_STARTED
                : order.getPaymentStatus();
    }
}
