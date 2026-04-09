package com.syscom.car.carshop.adapter.out.persistence;

import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCartEntity;
import com.syscom.car.carshop.adapter.out.persistence.repository.SpringDataShoppingCartRepository;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.port.out.CartRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaCartRepositoryAdapter implements CartRepository {

    private final SpringDataShoppingCartRepository repository;
    private final CartPersistenceMapper mapper;
    private final EntityManager entityManager;

    public JpaCartRepositoryAdapter(
            SpringDataShoppingCartRepository repository,
            CartPersistenceMapper mapper,
            EntityManager entityManager) {
        this.repository = repository;
        this.mapper = mapper;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Cart> findByOwnerId(String ownerId) {
        return repository.findByOwnerId(ownerId)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<Cart> findByOwnerIdForUpdate(String ownerId) {
        return repository.findByOwnerIdForUpdate(ownerId)
                .map(mapper::toDomain);
    }

    @Override
    public Cart save(Cart cart) {
        if (cart.id() == null) {
            ShoppingCartEntity entity = mapper.toEntity(cart);
            entityManager.persist(entity);
            entityManager.flush();
            return mapper.toDomain(entity);
        }

        ShoppingCartEntity entity = repository.findById(cart.id())
                .orElseThrow(() -> new IllegalStateException("Cart entity not found for update"));
        mapper.merge(entity, cart);
        entityManager.flush();
        return mapper.toDomain(entity);
    }
}
