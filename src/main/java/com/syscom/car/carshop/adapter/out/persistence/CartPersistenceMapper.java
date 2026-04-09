package com.syscom.car.carshop.adapter.out.persistence;

import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCartEntity;
import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCartItemEntity;
import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCouponEntity;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.model.CartItem;
import com.syscom.car.carshop.domain.model.CouponRule;
import com.syscom.car.carshop.domain.model.PriceSnapshot;
import com.syscom.car.carshop.domain.model.ProductSnapshot;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CartPersistenceMapper {

    private final Clock clock;

    public CartPersistenceMapper(Clock clock) {
        this.clock = clock;
    }

    public Cart toDomain(ShoppingCartEntity entity) {
        List<CartItem> items = entity.getItems().stream()
                .map(this::toDomainItem)
                .toList();

        CouponRule appliedCoupon = entity.getAppliedCouponCode() == null ? null : new CouponRule(
                entity.getAppliedCouponCode(),
                entity.getAppliedCouponDiscountType(),
                entity.getAppliedCouponDiscountValue(),
                entity.getAppliedCouponMinSubtotalAmountCents(),
                entity.getAppliedCouponValidFrom(),
                entity.getAppliedCouponValidUntil(),
                true);

        return new Cart(
                entity.getId(),
                entity.getOwnerId(),
                entity.getVersion(),
                items,
                appliedCoupon);
    }

    public ShoppingCartEntity toEntity(Cart cart) {
        Instant now = Instant.now(clock);
        ShoppingCartEntity entity = new ShoppingCartEntity();
        entity.setId(cart.id() != null ? cart.id() : UUID.randomUUID());
        entity.setOwnerId(cart.ownerId());
        entity.setVersion(cart.version());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        applyCoupon(entity, cart.appliedCoupon());

        List<ShoppingCartItemEntity> items = new ArrayList<>();
        for (CartItem cartItem : cart.items()) {
            items.add(toEntityItem(cartItem, entity, now));
        }
        entity.setItems(items);
        return entity;
    }

    public void merge(ShoppingCartEntity target, Cart cart) {
        Instant now = Instant.now(clock);
        target.setOwnerId(cart.ownerId());
        if (target.getCreatedAt() == null) {
            target.setCreatedAt(now);
        }
        target.setUpdatedAt(now);
        applyCoupon(target, cart.appliedCoupon());

        Map<String, ShoppingCartItemEntity> existingItemsByProductId = target.getItems().stream()
                .collect(Collectors.toMap(ShoppingCartItemEntity::getProductId, Function.identity()));
        HashSet<String> retainedProductIds = new HashSet<>();

        for (CartItem cartItem : cart.items()) {
            String productId = cartItem.product().productId();
            retainedProductIds.add(productId);

            ShoppingCartItemEntity existingItem = existingItemsByProductId.get(productId);
            if (existingItem != null) {
                updateEntityItem(existingItem, cartItem, target, now);
                continue;
            }

            target.getItems().add(toEntityItem(cartItem, target, now));
        }

        target.getItems().removeIf(item -> !retainedProductIds.contains(item.getProductId()));
    }

    public CouponRule toDomain(ShoppingCouponEntity entity) {
        return new CouponRule(
                entity.getCode(),
                entity.getDiscountType(),
                entity.getDiscountValue(),
                entity.getMinSubtotalAmountCents(),
                entity.getValidFrom(),
                entity.getValidUntil(),
                entity.isActive());
    }

    private ShoppingCartItemEntity toEntityItem(CartItem cartItem, ShoppingCartEntity cart, Instant now) {
        ShoppingCartItemEntity itemEntity = new ShoppingCartItemEntity();
        itemEntity.setId(UUID.randomUUID());
        itemEntity.setCreatedAt(now);
        updateEntityItem(itemEntity, cartItem, cart, now);
        return itemEntity;
    }

    private void updateEntityItem(
            ShoppingCartItemEntity itemEntity,
            CartItem cartItem,
            ShoppingCartEntity cart,
            Instant now) {
        itemEntity.setCart(cart);
        itemEntity.setProductId(cartItem.product().productId());
        itemEntity.setQuantity(cartItem.quantity());
        itemEntity.setCurrency(cartItem.prices().currency());
        itemEntity.setProductTitle(cartItem.product().title());
        itemEntity.setProductBrand(cartItem.product().brand());
        itemEntity.setProductModel(cartItem.product().model());
        itemEntity.setProductImageUrl(cartItem.product().imageUrl());
        itemEntity.setPrice1AmountCents(cartItem.prices().price1AmountCents());
        itemEntity.setPriceEspecialAmountCents(cartItem.prices().priceEspecialAmountCents());
        itemEntity.setPriceDescuentoAmountCents(cartItem.prices().priceDescuentoAmountCents());
        itemEntity.setPriceListaAmountCents(cartItem.prices().priceListaAmountCents());
        itemEntity.setUpdatedAt(now);
    }

    private CartItem toDomainItem(ShoppingCartItemEntity entity) {
        return new CartItem(
                new ProductSnapshot(
                        entity.getProductId(),
                        entity.getProductTitle(),
                        entity.getProductBrand(),
                        entity.getProductModel(),
                        entity.getProductImageUrl()),
                new PriceSnapshot(
                        entity.getCurrency(),
                        entity.getPrice1AmountCents(),
                        entity.getPriceEspecialAmountCents(),
                        entity.getPriceDescuentoAmountCents(),
                        entity.getPriceListaAmountCents()),
                entity.getQuantity());
    }

    private void applyCoupon(ShoppingCartEntity entity, CouponRule couponRule) {
        if (couponRule == null) {
            entity.setAppliedCouponCode(null);
            entity.setAppliedCouponDiscountType(null);
            entity.setAppliedCouponDiscountValue(null);
            entity.setAppliedCouponMinSubtotalAmountCents(null);
            entity.setAppliedCouponValidFrom(null);
            entity.setAppliedCouponValidUntil(null);
            return;
        }

        entity.setAppliedCouponCode(couponRule.code());
        entity.setAppliedCouponDiscountType(couponRule.discountType());
        entity.setAppliedCouponDiscountValue(couponRule.discountValue());
        entity.setAppliedCouponMinSubtotalAmountCents(couponRule.minSubtotalAmountCents());
        entity.setAppliedCouponValidFrom(couponRule.validFrom());
        entity.setAppliedCouponValidUntil(couponRule.validUntil());
    }
}
