package com.galen.ordertracker.order;

import com.galen.ordertracker.order.dto.OrderResponse;
import com.galen.ordertracker.order.dto.PlaceOrderRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody PlaceOrderRequest req) {
        return this.service.placeOrder(req);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable UUID id) {
        return this.service.getOrder(id);
    }

    @GetMapping
    public List<OrderResponse> listOrders(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID businessId,
            @RequestParam(required = false) OrderStatus status
    ) {
        return this.service.listOrders(customerId, businessId, status);
    }

    @PostMapping("/{id}/accept")
    public OrderResponse accept(@PathVariable UUID id) {
        return this.service.accept(id);
    }

    @PostMapping("/{id}/prepare")
    public OrderResponse startPreparing(@PathVariable UUID id) {
        return this.service.startPreparing(id);
    }

    @PostMapping("/{id}/ready")
    public OrderResponse markReady(@PathVariable UUID id) {
        return this.service.markReady(id);
    }

    @PostMapping("/{id}/deliver")
    public OrderResponse markDelivered(@PathVariable UUID id) {
        return this.service.markDelivered(id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable UUID id) {
        return this.service.cancel(id);
    }
}
