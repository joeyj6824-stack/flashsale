package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "flash_sale_orders")
public class FlashSaleOrderJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "flash_sale_product_id", nullable = false)
    private UUID flashSaleProductId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(nullable = false)
    private String status;

    public void setStatus(String status) {
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getFlashSaleProductId() {
        return flashSaleProductId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FlashSaleOrderJpaEntity() {
    }

    public FlashSaleOrderJpaEntity(
            UUID id,
            UUID userId,
            UUID flashSaleProductId,
            int quantity,
            BigDecimal totalAmount,
            LocalDate orderDate,
            String status,
            Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.flashSaleProductId = flashSaleProductId;
        this.quantity = quantity;
        this.totalAmount = totalAmount;
        this.orderDate = orderDate;
        this.status = status;
        this.createdAt = createdAt;
    }
}
