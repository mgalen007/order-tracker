package com.galen.ordertracker.payment;

import com.galen.ordertracker.order.Order;
import com.galen.ordertracker.payment.dto.CreatePaymentRequest;
import com.galen.ordertracker.payment.dto.PaymentResponse;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getMethod(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getPaidAt()
        );
    }

    public Payment toEntity(CreatePaymentRequest req, Order order) {
        return new Payment(order, req.method(), order.getTotalAmount());
    }
}
