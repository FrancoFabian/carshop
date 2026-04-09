package com.syscom.car.carshop.adapter.in.web;

import com.syscom.car.carshop.adapter.in.web.dto.CartCouponResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartItemResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartResponse;
import com.syscom.car.carshop.adapter.in.web.dto.CartTotalsResponse;
import com.syscom.car.carshop.adapter.in.web.dto.ProductPricesResponse;
import com.syscom.car.carshop.application.service.CartPricingService;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.model.CartItem;
import com.syscom.car.carshop.domain.model.CartPricingBreakdown;
import com.syscom.car.carshop.domain.model.CouponEvaluation;
import com.syscom.car.carshop.domain.model.MoneyUtils;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CartResponseAssembler {

    private final CartPricingService cartPricingService;

    public CartResponseAssembler(CartPricingService cartPricingService) {
        this.cartPricingService = cartPricingService;
    }

    public CartResponse toResponse(Cart cart) {
        CartPricingBreakdown pricing = cartPricingService.calculate(cart);
        List<CartItemResponse> items = cart.items().stream()
                .map(this::toItemResponse)
                .toList();
        int count = cart.items().stream()
                .mapToInt(CartItem::quantity)
                .sum();

        return new CartResponse(
                items,
                count,
                new CartTotalsResponse(
                        pricing.currency(),
                        pricing.subtotalAmountCents(),
                        pricing.shippingAmountCents(),
                        pricing.taxAmountCents(),
                        pricing.discountAmountCents(),
                        pricing.totalAmountCents()),
                toCouponResponse(pricing.couponEvaluation()));
    }

    private CartItemResponse toItemResponse(CartItem item) {
        return new CartItemResponse(
                item.product().productId(),
                defaultString(item.product().title()),
                defaultString(item.product().brand()),
                defaultString(item.product().model()),
                defaultString(item.product().imageUrl()),
                item.quantity(),
                new ProductPricesResponse(
                        MoneyUtils.toAmount(item.effectiveUnitAmountCents()),
                        MoneyUtils.toAmount(item.prices().priceEspecialAmountCents() == null ? 0L : item.prices().priceEspecialAmountCents()),
                        MoneyUtils.toAmount(item.prices().priceDescuentoAmountCents() == null ? 0L : item.prices().priceDescuentoAmountCents()),
                        MoneyUtils.toAmount(item.prices().priceListaAmountCents() == null ? item.prices().price1AmountCents() : item.prices().priceListaAmountCents())),
                item.effectiveUnitAmountCents(),
                item.subtotalAmountCents());
    }

    private CartCouponResponse toCouponResponse(CouponEvaluation couponEvaluation) {
        if (couponEvaluation == null || couponEvaluation.couponRule() == null) {
            return null;
        }

        return new CartCouponResponse(
                couponEvaluation.couponRule().code(),
                couponEvaluation.couponRule().discountType().name(),
                couponEvaluation.couponRule().discountValue(),
                couponEvaluation.applied(),
                couponEvaluation.message());
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
