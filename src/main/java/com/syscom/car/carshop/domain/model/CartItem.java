package com.syscom.car.carshop.domain.model;

public class CartItem {

    private final ProductSnapshot product;
    private final PriceSnapshot prices;
    private int quantity;

    public CartItem(ProductSnapshot product, PriceSnapshot prices, int quantity) {
        this.product = product;
        this.prices = prices;
        this.quantity = quantity;
    }

    public ProductSnapshot product() {
        return product;
    }

    public PriceSnapshot prices() {
        return prices;
    }

    public int quantity() {
        return quantity;
    }

    public void incrementBy(int delta, int maxQuantity) {
        setQuantity(this.quantity + delta, maxQuantity);
    }

    public void setQuantity(int quantity, int maxQuantity) {
        if (quantity <= 0 || quantity > maxQuantity) {
            throw new IllegalArgumentException("Cantidad invalida");
        }
        this.quantity = quantity;
    }

    public long effectiveUnitAmountCents() {
        return prices.effectiveUnitAmountCents();
    }

    public long subtotalAmountCents() {
        return effectiveUnitAmountCents() * quantity;
    }
}
