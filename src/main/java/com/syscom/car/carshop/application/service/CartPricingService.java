package com.syscom.car.carshop.application.service;

import com.syscom.car.carshop.config.CheckoutProperties;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.model.CartItem;
import com.syscom.car.carshop.domain.model.CartPricingBreakdown;
import com.syscom.car.carshop.domain.model.CouponEvaluation;
import com.syscom.car.carshop.domain.model.CouponRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;

@Component
public class CartPricingService {

    private final CheckoutProperties checkoutProperties;
    private final Clock clock;

    public CartPricingService(CheckoutProperties checkoutProperties, Clock clock) {
        this.checkoutProperties = checkoutProperties;
        this.clock = clock;
    }

    public CartPricingBreakdown calculate(Cart cart) {
        long subtotalAmountCents = cart.items().stream()
                .mapToLong(CartItem::subtotalAmountCents)
                .sum();

        long shippingAmountCents = resolveShipping(subtotalAmountCents, cart.isEmpty());
        CouponEvaluation couponEvaluation = evaluateCoupon(cart.appliedCoupon(), subtotalAmountCents);
        long totalAmountCents = Math.max(0L, subtotalAmountCents + shippingAmountCents - couponEvaluation.discountAmountCents());
        long taxAmountCents = extractIncludedTax(totalAmountCents);

        return new CartPricingBreakdown(
                checkoutProperties.currency(),
                subtotalAmountCents,
                shippingAmountCents,
                taxAmountCents,
                couponEvaluation.discountAmountCents(),
                totalAmountCents,
                couponEvaluation);
    }

    public CouponEvaluation evaluateCoupon(Cart cart, CouponRule couponRule) {
        long subtotalAmountCents = cart.items().stream()
                .mapToLong(CartItem::subtotalAmountCents)
                .sum();
        return evaluateCoupon(couponRule, subtotalAmountCents);
    }

    private CouponEvaluation evaluateCoupon(CouponRule couponRule, long subtotalAmountCents) {
        if (couponRule == null) {
            return new CouponEvaluation(null, false, 0L, null);
        }

        Instant now = Instant.now(clock);
        if (!couponRule.active()) {
            return new CouponEvaluation(couponRule, false, 0L, "El cupon ya no esta activo");
        }
        if (couponRule.validFrom() != null && now.isBefore(couponRule.validFrom())) {
            return new CouponEvaluation(couponRule, false, 0L, "El cupon aun no es valido");
        }
        if (couponRule.validUntil() != null && now.isAfter(couponRule.validUntil())) {
            return new CouponEvaluation(couponRule, false, 0L, "El cupon expiro");
        }
        if (subtotalAmountCents < couponRule.minSubtotalAmountCents()) {
            return new CouponEvaluation(couponRule, false, 0L, "El subtotal actual no cumple el minimo del cupon");
        }

        long discountAmountCents = switch (couponRule.discountType()) {
            case PERCENT -> Math.min(
                    subtotalAmountCents,
                    BigDecimal.valueOf(subtotalAmountCents)
                            .multiply(BigDecimal.valueOf(couponRule.discountValue()))
                            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                            .longValue());
            case FIXED -> Math.min(subtotalAmountCents, couponRule.discountValue());
        };

        return new CouponEvaluation(couponRule, true, discountAmountCents, "Cupon aplicado");
    }

    private long resolveShipping(long subtotalAmountCents, boolean emptyCart) {
        if (emptyCart || subtotalAmountCents <= 0) {
            return 0L;
        }
        if (subtotalAmountCents >= checkoutProperties.shipping().freeThresholdCents()) {
            return 0L;
        }
        return checkoutProperties.shipping().baseAmountCents();
    }

    private long extractIncludedTax(long totalAmountCents) {
        if (totalAmountCents <= 0 || checkoutProperties.tax().rateBps() <= 0) {
            return 0L;
        }
        return BigDecimal.valueOf(totalAmountCents)
                .multiply(BigDecimal.valueOf(checkoutProperties.tax().rateBps()))
                .divide(BigDecimal.valueOf(10_000L + checkoutProperties.tax().rateBps()), 0, RoundingMode.HALF_UP)
                .longValue();
    }
}
