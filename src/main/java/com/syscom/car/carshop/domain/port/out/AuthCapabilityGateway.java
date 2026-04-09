package com.syscom.car.carshop.domain.port.out;

import com.syscom.car.carshop.domain.model.CouponCapabilityResult;

public interface AuthCapabilityGateway {

    CouponCapabilityResult verifyCouponCapability(String accessToken);
}
