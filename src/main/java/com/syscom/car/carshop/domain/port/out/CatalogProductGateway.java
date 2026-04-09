package com.syscom.car.carshop.domain.port.out;

import com.syscom.car.carshop.domain.model.CatalogProduct;

public interface CatalogProductGateway {

    CatalogProduct fetchById(String productId, String accessToken);
}
