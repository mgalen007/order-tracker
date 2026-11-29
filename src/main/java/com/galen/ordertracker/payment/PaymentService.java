package com.galen.ordertracker.payment;

import com.galen.ordertracker.common.exception.ConflictException;
import com.galen.ordertracker.common.exception.ResourceNotFoundException;
import com.galen.ordertracker.order.Order;
import com.galen.ordertracker.order.OrderRepository;
import com.galen.ordertracker.order.OrderStatus;
import com.galen.ordertracker.payment.dto.CreatePaymentRequest;
import com.galen.ordertracker.payment.dto.PaymentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository repository;
    private final OrderRepository orderRepository;
    private final PaymentMapper mapper;

    public PaymentService(
            PaymentRepository repository,
            OrderRepository orderRepository,
            PaymentMapper mapper
    ) {
        this.repository = repository;
        this.orderRepository = orderRepository;
        this.mapper = mapper;
    }

    @Transactional
    public PaymentResponse createPayment(UUID orderId, CreatePaymentRequest req) {
        Order order = requireOrder(orderId);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("A cancelled order cannot be paid for");
        }
        if (this.repository.existsByOrderIdAndStatusIn(orderId, Set.of(PaymentStatus.PENDING, PaymentStatus.PAID))) {
            throw new ConflictException("This order already has a pending or completed payment");
        }

        Payment payment = this.repository.saveAndFlush(this.mapper.toEntity(req, order));
        return this.mapper.toResponse(payment);
    }

    public PaymentResponse getPayment(UUID id) {
        return this.mapper.toResponse(requirePayment(id));
    }

    public List<PaymentResponse> listOrderPayments(UUID orderId) {
        requireOrder(orderId);

        return this.repository.findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(this.mapper::toResponse)
                .toList();
    }

    @Transactional
    public PaymentResponse markPaid(UUID id) {
        Payment payment = moveTo(id, PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());

        return this.mapper.toResponse(this.repository.saveAndFlush(payment));
    }

    @Transactional
    public PaymentResponse markFailed(UUID id) {
        return this.mapper.toResponse(moveTo(id, PaymentStatus.FAILED));
    }

    @Transactional
    public PaymentResponse refund(UUID id) {
        return this.mapper.toResponse(moveTo(id, PaymentStatus.REFUNDED));
    }

    private Payment moveTo(UUID id, PaymentStatus next) {
        Payment payment = requirePayment(id);
        if (!payment.getStatus().canMoveTo(next)) {
            throw new ConflictException("A payment that is " + payment.getStatus() + " cannot become " + next);
        }

        payment.setStatus(next);
        return payment;
    }

    private Payment requirePayment(UUID id) {
        return this.repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Payment", id));
    }

    private Order requireOrder(UUID id) {
        return this.orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
    }
}
