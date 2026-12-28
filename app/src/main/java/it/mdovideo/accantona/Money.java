package it.mdovideo.accantona;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class Money {
    private Money() {}
    public static final long MAX_CENTS = 99_999_999_999L;
    // Supports simple decimal notation (comma or dot), and Italian grouped thousands.
    public static Long parse(String input) {
        if (input == null) return null;
        String s = input.trim().replace("\u00a0", "").replace("\u202f", "").replace(" ", "");
        if (s.isEmpty()) return null;
        if (s.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{0,2})?")) s = s.replace(".", "").replace(',', '.');
        else if (s.matches("[0-9]+([,.][0-9]{0,2})?")) s = s.replace(',', '.');
        else if (s.matches("[,.][0-9]{1,2}")) s = "0" + s.replace(',', '.');
        else return null;
        try {
            long cents = new BigDecimal(s).movePointRight(2).longValueExact();
            return cents >= 0 && cents <= MAX_CENTS ? cents : null;
        } catch (ArithmeticException | NumberFormatException e) { return null; }
    }
    public static long reserve(long cents) {
        if (cents < 0 || cents > MAX_CENTS) throw new IllegalArgumentException("Invalid amount");
        return (cents * 30 + 50) / 100;
    }
    public static long available(long cents) { return cents - reserve(cents); }
    public static String euro(long cents) {
        return NumberFormat.getCurrencyInstance(Locale.ITALY).format(BigDecimal.valueOf(cents, 2));
    }
    public static String decimal(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',');
    }
}
