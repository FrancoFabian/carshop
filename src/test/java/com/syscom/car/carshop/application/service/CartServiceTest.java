package com.syscom.car.carshop.application.service;

import com.syscom.car.carshop.config.CheckoutProperties;
import com.syscom.car.carshop.domain.exception.ConcurrentCartModificationException;
import com.syscom.car.carshop.domain.exception.CouponCapabilityDeniedException;
import com.syscom.car.carshop.domain.exception.CartIntegrityConflictException;
import com.syscom.car.carshop.domain.exception.InvalidQuantityException;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.model.CartItem;
import com.syscom.car.carshop.domain.model.CatalogProduct;
import com.syscom.car.carshop.domain.model.CouponCapabilityResult;
import com.syscom.car.carshop.domain.model.CouponRule;
import com.syscom.car.carshop.domain.model.DiscountType;
import com.syscom.car.carshop.domain.model.PriceSnapshot;
import com.syscom.car.carshop.domain.model.ProductSnapshot;
import com.syscom.car.carshop.domain.port.out.AuthCapabilityGateway;
import com.syscom.car.carshop.domain.port.out.CartRepository;
import com.syscom.car.carshop.domain.port.out.CatalogProductGateway;
import com.syscom.car.carshop.domain.port.out.CouponRepository;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService - Unit tests")
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CatalogProductGateway catalogProductGateway;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private AuthCapabilityGateway authCapabilityGateway;

    @Mock
    private TransactionTemplate transactionTemplate;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        CheckoutProperties checkoutProperties = new CheckoutProperties(
                "MXN",
                50,
                new CheckoutProperties.ShippingProperties(14900L, 99900L),
                new CheckoutProperties.TaxProperties(1600));
        CartPricingService cartPricingService = new CartPricingService(
                checkoutProperties,
                Clock.fixed(Instant.parse("2026-03-27T12:00:00Z"), ZoneOffset.UTC));
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<Cart> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });
        cartService = new CartService(
                cartRepository,
                catalogProductGateway,
                couponRepository,
                authCapabilityGateway,
                checkoutProperties,
                cartPricingService,
                transactionTemplate);
    }

    @Test
    @DisplayName("Should return empty cart when repository has no cart")
    void getCart_ShouldReturnEmptyCart_WhenMissing() {
        given(cartRepository.findByOwnerId("42")).willReturn(Optional.empty());

        Cart cart = cartService.getCart("42");

        assertThat(cart.ownerId()).isEqualTo("42");
        assertThat(cart.items()).isEmpty();
        assertThat(cart.appliedCoupon()).isNull();
    }

    @Test
    @DisplayName("Should add product to cart")
    void addItem_ShouldAddProduct() {
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.empty());
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));
        given(cartRepository.save(any(Cart.class))).willAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.addItem("42", "access-token", "SKU-1", 1);

        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().product().productId()).isEqualTo("SKU-1");
        assertThat(cart.items().getFirst().quantity()).isEqualTo(1);
        then(catalogProductGateway).should().fetchById("SKU-1", "access-token");
        then(cartRepository).should(times(1)).save(any(Cart.class));
    }

    @Test
    @DisplayName("Should increment quantity when product already exists in cart")
    void addItem_ShouldIncrementExistingItem() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));
        given(cartRepository.save(any(Cart.class))).willAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.addItem("42", "access-token", "SKU-1", 2);

        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(3);
    }

    @Test
    @DisplayName("Should add a different product to an existing cart")
    void addItem_ShouldAddSecondDifferentProduct() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(catalogProductGateway.fetchById("SKU-2", "access-token")).willReturn(catalogProduct("SKU-2"));
        given(cartRepository.save(any(Cart.class))).willAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.addItem("42", "access-token", "SKU-2", 1);

        assertThat(cart.items()).hasSize(2);
        assertThat(cart.items().get(0).product().productId()).isEqualTo("SKU-1");
        assertThat(cart.items().get(1).product().productId()).isEqualTo("SKU-2");
        assertThat(cart.items().get(1).quantity()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should recover from unique cart creation collision in a fresh transaction and continue adding the product")
    void addItem_ShouldRecoverWhenInitialCartCreationCollides() {
        Cart cartCreatedByConcurrentRequest = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);
        Cart emptyCart = Cart.empty("42");

        given(cartRepository.findByOwnerIdForUpdate("42"))
                .willReturn(Optional.empty())
                .willReturn(Optional.of(cartCreatedByConcurrentRequest));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new DataIntegrityViolationException(
                        "duplicate owner_id",
                        new org.hibernate.exception.ConstraintViolationException(
                                "duplicate owner_id",
                                null,
                                "uk_shopping_cart_owner_id")))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));

        Cart cart = cartService.addItem("42", "access-token", "SKU-1", 2);

        assertThat(emptyCart.items()).isEmpty();
        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(3);
        then(transactionTemplate).should(times(2)).execute(any());
    }

    @Test
    @DisplayName("Should recover from raw persistence unique cart creation collision in a fresh transaction")
    void addItem_ShouldRecoverWhenInitialCartCreationThrowsRawPersistenceConstraintViolation() {
        Cart cartCreatedByConcurrentRequest = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);

        given(cartRepository.findByOwnerIdForUpdate("42"))
                .willReturn(Optional.empty())
                .willReturn(Optional.of(cartCreatedByConcurrentRequest));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new PersistenceException(
                        "duplicate owner_id",
                        new org.hibernate.exception.ConstraintViolationException(
                                "duplicate owner_id",
                                null,
                                "uk_shopping_cart_owner_id")))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));

        Cart cart = cartService.addItem("42", "access-token", "SKU-1", 2);

        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(3);
        then(transactionTemplate).should(times(2)).execute(any());
    }

    @Test
    @DisplayName("Should reject invalid quantity")
    void updateItemQuantity_ShouldRejectInvalidQuantity() {
        assertThatThrownBy(() -> cartService.updateItemQuantity("42", "SKU-1", 0))
                .isInstanceOf(InvalidQuantityException.class)
                .hasMessage("Cantidad invalida");
    }

    @Test
    @DisplayName("Should update item quantity for an existing cart item")
    void updateItemQuantity_ShouldUpdateExistingItem() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(cartRepository.save(any(Cart.class))).willAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.updateItemQuantity("42", "SKU-1", 3);

        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().getFirst().quantity()).isEqualTo(3);
    }

    @Test
    @DisplayName("Should map raw optimistic lock exceptions to concurrent cart modification conflict")
    void updateItemQuantity_ShouldMapRawOptimisticLockExceptionToConcurrentConflict() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new OptimisticLockException("stale version"))
                .willThrow(new OptimisticLockException("stale version"));

        assertThatThrownBy(() -> cartService.updateItemQuantity("42", "SKU-1", 3))
                .isInstanceOf(ConcurrentCartModificationException.class)
                .hasMessage("El carrito cambio mientras se actualizaba. Intenta de nuevo.");

        then(transactionTemplate).should(times(2)).execute(any());
    }

    @Test
    @DisplayName("Should deny coupon when auth capability is missing")
    void applyCoupon_ShouldDenyWhenCapabilityMissing() {
        given(authCapabilityGateway.verifyCouponCapability("access-token"))
                .willReturn(new CouponCapabilityResult(false, "Debes verificar tu cuenta"));

        assertThatThrownBy(() -> cartService.applyCoupon("42", "access-token", "WELCOME10"))
                .isInstanceOf(CouponCapabilityDeniedException.class)
                .hasMessage("Debes verificar tu cuenta");
    }

    @Test
    @DisplayName("Should apply coupon when capability and coupon are valid")
    void applyCoupon_ShouldApplyCoupon() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);

        given(authCapabilityGateway.verifyCouponCapability("access-token"))
                .willReturn(new CouponCapabilityResult(true, "Cupon permitido"));
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(couponRepository.findByCode("WELCOME10"))
                .willReturn(Optional.of(new CouponRule(
                        "WELCOME10",
                        DiscountType.PERCENT,
                        10,
                        50_000L,
                        Instant.parse("2026-03-01T00:00:00Z"),
                        Instant.parse("2026-04-01T00:00:00Z"),
                        true)));
        given(cartRepository.save(any(Cart.class))).willAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.applyCoupon("42", "access-token", "WELCOME10");

        assertThat(cart.appliedCoupon()).isNotNull();
        assertThat(cart.appliedCoupon().code()).isEqualTo("WELCOME10");
        then(couponRepository).should().findByCode(eq("WELCOME10"));
    }

    @Test
    @DisplayName("Should map data integrity violations to a dedicated cart integrity exception")
    void addItem_ShouldMapIntegrityViolationsPrecisely() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);

        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new DataIntegrityViolationException("duplicate cart item"));

        assertThatThrownBy(() -> cartService.addItem("42", "access-token", "SKU-1", 1))
                .isInstanceOf(CartIntegrityConflictException.class)
                .hasMessage("El carrito no se pudo guardar por un conflicto de integridad.");
    }

    @Test
    @DisplayName("Should map raw persistence constraint violations to a dedicated cart integrity exception")
    void addItem_ShouldMapRawPersistenceConstraintViolationsPrecisely() {
        Cart existingCart = new Cart(null, "42", 0L, java.util.List.of(createItem("SKU-1", 1)), null);

        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.of(existingCart));
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new PersistenceException(
                        "duplicate cart item",
                        new org.hibernate.exception.ConstraintViolationException(
                                "duplicate cart item",
                                null,
                                "uk_shopping_cart_item_cart_product")));

        assertThatThrownBy(() -> cartService.addItem("42", "access-token", "SKU-1", 1))
                .isInstanceOf(CartIntegrityConflictException.class)
                .hasMessage("El carrito no se pudo guardar por un conflicto de integridad.");
    }

    @Test
    @DisplayName("Should not treat non-owner integrity failures during initial cart creation as recoverable collisions")
    void addItem_ShouldNotRetryInitialCreationWhenIntegrityFailureIsNotOwnerCollision() {
        given(cartRepository.findByOwnerIdForUpdate("42")).willReturn(Optional.empty());
        given(catalogProductGateway.fetchById("SKU-1", "access-token")).willReturn(catalogProduct("SKU-1"));
        given(cartRepository.save(any(Cart.class)))
                .willThrow(new DataIntegrityViolationException("check constraint failed"));

        assertThatThrownBy(() -> cartService.addItem("42", "access-token", "SKU-1", 1))
                .isInstanceOf(CartIntegrityConflictException.class)
                .hasMessage("El carrito no se pudo guardar por un conflicto de integridad.");

        then(transactionTemplate).should(times(1)).execute(any());
    }

    private CatalogProduct catalogProduct(String productId) {
        return new CatalogProduct(
                new ProductSnapshot(productId, "Laptop", "Dell", "XPS", "https://img"),
                new PriceSnapshot("MXN", 120_000L, 110_000L, 100_000L, 120_000L));
    }

    private CartItem createItem(String productId, int quantity) {
        return new CartItem(
                new ProductSnapshot(productId, "Laptop", "Dell", "XPS", "https://img"),
                new PriceSnapshot("MXN", 120_000L, null, 100_000L, 120_000L),
                quantity);
    }
}
