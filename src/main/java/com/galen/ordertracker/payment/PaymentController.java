package com.galen.ordertracker.payment;

import com.galen.ordertracker.payment.dto.CreatePaymentRequest;
import com.galen.ordertracker.payment.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/orders/{orderId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse createPayment(
            @PathVariable UUID orderId,
            @Valid @RequestBody CreatePaymentRequest req
    ) {
        return this.service.createPayment(orderId, req);
    }

    @GetMapping("/orders/{orderId}/payments")
    public List<PaymentResponse> listOrderPayments(@PathVariable UUID orderId) {
        return this.service.listOrderPayments(orderId);
    }

    @GetMapping("/payments/{id}")
    public PaymentResponse getPayment(@PathVariable UUID id) {
        return this.service.getPayment(id);
    }

    @PostMapping("/payments/{id}/pay")
    public PaymentResponse markPaid(@PathVariable UUID id) {
        return this.service.markPaid(id);
    }

    @PostMapping("/payments/{id}/fail")
    public PaymentResponse markFailed(@PathVariable UUID id) {
        return this.service.markFailed(id);
    }

    @PostMapping("/payments/{id}/refund")
    public PaymentResponse refund(@PathVariable UUID id) {
        return this.service.refund(id);
    }
}
