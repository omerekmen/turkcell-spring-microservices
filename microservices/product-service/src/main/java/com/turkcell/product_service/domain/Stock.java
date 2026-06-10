package com.turkcell.product_service.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Available/reserved quantities per product. Keyed by product id (one stock row per product). */
@Entity
@Table(name = "stocks")
public class Stock {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "available_quantity", nullable = false)
    private int availableQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity;

    @Version
    @Column(name = "version")
    private long version;

    protected Stock() {
    }

    public Stock(UUID productId, int availableQuantity) {
        this.productId = productId;
        this.availableQuantity = availableQuantity;
        this.reservedQuantity = 0;
    }

    public boolean canReserve(int quantity) {
        return availableQuantity >= quantity;
    }

    public void reserve(int quantity) {
        if (!canReserve(quantity)) {
            throw new IllegalStateException("Insufficient stock for product " + productId);
        }
        availableQuantity -= quantity;
        reservedQuantity += quantity;
    }

    /** Payment succeeded: the reserved units are consumed for good. */
    public void confirmReservation(int quantity) {
        reservedQuantity -= quantity;
    }

    /** Payment failed: return the reserved units to availability (compensation). */
    public void releaseReservation(int quantity) {
        reservedQuantity -= quantity;
        availableQuantity += quantity;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getReservedQuantity() {
        return reservedQuantity;
    }
}
