package com.syscom.car.carshop.domain.port.in;

import com.syscom.car.carshop.domain.model.Cart;

public interface CartUseCase {

    Cart getCart(String ownerId);

    Cart addItem(String ownerId, String accessToken, String productId, int quantity);

    Cart updateItemQuantity(String ownerId, String productId, int quantity);

    Cart removeItem(String ownerId, String productId);

    Cart clearCart(String ownerId);

    Cart applyCoupon(String ownerId, String accessToken, String code);

    Cart removeCoupon(String ownerId);
}
