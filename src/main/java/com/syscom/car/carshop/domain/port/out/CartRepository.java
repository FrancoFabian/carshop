package com.syscom.car.carshop.domain.port.out;

import com.syscom.car.carshop.domain.model.Cart;

import java.util.Optional;

public interface CartRepository {

    Optional<Cart> findByOwnerId(String ownerId);

    Optional<Cart> findByOwnerIdForUpdate(String ownerId);

    Cart save(Cart cart);
}
