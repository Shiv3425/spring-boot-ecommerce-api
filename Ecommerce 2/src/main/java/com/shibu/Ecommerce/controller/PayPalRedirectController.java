package com.shibu.Ecommerce.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/paypal")
public class PayPalRedirectController {

    @GetMapping("/success")
    public ResponseEntity<String> paymentSuccess(
            @RequestParam(required = false) String token) {
        return ResponseEntity.ok(
                "PayPal approved the order. Capture it through POST /api/payments/capture/{orderId}. "
                        + "PayPal order token: " + token
        );
    }

    @GetMapping("/cancel")
    public ResponseEntity<String> paymentCancelled() {
        return ResponseEntity.ok(
                "PayPal checkout was cancelled. Your ecommerce order has not been charged."
        );
    }
}
