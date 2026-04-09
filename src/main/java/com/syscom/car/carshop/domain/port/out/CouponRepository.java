package com.syscom.car.carshop.domain.port.out;

import com.syscom.car.carshop.domain.model.CouponRule;

import java.util.Optional;

public interface CouponRepository {

    Optional<CouponRule> findByCode(String code);
}
