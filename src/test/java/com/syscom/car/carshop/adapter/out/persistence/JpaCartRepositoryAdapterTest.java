package com.syscom.car.carshop.adapter.out.persistence;

import com.syscom.car.carshop.adapter.out.persistence.entity.ShoppingCartEntity;
import com.syscom.car.carshop.adapter.out.persistence.repository.SpringDataShoppingCartRepository;
import com.syscom.car.carshop.domain.model.Cart;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("JpaCartRepositoryAdapter - Unit tests")
class JpaCartRepositoryAdapterTest {

    @Mock
    private SpringDataShoppingCartRepository repository;

    @Mock
    private CartPersistenceMapper mapper;

    @Mock
    private EntityManager entityManager;

    @Test
    @DisplayName("Should persist new carts directly through EntityManager")
    void save_ShouldPersistNewCartDirectly() {
        Cart newCart = Cart.empty("42");
        ShoppingCartEntity entity = new ShoppingCartEntity();
        entity.setId(UUID.randomUUID());
        entity.setOwnerId("42");
        entity.setItems(new ArrayList<>());
        Cart persistedCart = new Cart(entity.getId(), "42", 0L, java.util.List.of(), null);

        given(mapper.toEntity(newCart)).willReturn(entity);
        given(mapper.toDomain(entity)).willReturn(persistedCart);

        JpaCartRepositoryAdapter adapter = new JpaCartRepositoryAdapter(repository, mapper, entityManager);

        Cart result = adapter.save(newCart);

        assertThat(result).isSameAs(persistedCart);
        then(entityManager).should().persist(entity);
        then(entityManager).should().flush();
        then(mapper).should().toDomain(entity);
        then(repository).should(never()).findById(any());
        then(repository).should(never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Should flush updates on the managed cart entity without saveAndFlush")
    void save_ShouldFlushManagedCartEntity() {
        UUID cartId = UUID.randomUUID();
        Cart cart = new Cart(cartId, "42", 1L, java.util.List.of(), null);
        ShoppingCartEntity entity = new ShoppingCartEntity();
        entity.setId(cartId);
        entity.setOwnerId("42");
        entity.setItems(new ArrayList<>());
        Cart persistedCart = new Cart(cartId, "42", 2L, java.util.List.of(), null);

        given(repository.findById(cartId)).willReturn(Optional.of(entity));
        given(mapper.toDomain(entity)).willReturn(persistedCart);

        JpaCartRepositoryAdapter adapter = new JpaCartRepositoryAdapter(repository, mapper, entityManager);

        Cart result = adapter.save(cart);

        assertThat(result).isSameAs(persistedCart);
        then(repository).should().findById(cartId);
        then(mapper).should().merge(entity, cart);
        then(entityManager).should().flush();
        then(mapper).should().toDomain(entity);
        then(entityManager).should(never()).persist(any());
        then(repository).should(never()).saveAndFlush(any());
    }
}
