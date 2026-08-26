package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.entity.Order;
import com.shibu.Ecommerce.enums.PaymentStatus;
import com.shibu.Ecommerce.exception.OrderNotFoundException;
import com.shibu.Ecommerce.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentPersistenceService {

    private final OrderRepository orderRepository;

    public PaymentPersistenceService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public String ensureCreateRequestId(Long orderId) {
        Order order = lockedOrder(orderId);
        if (order.getPaypalCreateRequestId() == null
                || order.getPaypalCreateRequestId().isBlank()) {
            order.setPaypalCreateRequestId("create-" + UUID.randomUUID());
            orderRepository.save(order);
        }
        return order.getPaypalCreateRequestId();
    }

    @Transactional
    public String beginCapture(Long orderId) {
        Order order = lockedOrder(orderId);
        if (order.getPaypalCaptureRequestId() == null
                || order.getPaypalCaptureRequestId().isBlank()) {
            order.setPaypalCaptureRequestId("capture-" + UUID.randomUUID());
        }
        order.setPaymentStatus(PaymentStatus.CAPTURING);
        orderRepository.save(order);
        return order.getPaypalCaptureRequestId();
    }

    private Order lockedOrder(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
    }
}
