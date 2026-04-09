package com.syscom.car.carshop.adapter.in.web;

import com.syscom.car.carshop.adapter.in.security.AuthenticatedUser;
import com.syscom.car.carshop.adapter.in.web.dto.AddCartItemRequest;
import com.syscom.car.carshop.adapter.in.web.dto.ApplyCouponRequest;
import com.syscom.car.carshop.adapter.in.web.dto.CartResponse;
import com.syscom.car.carshop.adapter.in.web.dto.UpdateCartItemQuantityRequest;
import com.syscom.car.carshop.domain.model.Cart;
import com.syscom.car.carshop.domain.port.in.CartUseCase;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartUseCase cartUseCase;
    private final CartResponseAssembler cartResponseAssembler;

    public CartController(CartUseCase cartUseCase, CartResponseAssembler cartResponseAssembler) {
        this.cartUseCase = cartUseCase;
        this.cartResponseAssembler = cartResponseAssembler;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(toResponse(cartUseCase.getCart(user.ownerId())));
    }

    @GetMapping("/current")
    public ResponseEntity<CartResponse> getCurrentCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(toResponse(cartUseCase.getCart(user.ownerId())));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AddCartItemRequest request) {
        Cart cart = cartUseCase.addItem(user.ownerId(), user.accessToken(), request.productoId(), request.quantity());
        return ResponseEntity.ok(toResponse(cart));
    }

    @PutMapping("/items/{productoId}")
    public ResponseEntity<CartResponse> updateItemQuantity(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productoId,
            @Valid @RequestBody UpdateCartItemQuantityRequest request) {
        Cart cart = cartUseCase.updateItemQuantity(user.ownerId(), productoId, request.quantity());
        return ResponseEntity.ok(toResponse(cart));
    }

    @DeleteMapping("/items/{productoId}")
    public ResponseEntity<CartResponse> removeItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productoId) {
        return ResponseEntity.ok(toResponse(cartUseCase.removeItem(user.ownerId(), productoId)));
    }

    @DeleteMapping
    public ResponseEntity<CartResponse> clearCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(toResponse(cartUseCase.clearCart(user.ownerId())));
    }

    @DeleteMapping("/current")
    public ResponseEntity<CartResponse> clearCurrentCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(toResponse(cartUseCase.clearCart(user.ownerId())));
    }

    @PostMapping("/coupon")
    public ResponseEntity<CartResponse> applyCoupon(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ApplyCouponRequest request) {
        Cart cart = cartUseCase.applyCoupon(user.ownerId(), user.accessToken(), request.code());
        return ResponseEntity.ok(toResponse(cart));
    }

    @DeleteMapping("/coupon")
    public ResponseEntity<CartResponse> removeCoupon(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(toResponse(cartUseCase.removeCoupon(user.ownerId())));
    }

    private CartResponse toResponse(Cart cart) {
        return cartResponseAssembler.toResponse(cart);
    }
}
