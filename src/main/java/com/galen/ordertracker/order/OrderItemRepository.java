package com.galen.ordertracker.order;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    @EntityGraph(attributePaths = "item")
    List<OrderItem> findByOrderId(UUID orderId);

    @EntityGraph(attributePaths = "item")
    List<OrderItem> findByOrderIdIn(Collection<UUID> orderIds);
}
