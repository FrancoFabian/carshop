package com.syscom.car.carshop.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shopping_cart_item")
public class ShoppingCartItemEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private ShoppingCartEntity cart;

    @Column(name = "product_id", nullable = false, length = 64)
    private String productId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "product_title", nullable = false, length = 255)
    private String productTitle;

    @Column(name = "product_brand", length = 255)
    private String productBrand;

    @Column(name = "product_model", length = 255)
    private String productModel;

    @Column(name = "product_image_url", length = 1024)
    private String productImageUrl;

    @Column(name = "price_1_amount_cents", nullable = false)
    private long price1AmountCents;

    @Column(name = "price_especial_amount_cents")
    private Long priceEspecialAmountCents;

    @Column(name = "price_descuento_amount_cents")
    private Long priceDescuentoAmountCents;

    @Column(name = "price_lista_amount_cents")
    private Long priceListaAmountCents;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public ShoppingCartEntity getCart() {
        return cart;
    }

    public void setCart(ShoppingCartEntity cart) {
        this.cart = cart;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getProductTitle() {
        return productTitle;
    }

    public void setProductTitle(String productTitle) {
        this.productTitle = productTitle;
    }

    public String getProductBrand() {
        return productBrand;
    }

    public void setProductBrand(String productBrand) {
        this.productBrand = productBrand;
    }

    public String getProductModel() {
        return productModel;
    }

    public void setProductModel(String productModel) {
        this.productModel = productModel;
    }

    public String getProductImageUrl() {
        return productImageUrl;
    }

    public void setProductImageUrl(String productImageUrl) {
        this.productImageUrl = productImageUrl;
    }

    public long getPrice1AmountCents() {
        return price1AmountCents;
    }

    public void setPrice1AmountCents(long price1AmountCents) {
        this.price1AmountCents = price1AmountCents;
    }

    public Long getPriceEspecialAmountCents() {
        return priceEspecialAmountCents;
    }

    public void setPriceEspecialAmountCents(Long priceEspecialAmountCents) {
        this.priceEspecialAmountCents = priceEspecialAmountCents;
    }

    public Long getPriceDescuentoAmountCents() {
        return priceDescuentoAmountCents;
    }

    public void setPriceDescuentoAmountCents(Long priceDescuentoAmountCents) {
        this.priceDescuentoAmountCents = priceDescuentoAmountCents;
    }

    public Long getPriceListaAmountCents() {
        return priceListaAmountCents;
    }

    public void setPriceListaAmountCents(Long priceListaAmountCents) {
        this.priceListaAmountCents = priceListaAmountCents;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
