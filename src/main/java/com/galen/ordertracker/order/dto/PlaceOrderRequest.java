package com.galen.ordertracker.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record PlaceOrderRequest(
        @NotNull
        UUID customerId,

        @NotNull
        UUID addressId,

        @NotNull
        UUID businessId,

        @NotEmpty
        List<@NotNull @Valid OrderLineRequest> items
) {}
