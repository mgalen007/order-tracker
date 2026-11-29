package com.galen.ordertracker.payment.dto;

import com.galen.ordertracker.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record CreatePaymentRequest(
        @NotNull
        PaymentMethod method
) {}
