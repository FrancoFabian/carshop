package com.syscom.car.carshop.application.service;

import com.syscom.car.carshop.config.CheckoutProperties;
import com.syscom.car.carshop.domain.exception.CouponCapabilityDeniedException;
import com.syscom.car.carshop.domain.exception.CouponNotApplicableException;
import com.syscom.car.carshop.domain.exception.CouponNotFoundException;
import com.syscom.car.carshop.domain.exception.CartIntegrityConflictException;
import com.syscom.car.carshop.domain.exception.ConcurrentCartModificationException;
import com.syscom.car.carshop.domain.exception.InvalidQuantityException;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.model.CatalogProduct;
import com.syscom.car.carshop.domain.model.CouponCapabilityResult;
import com.syscom.car.carshop.domain.model.CouponEvaluation;
import com.syscom.car.carshop.domain.model.CouponRule;
import com.syscom.car.carshop.domain.port.in.CartUseCase;
import com.syscom.car.carshop.domain.port.out.AuthCapabilityGateway;
import com.syscom.car.carshop.domain.port.out.CartRepository;
import com.syscom.car.carshop.domain.port.out.CatalogProductGateway;
import com.syscom.car.carshop.domain.port.out.CouponRepository;
import jakarta.persistence.OptimisticLockException;
import org.hibernate.StaleObjectStateException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;

@Service
public class CartService implements CartUseCase {
    private static final int MAX_MUTATION_ATTEMPTS = 2;

    private final CartRepository cartRepository;
    private final CatalogProductGateway catalogProductGateway;
    private final CouponRepository couponRepository;
    private final AuthCapabilityGateway authCapabilityGateway;
    private final CheckoutProperties checkoutProperties;
    private final CartPricingService cartPricingService;
    private final TransactionTemplate transactionTemplate;

    public CartService(
            CartRepository cartRepository,
            CatalogProductGateway catalogProductGateway,
            CouponRepository couponRepository,
            AuthCapabilityGateway authCapabilityGateway,
            CheckoutProperties checkoutProperties,
            CartPricingService cartPricingService,
            TransactionTemplate transactionTemplate) {
        this.cartRepository = cartRepository;
        this.catalogProductGateway = catalogProductGateway;
        this.couponRepository = couponRepository;
        this.authCapabilityGateway = authCapabilityGateway;
        this.checkoutProperties = checkoutProperties;
        this.cartPricingService = cartPricingService;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public Cart getCart(String ownerId) {
        return cartRepository.findByOwnerId(ownerId)
                .orElseGet(() -> Cart.empty(ownerId));
    }

    @Override
    public Cart addItem(String ownerId, String accessToken, String productId, int quantity) {
        validateQuantity(quantity);
        CatalogProduct product = catalogProductGateway.fetchById(productId, accessToken);

        try {
            return executeWithRetry(() -> addItemInCurrentTransaction(ownerId, product, quantity));
        } catch (InitialCartCreationConflictException ex) {
            return executeWithRetry(() -> recoverAddItemAfterConcurrentCartCreation(ownerId, product, quantity, ex));
        }
    }

    @Override
    public Cart updateItemQuantity(String ownerId, String productId, int quantity) {
        validateQuantity(quantity);
        return executeWithRetry(() -> {
            Cart cart = cartRepository.findByOwnerIdForUpdate(ownerId).orElseGet(() -> Cart.empty(ownerId));
            cart.updateItemQuantity(productId, quantity, checkoutProperties.maxQuantityPerItem());
            return cartRepository.save(cart);
        });
    }

    @Override
    public Cart removeItem(String ownerId, String productId) {
        return executeWithRetry(() -> {
            Cart cart = cartRepository.findByOwnerIdForUpdate(ownerId).orElseGet(() -> Cart.empty(ownerId));
            cart.removeItem(productId);
            return cartRepository.save(cart);
        });
    }

    @Override
    public Cart clearCart(String ownerId) {
        return executeWithRetry(() -> {
            Cart cart = cartRepository.findByOwnerIdForUpdate(ownerId).orElse(null);
            if (cart == null) {
                return Cart.empty(ownerId);
            }
            cart.clear();
            return cartRepository.save(cart);
        });
    }

    @Override
    public Cart applyCoupon(String ownerId, String accessToken, String code) {
        CouponCapabilityResult capability = authCapabilityGateway.verifyCouponCapability(accessToken);
        if (!capability.canApplyCoupon()) {
            throw new CouponCapabilityDeniedException(resolveMessage(capability.message(), "No autorizado para aplicar cupon"));
        }

        return executeWithRetry(() -> {
            Cart cart = cartRepository.findByOwnerIdForUpdate(ownerId).orElseGet(() -> Cart.empty(ownerId));
            CouponRule couponRule = couponRepository.findByCode(code)
                    .orElseThrow(() -> new CouponNotFoundException("Cupon no encontrado"));

            CouponEvaluation evaluation = cartPricingService.evaluateCoupon(cart, couponRule);
            if (!evaluation.applied()) {
                throw new CouponNotApplicableException(resolveMessage(evaluation.message(), "El cupon no se puede aplicar"));
            }

            cart.applyCoupon(couponRule);
            return cartRepository.save(cart);
        });
    }

    @Override
    public Cart removeCoupon(String ownerId) {
        return executeWithRetry(() -> {
            Cart cart = cartRepository.findByOwnerIdForUpdate(ownerId).orElse(null);
            if (cart == null) {
                return Cart.empty(ownerId);
            }
            cart.removeCoupon();
            return cartRepository.save(cart);
        });
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0 || quantity > checkoutProperties.maxQuantityPerItem()) {
            throw new InvalidQuantityException("Cantidad invalida");
        }
    }

    private Cart addItemInCurrentTransaction(String ownerId, CatalogProduct product, int quantity) {
        Cart existingCart = cartRepository.findByOwnerIdForUpdate(ownerId).orElse(null);
        if (existingCart != null) {
            existingCart.addItem(product, quantity, checkoutProperties.maxQuantityPerItem());
            return cartRepository.save(existingCart);
        }

        Cart newCart = Cart.empty(ownerId);
        newCart.addItem(product, quantity, checkoutProperties.maxQuantityPerItem());

        try {
            return cartRepository.save(newCart);
        } catch (RuntimeException ex) {
            if (!isDuplicateCartOwnerViolation(ex)) {
                throw ex;
            }
            throw new InitialCartCreationConflictException(ex);
        }
    }

    private Cart recoverAddItemAfterConcurrentCartCreation(
            String ownerId,
            CatalogProduct product,
            int quantity,
            InitialCartCreationConflictException creationConflict) {
        Cart concurrentCart = cartRepository.findByOwnerIdForUpdate(ownerId)
                .orElseThrow(() -> new CartIntegrityConflictException(
                        "No se pudo consolidar la creacion inicial del carrito.",
                        creationConflict.getCause()));
        concurrentCart.addItem(product, quantity, checkoutProperties.maxQuantityPerItem());
        return cartRepository.save(concurrentCart);
    }

    private Cart executeWithRetry(CartMutation mutation) {
        for (int attempt = 1; attempt <= MAX_MUTATION_ATTEMPTS; attempt++) {
            try {
                Cart result = transactionTemplate.execute(status -> mutation.execute());
                if (result != null) {
                    return result;
                }
                throw new CartIntegrityConflictException("La operacion del carrito no devolvio resultado.");
            } catch (IllegalArgumentException ex) {
                throw new InvalidQuantityException(resolveMessage(ex.getMessage(), "Cantidad invalida"));
            } catch (RuntimeException ex) {
                if (ex instanceof InitialCartCreationConflictException) {
                    throw ex;
                }
                if (isOptimisticLockConflict(ex)) {
                    if (attempt == MAX_MUTATION_ATTEMPTS) {
                        throw new ConcurrentCartModificationException(
                                "El carrito cambio mientras se actualizaba. Intenta de nuevo.");
                    }
                    continue;
                }
                if (isPersistenceIntegrityViolation(ex)) {
                    throw new CartIntegrityConflictException(
                            "El carrito no se pudo guardar por un conflicto de integridad.",
                            ex);
                }
                throw ex;
            }
        }

        throw new ConcurrentCartModificationException("No se pudo actualizar el carrito.");
    }

    private String resolveMessage(String candidate, String fallback) {
        if (candidate != null && !candidate.isBlank()) {
            return candidate;
        }
        return fallback;
    }

    private boolean isDuplicateCartOwnerViolation(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof ConstraintViolationException constraintViolationException
                    && "uk_shopping_cart_owner_id".equalsIgnoreCase(constraintViolationException.getConstraintName())) {
                return true;
            }

            if (current instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())
                    && containsIgnoreCase(sqlException.getMessage(), "uk_shopping_cart_owner_id")) {
                return true;
            }

            current = current.getCause();
        }

        return containsIgnoreCase(ex.getMessage(), "uk_shopping_cart_owner_id");
    }

    private boolean isPersistenceIntegrityViolation(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof DataIntegrityViolationException || current instanceof ConstraintViolationException) {
                return true;
            }

            if (current instanceof SQLException sqlException) {
                String sqlState = sqlException.getSQLState();
                if (sqlState != null && sqlState.startsWith("23")) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }

    private boolean isOptimisticLockConflict(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof ObjectOptimisticLockingFailureException
                    || current instanceof OptimisticLockException
                    || current instanceof StaleObjectStateException) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    private boolean containsIgnoreCase(String source, String fragment) {
        return source != null && source.toLowerCase().contains(fragment.toLowerCase());
    }

    @FunctionalInterface
    private interface CartMutation {
        Cart execute();
    }

    private static final class InitialCartCreationConflictException extends RuntimeException {
        private InitialCartCreationConflictException(RuntimeException cause) {
            super(cause);
        }
    }
}
