package com.galen.ordertracker.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID itemId,
        String name,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}
