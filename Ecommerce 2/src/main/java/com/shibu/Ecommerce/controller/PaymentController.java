package com.shibu.Ecommerce.controller;

import com.shibu.Ecommerce.dto.PaymentResponse;
import com.shibu.Ecommerce.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{orderId}")
    public ResponseEntity<PaymentResponse> createPayment(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(
                paymentService.createPayment(authentication.getName(), orderId)
        );
    }

    @PostMapping("/capture/{orderId}")
    public ResponseEntity<String> capturePayment(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(
                paymentService.capturePayment(authentication.getName(), orderId)
        );
    }


    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<String> cancelPayment(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(
                paymentService.cancelPayment(authentication.getName(), orderId)
        );
    }

    @GetMapping("/{orderId}/status")
    public ResponseEntity<PaymentResponse> getPaymentStatus(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(
                paymentService.getPaymentStatus(authentication.getName(), orderId)
        );
    }
}
