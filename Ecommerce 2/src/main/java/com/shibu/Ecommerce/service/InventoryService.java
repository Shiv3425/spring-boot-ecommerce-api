package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.entity.Order;
import com.shibu.Ecommerce.entity.OrderItem;
import com.shibu.Ecommerce.entity.Product;
import com.shibu.Ecommerce.enums.OrderStatus;
import com.shibu.Ecommerce.exception.InsufficientStockException;
import com.shibu.Ecommerce.exception.OrderNotFoundException;
import com.shibu.Ecommerce.exception.OrderStateException;
import com.shibu.Ecommerce.exception.ProductNotFoundException;
import com.shibu.Ecommerce.exception.ProductUnavailableException;
import com.shibu.Ecommerce.repository.OrderItemRepository;
import com.shibu.Ecommerce.repository.OrderRepository;
import com.shibu.Ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;

    public InventoryService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
    }

    /**
     * Reserves inventory immediately before payment capture. The order row and
     * each product row are locked so two concurrent captures cannot oversell stock.
     */
    @Transactional
    public void reserveForOrder(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new OrderStateException("Only a pending order can reserve inventory");
        }

        if (order.isInventoryReserved()) {
            return;
        }

        List<OrderItem> items = orderItemRepository.findByOrder(order);

        // First validate every line while holding product locks.
        for (OrderItem item : items) {
            Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));

            if (!Boolean.TRUE.equals(product.getAvailable())) {
                throw new ProductUnavailableException(
                        "Product is no longer available: " + item.getProductName());
            }

            if (product.getQuantity() == null || product.getQuantity() < item.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + item.getProductName());
            }
        }

        // Then decrement stock. The transaction rolls everything back if any save fails.
        for (OrderItem item : items) {
            Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));
            product.setQuantity(product.getQuantity() - item.getQuantity());
            productRepository.save(product);
        }

        order.setInventoryReserved(true);
        orderRepository.save(order);
    }

    /**
     * Releases stock for a cancelled/failed order when inventory was reserved.
     */
    @Transactional
    public void releaseReservation(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (!order.isInventoryReserved()) {
            return;
        }

        List<OrderItem> items = orderItemRepository.findByOrder(order);
        for (OrderItem item : items) {
            Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));
            product.setQuantity(product.getQuantity() + item.getQuantity());
            productRepository.save(product);
        }

        order.setInventoryReserved(false);
        orderRepository.save(order);
    }

    /**
     * Payment succeeded: reserved stock is now permanently consumed.
     */
    @Transactional
    public void finalizeReservation(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        order.setInventoryReserved(false);
        orderRepository.save(order);
    }
}
