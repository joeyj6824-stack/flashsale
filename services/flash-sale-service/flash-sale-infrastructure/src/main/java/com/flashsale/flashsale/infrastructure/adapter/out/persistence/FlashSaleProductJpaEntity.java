package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "flash_sale_products")
public class FlashSaleProductJpaEntity {

    @Id
    private UUID id;

    @Column(name = "flash_sale_id", nullable = false)
    private UUID flashSaleId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sale_price", nullable = false)
    private BigDecimal salePrice;

    @Column(name = "original_quantity", nullable = false)
    private int originalQuantity;

    @Column(name = "available_quantity", nullable = false)
    private int availableQuantity;

    protected FlashSaleProductJpaEntity() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getFlashSaleId() {
        return flashSaleId;
    }

    public UUID getProductId() {
        return productId;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public int getOriginalQuantity() {
        return originalQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }
}
