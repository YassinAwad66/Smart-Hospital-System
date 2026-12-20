package model;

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
            String error = percentageError(percentage);
            if (error != null) throw new IllegalArgumentException(error);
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
            String error = fixedError(amount);
            if (error != null) throw new IllegalArgumentException(error);
            this.amount = amount.setScale(2, RoundingMode.HALF_UP);
        }
        public BigDecimal getAmount() { return amount; }
        @Override public BigDecimal apply(BigDecimal subtotal) {
            BigDecimal value = validSubtotal(subtotal);
            return amount.min(value);
        }
    }

    static String percentageError(BigDecimal percentage) {
        return percentage == null || percentage.signum() < 0 || percentage.compareTo(BigDecimal.valueOf(100)) > 0
                ? "Discount percentage must be between 0 and 100." : null;
    }

    static String fixedError(BigDecimal amount) {
        return amount == null || amount.signum() < 0 ? "Fixed discount cannot be null or negative." : null;
    }

    static BigDecimal validSubtotal(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Subtotal cannot be null or negative.");
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }
}
