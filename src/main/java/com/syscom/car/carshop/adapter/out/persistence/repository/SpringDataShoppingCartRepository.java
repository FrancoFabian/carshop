package com.syscom.car.carshop.adapter.out.persistence.repository;

import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCartEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataShoppingCartRepository extends JpaRepository<ShoppingCartEntity, UUID> {

    @Override
    @EntityGraph(attributePaths = "items")
    Optional<ShoppingCartEntity> findById(UUID id);

    @EntityGraph(attributePaths = "items")
    Optional<ShoppingCartEntity> findByOwnerId(String ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "items")
    @Query("select cart from ShoppingCartEntity cart where cart.ownerId = :ownerId")
    Optional<ShoppingCartEntity> findByOwnerIdForUpdate(@Param("ownerId") String ownerId);
}
