package com.syscom.car.carshop.adapter.out.persistence.entity;

import com.syscom.car.carshop.domain.model.DiscountType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "shopping_cart")
public class ShoppingCartEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, unique = true, length = 128)
    private String ownerId;

    @Version
    private long version;

    @Column(name = "applied_coupon_code", length = 64)
    private String appliedCouponCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "applied_coupon_discount_type", length = 16)
    private DiscountType appliedCouponDiscountType;

    @Column(name = "applied_coupon_discount_value")
    private Integer appliedCouponDiscountValue;

    @Column(name = "applied_coupon_min_subtotal_amount_cents")
    private Long appliedCouponMinSubtotalAmountCents;

    @Column(name = "applied_coupon_valid_from")
    private Instant appliedCouponValidFrom;

    @Column(name = "applied_coupon_valid_until")
    private Instant appliedCouponValidUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt asc")
    private List<ShoppingCartItemEntity> items = new ArrayList<>();

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public String getAppliedCouponCode() {
        return appliedCouponCode;
    }

    public void setAppliedCouponCode(String appliedCouponCode) {
        this.appliedCouponCode = appliedCouponCode;
    }

    public DiscountType getAppliedCouponDiscountType() {
        return appliedCouponDiscountType;
    }

    public void setAppliedCouponDiscountType(DiscountType appliedCouponDiscountType) {
        this.appliedCouponDiscountType = appliedCouponDiscountType;
    }

    public Integer getAppliedCouponDiscountValue() {
        return appliedCouponDiscountValue;
    }

    public void setAppliedCouponDiscountValue(Integer appliedCouponDiscountValue) {
        this.appliedCouponDiscountValue = appliedCouponDiscountValue;
    }

    public Long getAppliedCouponMinSubtotalAmountCents() {
        return appliedCouponMinSubtotalAmountCents;
    }

    public void setAppliedCouponMinSubtotalAmountCents(Long appliedCouponMinSubtotalAmountCents) {
        this.appliedCouponMinSubtotalAmountCents = appliedCouponMinSubtotalAmountCents;
    }

    public Instant getAppliedCouponValidFrom() {
        return appliedCouponValidFrom;
    }

    public void setAppliedCouponValidFrom(Instant appliedCouponValidFrom) {
        this.appliedCouponValidFrom = appliedCouponValidFrom;
    }

    public Instant getAppliedCouponValidUntil() {
        return appliedCouponValidUntil;
    }

    public void setAppliedCouponValidUntil(Instant appliedCouponValidUntil) {
        this.appliedCouponValidUntil = appliedCouponValidUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ShoppingCartItemEntity> getItems() {
        return items;
    }

    public void setItems(List<ShoppingCartItemEntity> items) {
        this.items = items;
    }
}
