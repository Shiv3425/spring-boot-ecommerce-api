package com.shibu.Ecommerce.service;

import com.paypal.sdk.Environment;
import com.paypal.sdk.PaypalServerSdkClient;
import com.paypal.sdk.authentication.ClientCredentialsAuthModel;
import com.paypal.sdk.models.AmountWithBreakdown;
import com.paypal.sdk.models.CaptureOrderInput;
import com.paypal.sdk.models.CheckoutPaymentIntent;
import com.paypal.sdk.models.CreateOrderInput;
import com.paypal.sdk.models.GetOrderInput;
import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderRequest;
import com.paypal.sdk.models.PaymentSource;
import com.paypal.sdk.models.PaypalWallet;
import com.paypal.sdk.models.PaypalWalletExperienceContext;
import com.paypal.sdk.models.PurchaseUnitRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class PayPalService {

    private final PaypalServerSdkClient paypalClient;
    private final String currency;
    private final String returnUrl;
    private final String cancelUrl;

    public PayPalService(
            @Value("${paypal.client-id}") String clientId,
            @Value("${paypal.client-secret}") String clientSecret,
            @Value("${paypal.environment:SANDBOX}") String environment,
            @Value("${paypal.currency:USD}") String currency,
            @Value("${paypal.return-url:http://localhost:8080/api/paypal/success}") String returnUrl,
            @Value("${paypal.cancel-url:http://localhost:8080/api/paypal/cancel}") String cancelUrl) {

        Environment paypalEnvironment = resolveEnvironment(environment);

        this.paypalClient = new PaypalServerSdkClient.Builder()
                .clientCredentialsAuth(
                        new ClientCredentialsAuthModel.Builder(clientId, clientSecret).build()
                )
                .environment(paypalEnvironment)
                .build();

        this.currency = currency.toUpperCase();
        this.returnUrl = returnUrl;
        this.cancelUrl = cancelUrl;
    }

    public Order createPayPalOrder(BigDecimal amount, String paypalRequestId) throws Exception {
        String paypalAmount = amount
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();

        AmountWithBreakdown amountWithBreakdown =
                new AmountWithBreakdown.Builder(currency, paypalAmount).build();

        PurchaseUnitRequest purchaseUnit =
                new PurchaseUnitRequest.Builder(amountWithBreakdown).build();

        PaypalWalletExperienceContext experienceContext =
                new PaypalWalletExperienceContext.Builder()
                        .returnUrl(returnUrl)
                        .cancelUrl(cancelUrl)
                        .build();

        PaypalWallet paypalWallet = new PaypalWallet.Builder()
                .experienceContext(experienceContext)
                .build();

        PaymentSource paymentSource = new PaymentSource.Builder()
                .paypal(paypalWallet)
                .build();

        OrderRequest orderRequest = new OrderRequest.Builder(
                CheckoutPaymentIntent.CAPTURE,
                List.of(purchaseUnit)
        )
                .paymentSource(paymentSource)
                .build();

        CreateOrderInput createOrderInput = new CreateOrderInput.Builder(
                "application/json",
                orderRequest
        )
                .paypalRequestId(paypalRequestId)
                .prefer("return=representation")
                .build();

        return paypalClient
                .getOrdersController()
                .createOrder(createOrderInput)
                .getResult();
    }

    public Order getPayPalOrder(String paypalOrderId) throws Exception {
        GetOrderInput input = new GetOrderInput.Builder(paypalOrderId).build();
        return paypalClient
                .getOrdersController()
                .getOrder(input)
                .getResult();
    }

    public Order capturePayment(
            String paypalOrderId,
            String paypalRequestId) throws Exception {

        CaptureOrderInput input = new CaptureOrderInput.Builder(
                paypalOrderId,
                "application/json"
        )
                .paypalRequestId(paypalRequestId)
                .prefer("return=representation")
                .build();

        return paypalClient
                .getOrdersController()
                .captureOrder(input)
                .getResult();
    }

    public String getCurrency() {
        return currency;
    }

    private Environment resolveEnvironment(String configuredValue) {
        String value = configuredValue == null
                ? "SANDBOX"
                : configuredValue.trim().toUpperCase();

        if ("SANDBOX".equals(value)) {
            return Environment.SANDBOX;
        }
        if ("LIVE".equals(value) || "PRODUCTION".equals(value)) {
            return Environment.PRODUCTION;
        }
        throw new IllegalArgumentException(
                "Unsupported PayPal environment: " + configuredValue
                        + ". Use SANDBOX, LIVE, or PRODUCTION."
        );
    }
}
