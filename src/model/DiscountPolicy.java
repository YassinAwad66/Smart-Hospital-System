package model;

import exceptions.HospitalException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Strategy interface for calculating an invoice discount. */
public interface DiscountPolicy extends Serializable {
    BigDecimal apply(BigDecimal subtotal);

    final class NoDiscount implements DiscountPolicy {
        private static final long serialVersionUID = 1L;
        @Override public BigDecimal apply(BigDecimal subtotal) {
            validSubtotal(subtotal);
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
    }

    final class PercentDiscount implements DiscountPolicy {
        private static final long serialVersionUID = 1L;
        private final BigDecimal percentage;
        public PercentDiscount(BigDecimal percentage) {
            if (percentage == null || percentage.compareTo(BigDecimal.ZERO) < 0
                    || percentage.compareTo(new BigDecimal("100")) > 0)
                throw new HospitalException("Discount percentage must be between 0 and 100.");
            this.percentage = percentage;
        }
        public BigDecimal getPercentage() { return percentage; }
        @Override public BigDecimal apply(BigDecimal subtotal) {
            return validSubtotal(subtotal).multiply(percentage)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        }
    }

    final class FixedDiscount implements DiscountPolicy {
        private static final long serialVersionUID = 1L;
        private final BigDecimal amount;
        public FixedDiscount(BigDecimal amount) {
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0)
                throw new HospitalException("Fixed discount cannot be negative.");
            this.amount = amount.setScale(2, RoundingMode.HALF_UP);
        }
        public BigDecimal getAmount() { return amount; }
        @Override public BigDecimal apply(BigDecimal subtotal) {
            BigDecimal value = validSubtotal(subtotal);
            return amount.min(value);
        }
    }

    static BigDecimal validSubtotal(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) < 0)
            throw new HospitalException("Subtotal cannot be null or negative.");
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }
}
