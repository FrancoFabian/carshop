package com.syscom.car.carshop.adapter.out.persistence;

import com.syscom.car.carshop.adapter.out.persistence.repository.SpringDataShoppingCouponRepository;
import com.syscom.car.carshop.domain.model.CouponRule;
import com.syscom.car.carshop.domain.port.out.CouponRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class JpaCouponRepositoryAdapter implements CouponRepository {

    private final SpringDataShoppingCouponRepository repository;
    private final CartPersistenceMapper mapper;

    public JpaCouponRepositoryAdapter(SpringDataShoppingCouponRepository repository, CartPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<CouponRule> findByCode(String code) {
        return repository.findByCodeIgnoreCase(code)
                .map(mapper::toDomain);
    }
}
