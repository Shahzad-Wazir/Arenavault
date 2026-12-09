package com.flashvault.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_items")
@Check(constraints = "total_stock >= 0 AND available_stock >= 0")
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "sku_code", length = 64, unique = true, nullable = false)
    private String skuCode;

    @Column(length = 255, nullable = false)
    private String name;

    @Column(name = "total_stock", nullable = false)
    private int totalStock;

    @Column(name = "available_stock", nullable = false)
    private int availableStock;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Version
    @Column(nullable = false)
    private long version = 0L;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public InventoryItem() {}

    public InventoryItem(String skuCode, String name, int totalStock, long priceCents) {
        this.skuCode = skuCode;
        this.name = name;
        this.totalStock = totalStock;
        this.availableStock = totalStock;
        this.priceCents = priceCents;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getTotalStock() { return totalStock; }
    public void setTotalStock(int totalStock) { this.totalStock = totalStock; }
    public int getAvailableStock() { return availableStock; }
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }
    public long getPriceCents() { return priceCents; }
    public void setPriceCents(long priceCents) { this.priceCents = priceCents; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
}
