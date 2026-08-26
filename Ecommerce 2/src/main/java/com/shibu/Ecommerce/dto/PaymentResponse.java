package com.shibu.Ecommerce.dto;

public class PaymentResponse {

    private Long orderId;
    private String paypalOrderId;
    private String status;
    private String approvalUrl;

    public PaymentResponse(
            Long orderId,
            String paypalOrderId,
            String status,
            String approvalUrl) {

        this.orderId = orderId;
        this.paypalOrderId = paypalOrderId;
        this.status = status;
        this.approvalUrl = approvalUrl;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getPaypalOrderId() {
        return paypalOrderId;
    }

    public String getStatus() {
        return status;
    }

    public String getApprovalUrl() {
        return approvalUrl;
    }
}