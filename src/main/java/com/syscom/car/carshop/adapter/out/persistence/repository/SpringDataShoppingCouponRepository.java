package com.syscom.car.carshop.adapter.out.persistence.repository;

import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataShoppingCouponRepository extends JpaRepository<ShoppingCouponEntity, UUID> {

    Optional<ShoppingCouponEntity> findByCodeIgnoreCase(String code);
}
