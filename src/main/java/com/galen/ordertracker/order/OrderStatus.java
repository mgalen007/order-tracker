package com.galen.ordertracker.order;

public enum OrderStatus {
    PENDING,
    ACCEPTED,
    PREPARING,
    READY,
    DELIVERED,
    CANCELLED;

    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == ACCEPTED || next == CANCELLED;
            case ACCEPTED -> next == PREPARING || next == CANCELLED;
            case PREPARING -> next == READY;
            case READY -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
