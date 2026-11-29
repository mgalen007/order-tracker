package com.galen.ordertracker.payment;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED;

    public boolean canMoveTo(PaymentStatus next) {
        return switch (this) {
            case PENDING -> next == PAID || next == FAILED;
            case PAID -> next == REFUNDED;
            case FAILED, REFUNDED -> false;
        };
    }
}
