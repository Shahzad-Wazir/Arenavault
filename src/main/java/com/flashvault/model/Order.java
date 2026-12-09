package com.flashvault.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "orders",
    indexes = @Index(name = "idx_orders_user_id", columnList = "user_id")
)
@Check(constraints = "quantity > 0")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private InventoryItem item;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private OrderStatus status;

    @Column(name = "idempotency_key", length = 128, unique = true, nullable = false)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Order() {}

    public Order(String userId, InventoryItem item, int quantity, OrderStatus status, String idempotencyKey) {
        this.userId = userId;
        this.item = item;
        this.quantity = quantity;
        this.status = status;
        this.idempotencyKey = idempotencyKey;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getUserId() { return userId; }
    public InventoryItem getItem() { return item; }
    public int getQuantity() { return quantity; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
