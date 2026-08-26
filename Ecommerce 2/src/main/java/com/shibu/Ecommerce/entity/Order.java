package com.shibu.Ecommerce.entity;

import com.shibu.Ecommerce.enums.OrderStatus;
import com.shibu.Ecommerce.enums.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", length = 30)
    private PaymentStatus paymentStatus;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "paypal_order_id", length = 64)
    private String paypalOrderId;

    @Column(name = "paypal_approval_url", length = 1000)
    private String paypalApprovalUrl;

    @Column(name = "paypal_create_request_id", length = 108)
    private String paypalCreateRequestId;

    @Column(name = "paypal_capture_request_id", length = 108)
    private String paypalCaptureRequestId;

    @Column(name = "inventory_reserved", nullable = false)
    private boolean inventoryReserved;


    public Order() {
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = OrderStatus.PENDING;
        }
        if (paymentStatus == null) {
            paymentStatus = PaymentStatus.NOT_STARTED;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPaypalOrderId() {
        return paypalOrderId;
    }

    public void setPaypalOrderId(String paypalOrderId) {
        this.paypalOrderId = paypalOrderId;
    }

    public String getPaypalApprovalUrl() {
        return paypalApprovalUrl;
    }

    public void setPaypalApprovalUrl(String paypalApprovalUrl) {
        this.paypalApprovalUrl = paypalApprovalUrl;
    }

    public String getPaypalCreateRequestId() {
        return paypalCreateRequestId;
    }

    public void setPaypalCreateRequestId(String paypalCreateRequestId) {
        this.paypalCreateRequestId = paypalCreateRequestId;
    }

    public String getPaypalCaptureRequestId() {
        return paypalCaptureRequestId;
    }

    public void setPaypalCaptureRequestId(String paypalCaptureRequestId) {
        this.paypalCaptureRequestId = paypalCaptureRequestId;
    }

    public boolean isInventoryReserved() {
        return inventoryReserved;
    }

    public void setInventoryReserved(boolean inventoryReserved) {
        this.inventoryReserved = inventoryReserved;
    }

}
