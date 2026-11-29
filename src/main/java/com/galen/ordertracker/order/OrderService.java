package com.galen.ordertracker.order;

import com.galen.ordertracker.address.Address;
import com.galen.ordertracker.address.AddressRepository;
import com.galen.ordertracker.business.Business;
import com.galen.ordertracker.business.BusinessRepository;
import com.galen.ordertracker.common.exception.ConflictException;
import com.galen.ordertracker.common.exception.ResourceNotFoundException;
import com.galen.ordertracker.customer.Customer;
import com.galen.ordertracker.customer.CustomerRepository;
import com.galen.ordertracker.item.Item;
import com.galen.ordertracker.item.ItemRepository;
import com.galen.ordertracker.order.dto.OrderLineRequest;
import com.galen.ordertracker.order.dto.OrderResponse;
import com.galen.ordertracker.order.dto.PlaceOrderRequest;
import com.galen.ordertracker.payment.PaymentRepository;
import com.galen.ordertracker.payment.PaymentStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.galen.ordertracker.common.validation.ValidationRules.QUANTITY_MAX;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final BigDecimal MAX_TOTAL = new BigDecimal("9999999999.99");

    private final OrderRepository repository;
    private final OrderItemRepository orderItemRepository;
    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final BusinessRepository businessRepository;
    private final ItemRepository itemRepository;
    private final PaymentRepository paymentRepository;
    private final OrderMapper mapper;

    public OrderService(
            OrderRepository repository,
            OrderItemRepository orderItemRepository,
            CustomerRepository customerRepository,
            AddressRepository addressRepository,
            BusinessRepository businessRepository,
            ItemRepository itemRepository,
            PaymentRepository paymentRepository,
            OrderMapper mapper
    ) {
        this.paymentRepository = paymentRepository;
        this.repository = repository;
        this.orderItemRepository = orderItemRepository;
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.businessRepository = businessRepository;
        this.itemRepository = itemRepository;
        this.mapper = mapper;
    }

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest req) {
        Customer customer = requireCustomer(req.customerId());
        Address address = requireAddress(req.addressId());
        if (!address.getCustomer().getId().equals(customer.getId())) {
            throw new ConflictException("Address " + address.getId() + " does not belong to this customer");
        }

        Business business = requireBusiness(req.businessId());
        if (!business.isOpen()) {
            throw new ConflictException("This business is not accepting orders right now");
        }

        Map<UUID, Integer> quantities = mergeQuantities(req.items());
        Map<UUID, Item> items = loadItems(quantities.keySet(), business.getId());

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<UUID, Integer> line : quantities.entrySet()) {
            BigDecimal lineTotal = items.get(line.getKey()).getPrice().multiply(BigDecimal.valueOf(line.getValue()));
            total = total.add(lineTotal);
        }
        if (total.compareTo(MAX_TOTAL) > 0) {
            throw new ConflictException("The order total is too large");
        }

        Order order = this.repository.saveAndFlush(new Order(customer, address, total, business));

        List<OrderItem> lines = new ArrayList<>();
        for (Map.Entry<UUID, Integer> line : quantities.entrySet()) {
            Item item = items.get(line.getKey());
            lines.add(new OrderItem(order, item, line.getValue(), item.getPrice()));
        }
        this.orderItemRepository.saveAll(lines);

        return this.mapper.toResponse(order, lines);
    }

    public OrderResponse getOrder(UUID id) {
        Order order = requireOrder(id);
        return this.mapper.toResponse(order, this.orderItemRepository.findByOrderId(id));
    }

    public List<OrderResponse> listOrders(UUID customerId, UUID businessId, OrderStatus status) {
        Specification<Order> spec = (root, query, cb) -> cb.conjunction();
        if (customerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId));
        }
        if (businessId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("business").get("id"), businessId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }

        List<Order> orders = this.repository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (orders.isEmpty()) return List.of();

        Map<UUID, List<OrderItem>> linesByOrder = this.orderItemRepository
                .findByOrderIdIn(orders.stream().map(Order::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(line -> line.getOrder().getId()));

        return orders.stream()
                .map(order -> this.mapper.toResponse(order, linesByOrder.getOrDefault(order.getId(), List.of())))
                .toList();
    }

    @Transactional
    public OrderResponse accept(UUID id) {
        return moveTo(id, OrderStatus.ACCEPTED);
    }

    @Transactional
    public OrderResponse startPreparing(UUID id) {
        return moveTo(id, OrderStatus.PREPARING);
    }

    @Transactional
    public OrderResponse markReady(UUID id) {
        return moveTo(id, OrderStatus.READY);
    }

    @Transactional
    public OrderResponse markDelivered(UUID id) {
        return moveTo(id, OrderStatus.DELIVERED);
    }

    @Transactional
    public OrderResponse cancel(UUID id) {
        OrderResponse response = moveTo(id, OrderStatus.CANCELLED);

        if (this.paymentRepository.existsByOrderIdAndStatus(id, PaymentStatus.PAID)) {
            throw new ConflictException("Refund the payment before cancelling this order");
        }
        this.paymentRepository.findByOrderIdAndStatus(id, PaymentStatus.PENDING)
                .forEach(payment -> payment.setStatus(PaymentStatus.FAILED));

        return response;
    }

    private OrderResponse moveTo(UUID id, OrderStatus next) {
        Order order = requireOrder(id);
        if (!order.getStatus().canMoveTo(next)) {
            throw new ConflictException("An order that is " + order.getStatus() + " cannot become " + next);
        }

        order.setStatus(next);
        this.repository.saveAndFlush(order);

        return this.mapper.toResponse(order, this.orderItemRepository.findByOrderId(id));
    }

    private Map<UUID, Integer> mergeQuantities(List<OrderLineRequest> lines) {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        for (OrderLineRequest line : lines) {
            int merged = quantities.merge(line.itemId(), line.quantity(), Integer::sum);
            if (merged > QUANTITY_MAX) {
                throw new ConflictException("At most " + QUANTITY_MAX + " of the same item can be ordered");
            }
        }
        return quantities;
    }

    private Map<UUID, Item> loadItems(Collection<UUID> ids, UUID businessId) {
        Map<UUID, Item> found = this.itemRepository.findAllById(ids)
                .stream()
                .filter(item -> item.getDeletedAt() == null)
                .collect(Collectors.toMap(Item::getId, Function.identity()));

        for (UUID id : ids) {
            Item item = found.get(id);
            if (item == null) throw ResourceNotFoundException.of("Item", id);
            if (!item.getBusiness().getId().equals(businessId)) {
                throw new ConflictException("Item " + id + " does not belong to this business");
            }
            if (!item.isAvailable()) {
                throw new ConflictException("Item " + id + " is not available");
            }
        }
        return found;
    }

    private Order requireOrder(UUID id) {
        return this.repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
    }

    private Customer requireCustomer(UUID id) {
        return this.customerRepository.findByIdAndClosedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Customer", id));
    }

    private Address requireAddress(UUID id) {
        return this.addressRepository.findByIdAndDeletedAtIsNullAndCustomerClosedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Address", id));
    }

    private Business requireBusiness(UUID id) {
        return this.businessRepository.findByIdAndDeregisteredAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Business", id));
    }
}
