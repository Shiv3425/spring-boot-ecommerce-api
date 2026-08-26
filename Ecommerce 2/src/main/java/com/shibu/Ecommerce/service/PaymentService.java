package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.dto.PaymentResponse;
import com.shibu.Ecommerce.entity.User;
import com.shibu.Ecommerce.enums.OrderStatus;
import com.shibu.Ecommerce.enums.PaymentStatus;
import com.shibu.Ecommerce.exception.OrderNotFoundException;
import com.shibu.Ecommerce.exception.PaymentProviderException;
import com.shibu.Ecommerce.exception.PaymentStateException;
import com.shibu.Ecommerce.exception.UserNotFoundException;
import com.shibu.Ecommerce.repository.OrderRepository;
import com.shibu.Ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class PaymentService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PayPalService payPalService;
    private final InventoryService inventoryService;
    private final PaymentPersistenceService paymentPersistenceService;

    public PaymentService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            PayPalService payPalService,
            InventoryService inventoryService,
            PaymentPersistenceService paymentPersistenceService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.payPalService = payPalService;
        this.inventoryService = inventoryService;
        this.paymentPersistenceService = paymentPersistenceService;
    }

    /**
     * Creates a PayPal order or returns the existing active PayPal checkout.
     * Repeating this endpoint is safe: the same PayPal-Request-Id is reused if
     * the first provider response was lost.
     */
    public PaymentResponse createPayment(String email, Long orderId) {
        User user = findUser(email);
        com.shibu.Ecommerce.entity.Order order = findOwnedOrder(orderId, user);
        assertOrderCanBePaid(order);

        if (order.getPaypalOrderId() != null && !order.getPaypalOrderId().isBlank()) {
            com.paypal.sdk.models.Order providerOrder = fetchProviderOrder(order.getPaypalOrderId());
            String providerStatus = statusOf(providerOrder);

            if ("COMPLETED".equals(providerStatus)) {
                order = markPaidAndReturnFresh(order, user);
                return toPaymentResponse(order, providerOrder, order.getPaypalApprovalUrl());
            }

            if ("VOIDED".equals(providerStatus)) {
                // The provider order can no longer be used. Release any stock that may
                // have been reserved during an earlier capture attempt, then start fresh.
                if (order.isInventoryReserved()) {
                    inventoryService.releaseReservation(order.getId());
                    order = findOwnedOrder(orderId, user);
                }
                resetPayPalAttempt(order);
                order = orderRepository.save(order);
            } else {
                if (!(normalizedPaymentStatus(order) == PaymentStatus.CAPTURING
                        && "APPROVED".equals(providerStatus))) {
                    updateLocalPaymentStatus(order, providerStatus);
                }
                String approvalUrl = firstApprovalUrl(providerOrder, order.getPaypalApprovalUrl());
                if (approvalUrl != null) {
                    order.setPaypalApprovalUrl(approvalUrl);
                }
                orderRepository.save(order);
                return toPaymentResponse(order, providerOrder, approvalUrl);
            }
        }

        String createRequestId = paymentPersistenceService.ensureCreateRequestId(order.getId());
        order = findOwnedOrder(orderId, user);

        com.paypal.sdk.models.Order providerOrder;
        try {
            providerOrder = payPalService.createPayPalOrder(
                    order.getTotalAmount(),
                    createRequestId
            );
        } catch (Exception exception) {
            // Keep paypalCreateRequestId. A retry will use the same idempotency key.
            throw new PaymentProviderException(
                    "PayPal order creation failed. Retry the same payment request.",
                    exception
            );
        }

        if (providerOrder == null
                || providerOrder.getId() == null
                || providerOrder.getId().isBlank()) {
            throw new PaymentProviderException("PayPal did not return an order ID");
        }

        String approvalUrl = firstApprovalUrl(providerOrder, null);
        if (approvalUrl == null || approvalUrl.isBlank()) {
            throw new PaymentProviderException("PayPal did not return an approval URL");
        }

        order.setPaypalOrderId(providerOrder.getId());
        order.setPaypalApprovalUrl(approvalUrl);
        updateLocalPaymentStatus(order, statusOf(providerOrder));
        orderRepository.save(order);

        return toPaymentResponse(order, providerOrder, approvalUrl);
    }

    /**
     * Captures an approved PayPal order. Inventory is atomically reserved before
     * the provider capture. If the network fails after PayPal captured the order,
     * the next retry checks PayPal first and reconciles the local state.
     */
    public String capturePayment(String email, Long orderId) {
        User user = findUser(email);
        com.shibu.Ecommerce.entity.Order order = findOwnedOrder(orderId, user);

        if (order.getStatus() == OrderStatus.PAID) {
            return "Payment already completed. Order is PAID.";
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new PaymentStateException("Cancelled orders cannot be paid");
        }
        if (order.getPaypalOrderId() == null || order.getPaypalOrderId().isBlank()) {
            throw new PaymentStateException("Create the PayPal payment before capturing it");
        }

        com.paypal.sdk.models.Order providerOrder = fetchProviderOrder(order.getPaypalOrderId());
        String providerStatus = statusOf(providerOrder);

        // Reconciliation path: provider was captured but local DB update was interrupted.
        if ("COMPLETED".equals(providerStatus)) {
            markPaidAndReturnFresh(order, user);
            return "Payment already completed at PayPal. Local order reconciled to PAID.";
        }

        if (!"APPROVED".equals(providerStatus)) {
            updateLocalPaymentStatus(order, providerStatus);
            orderRepository.save(order);
            throw new PaymentStateException(
                    "PayPal payment is not approved yet. Current PayPal status: " + providerStatus
            );
        }

        // Reserve inventory BEFORE changing the payment to CAPTURING or charging the buyer.
        // If stock is no longer available, the request fails cleanly and the PayPal order
        // remains APPROVED so the user can retry after stock is replenished or cancel it.
        inventoryService.reserveForOrder(orderId);

        // Persist the idempotency key and CAPTURING state only after inventory is secured.
        // Concurrent retries reuse the same request ID.
        String captureRequestId = paymentPersistenceService.beginCapture(orderId);

        // Refresh after InventoryService/PaymentPersistenceService changed the order row.
        order = findOwnedOrder(orderId, user);

        try {
            providerOrder = payPalService.capturePayment(
                    order.getPaypalOrderId(),
                    captureRequestId
            );
        } catch (Exception exception) {
            // Do not release inventory here. The outcome may be unknown after a network timeout.
            // The same idempotency key will be reused on retry, and cancelOrder can release stock.
            throw new PaymentProviderException(
                    "PayPal capture failed or its result is unknown. Retry capture for the same order.",
                    exception
            );
        }

        providerStatus = statusOf(providerOrder);
        if ("COMPLETED".equals(providerStatus)) {
            markPaidAndReturnFresh(order, user);
            return "Payment successful. Order is now PAID.";
        }

        updateLocalPaymentStatus(order, providerStatus);
        orderRepository.save(order);
        throw new PaymentStateException(
                "PayPal capture did not complete. Current PayPal status: " + providerStatus
        );
    }


    public String cancelPayment(String email, Long orderId) {
        User user = findUser(email);
        com.shibu.Ecommerce.entity.Order order = findOwnedOrder(orderId, user);

        if (order.getStatus() == OrderStatus.PAID) {
            throw new PaymentStateException("A paid order cannot be cancelled");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return "Order is already CANCELLED.";
        }
        if (normalizedPaymentStatus(order) == PaymentStatus.CAPTURING) {
            throw new PaymentStateException(
                    "Payment capture is in progress or its result is unknown. Retry capture/status before cancelling"
            );
        }

        if (order.getPaypalOrderId() != null && !order.getPaypalOrderId().isBlank()) {
            com.paypal.sdk.models.Order providerOrder = fetchProviderOrder(order.getPaypalOrderId());
            String providerStatus = statusOf(providerOrder);

            if ("COMPLETED".equals(providerStatus)) {
                markPaidAndReturnFresh(order, user);
                throw new PaymentStateException(
                        "PayPal already completed this payment, so the order cannot be cancelled"
                );
            }
        }

        if (order.isInventoryReserved()) {
            inventoryService.releaseReservation(orderId);
            order = findOwnedOrder(orderId, user);
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setPaymentStatus(PaymentStatus.CANCELLED);
        orderRepository.save(order);
        return "Payment/order cancelled locally. No capture will be allowed for this order.";
    }

    /**
     * Useful for Postman/frontends: shows the provider status without changing it.
     */
    public PaymentResponse getPaymentStatus(String email, Long orderId) {
        User user = findUser(email);
        com.shibu.Ecommerce.entity.Order order = findOwnedOrder(orderId, user);

        if (order.getPaypalOrderId() == null || order.getPaypalOrderId().isBlank()) {
            return new PaymentResponse(
                    order.getId(),
                    null,
                    normalizedPaymentStatus(order).name(),
                    null
            );
        }

        com.paypal.sdk.models.Order providerOrder = fetchProviderOrder(order.getPaypalOrderId());
        String providerStatus = statusOf(providerOrder);

        if ("COMPLETED".equals(providerStatus) && order.getStatus() != OrderStatus.PAID) {
            order = markPaidAndReturnFresh(order, user);
        } else {
            if (!(normalizedPaymentStatus(order) == PaymentStatus.CAPTURING
                    && "APPROVED".equals(providerStatus))) {
                updateLocalPaymentStatus(order, providerStatus);
            }
            String approvalUrl = firstApprovalUrl(providerOrder, order.getPaypalApprovalUrl());
            if (approvalUrl != null) {
                order.setPaypalApprovalUrl(approvalUrl);
            }
            orderRepository.save(order);
        }

        return toPaymentResponse(order, providerOrder, order.getPaypalApprovalUrl());
    }

    private com.paypal.sdk.models.Order fetchProviderOrder(String paypalOrderId) {
        try {
            return payPalService.getPayPalOrder(paypalOrderId);
        } catch (Exception exception) {
            throw new PaymentProviderException(
                    "Unable to read this PayPal order. Check that it belongs to the currently configured PayPal seller account.",
                    exception
            );
        }
    }

    private com.shibu.Ecommerce.entity.Order markPaidAndReturnFresh(
            com.shibu.Ecommerce.entity.Order order,
            User user) {

        if (order.isInventoryReserved()) {
            inventoryService.finalizeReservation(order.getId());
        }

        com.shibu.Ecommerce.entity.Order fresh = findOwnedOrder(order.getId(), user);
        fresh.setStatus(OrderStatus.PAID);
        fresh.setPaymentStatus(PaymentStatus.COMPLETED);
        return orderRepository.save(fresh);
    }

    private void assertOrderCanBePaid(com.shibu.Ecommerce.entity.Order order) {
        if (order.getStatus() == OrderStatus.PAID) {
            throw new PaymentStateException("Order is already paid");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new PaymentStateException("Cancelled orders cannot be paid");
        }
    }

    private void resetPayPalAttempt(com.shibu.Ecommerce.entity.Order order) {
        order.setPaypalOrderId(null);
        order.setPaypalApprovalUrl(null);
        order.setPaypalCreateRequestId(null);
        order.setPaypalCaptureRequestId(null);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
    }

    private void updateLocalPaymentStatus(
            com.shibu.Ecommerce.entity.Order order,
            String providerStatus) {
        switch (providerStatus) {
            case "APPROVED" -> order.setPaymentStatus(PaymentStatus.APPROVED);
            case "COMPLETED" -> order.setPaymentStatus(PaymentStatus.COMPLETED);
            case "VOIDED" -> order.setPaymentStatus(PaymentStatus.FAILED);
            case "CREATED", "SAVED", "PAYER_ACTION_REQUIRED" ->
                    order.setPaymentStatus(PaymentStatus.CREATED);
            default -> order.setPaymentStatus(PaymentStatus.FAILED);
        }
    }

    private PaymentStatus normalizedPaymentStatus(com.shibu.Ecommerce.entity.Order order) {
        return order.getPaymentStatus() == null
                ? PaymentStatus.NOT_STARTED
                : order.getPaymentStatus();
    }

    private String statusOf(com.paypal.sdk.models.Order providerOrder) {
        if (providerOrder == null || providerOrder.getStatus() == null) {
            return "UNKNOWN";
        }
        return providerOrder.getStatus().toString().toUpperCase();
    }

    private String firstApprovalUrl(
            com.paypal.sdk.models.Order providerOrder,
            String fallback) {
        if (providerOrder == null || providerOrder.getLinks() == null) {
            return fallback;
        }

        return providerOrder.getLinks()
                .stream()
                .filter(link -> link.getRel() != null)
                .filter(link ->
                        "approve".equalsIgnoreCase(link.getRel())
                                || "payer-action".equalsIgnoreCase(link.getRel()))
                .map(link -> link.getHref())
                .filter(Objects::nonNull)
                .filter(href -> !href.isBlank())
                .findFirst()
                .orElse(fallback);
    }

    private PaymentResponse toPaymentResponse(
            com.shibu.Ecommerce.entity.Order localOrder,
            com.paypal.sdk.models.Order providerOrder,
            String approvalUrl) {
        return new PaymentResponse(
                localOrder.getId(),
                providerOrder == null ? localOrder.getPaypalOrderId() : providerOrder.getId(),
                providerOrder == null
                        ? normalizedPaymentStatus(localOrder).name()
                        : statusOf(providerOrder),
                approvalUrl
        );
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private com.shibu.Ecommerce.entity.Order findOwnedOrder(Long orderId, User user) {
        return orderRepository.findByIdAndUser(orderId, user)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
    }
}
