package com.galen.ordertracker.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

import static com.galen.ordertracker.common.validation.ValidationRules.QUANTITY_MAX;

public record OrderLineRequest(
        @NotNull
        UUID itemId,

        @NotNull
        @Positive
        @Max(QUANTITY_MAX)
        Integer quantity
) {}
