package com.galen.ordertracker.payment.dto;

import com.galen.ordertracker.payment.PaymentMethod;
import com.galen.ordertracker.payment.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID orderId,
        PaymentMethod method,
        BigDecimal amount,
        PaymentStatus status,
        Instant createdAt,
        Instant paidAt
) {}
