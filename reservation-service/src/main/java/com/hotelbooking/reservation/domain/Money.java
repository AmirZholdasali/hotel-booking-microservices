package com.hotelbooking.reservation.domain;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Embeddable
public record Money(BigDecimal amount) {
    public Money {
        Objects.requireNonNull(amount, "Amount is required");

        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Amount must have at most two decimal places", exception);
        }

        if (amount.signum() < 0 || amount.precision() > 12) {
            throw new IllegalArgumentException("Amount is outside the supported range");
        }
    }

    public Money multiply(long multiplier) {
        return new Money(amount.multiply(BigDecimal.valueOf(multiplier)));
    }
}