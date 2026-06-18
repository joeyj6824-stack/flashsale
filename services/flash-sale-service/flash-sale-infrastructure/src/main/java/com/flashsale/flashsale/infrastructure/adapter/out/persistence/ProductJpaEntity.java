package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(name = "global_quantity", nullable = false)
    private int globalQuantity;

    protected ProductJpaEntity() {
    }

    public int getGlobalQuantity() {
        return globalQuantity;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
