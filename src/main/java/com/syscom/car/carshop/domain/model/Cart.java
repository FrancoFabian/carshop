package com.syscom.car.carshop.domain.model;

import com.syscom.car.carshop.domain.exception.CartItemNotFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class Cart {

    private final UUID id;
    private final String ownerId;
    private final long version;
    private final List<CartItem> items;
    private CouponRule appliedCoupon;

    public Cart(UUID id, String ownerId, long version, List<CartItem> items, CouponRule appliedCoupon) {
        this.id = id;
        this.ownerId = ownerId;
        this.version = version;
        this.items = new ArrayList<>(items);
        this.appliedCoupon = appliedCoupon;
    }

    public static Cart empty(String ownerId) {
        return new Cart(null, ownerId, 0L, List.of(), null);
    }

    public UUID id() {
        return id;
    }

    public String ownerId() {
        return ownerId;
    }

    public long version() {
        return version;
    }

    public List<CartItem> items() {
        return List.copyOf(items);
    }

    public CouponRule appliedCoupon() {
        return appliedCoupon;
    }

    public void addItem(CatalogProduct product, int quantity, int maxQuantity) {
        findItem(product.product().productId())
                .ifPresentOrElse(
                        existing -> existing.incrementBy(quantity, maxQuantity),
                        () -> items.add(new CartItem(product.product(), product.prices(), quantity)));
        if (findItem(product.product().productId()).isEmpty()) {
            throw new IllegalStateException("No se pudo agregar el item al carrito");
        }
    }

    public void updateItemQuantity(String productId, int quantity, int maxQuantity) {
        findItem(productId)
                .orElseThrow(() -> new CartItemNotFoundException("Item no encontrado en el carrito"))
                .setQuantity(quantity, maxQuantity);
    }

    public void removeItem(String productId) {
        boolean removed = items.removeIf(item -> Objects.equals(item.product().productId(), productId));
        if (!removed) {
            throw new CartItemNotFoundException("Item no encontrado en el carrito");
        }
    }

    public void clear() {
        items.clear();
        appliedCoupon = null;
    }

    public void applyCoupon(CouponRule couponRule) {
        this.appliedCoupon = couponRule;
    }

    public void removeCoupon() {
        this.appliedCoupon = null;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    private Optional<CartItem> findItem(String productId) {
        return items.stream()
                .filter(item -> Objects.equals(item.product().productId(), productId))
                .findFirst();
    }
}
