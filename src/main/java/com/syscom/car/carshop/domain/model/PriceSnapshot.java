package com.syscom.car.carshop.domain.model;

public record PriceSnapshot(
        String currency,
        long price1AmountCents,
        Long priceEspecialAmountCents,
        Long priceDescuentoAmountCents,
        Long priceListaAmountCents) {

    public long effectiveUnitAmountCents() {
        long fallback = price1AmountCents > 0
                ? price1AmountCents
                : priceListaAmountCents != null ? priceListaAmountCents : 0L;
        if (priceDescuentoAmountCents != null && priceDescuentoAmountCents > 0 && priceDescuentoAmountCents < fallback) {
            return priceDescuentoAmountCents;
        }
        return fallback;
    }

    public long referenceUnitAmountCents() {
        if (price1AmountCents > 0) {
            return price1AmountCents;
        }
        if (priceListaAmountCents != null && priceListaAmountCents > 0) {
            return priceListaAmountCents;
        }
        return effectiveUnitAmountCents();
    }
}
