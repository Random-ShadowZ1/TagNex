package model;

import java.math.BigDecimal;

public final class Money {
    private Money() {
    }

    public static String format(long paise) {
        return "Rs. " + BigDecimal.valueOf(paise, 2).toPlainString();
    }

    public static long parse(String amount) {
        if (amount == null || amount.isBlank()) {
            throw new IllegalArgumentException("Enter an amount in rupees.");
        }
        try {
            return new BigDecimal(amount.trim()).scaleByPowerOfTen(2).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Enter a valid rupee amount in whole paise, for example 80.50.");
        }
    }
}
