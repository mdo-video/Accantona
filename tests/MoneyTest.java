import it.mdovideo.accantona.Money;

public class MoneyTest {
    static void same(long actual, long expected) { if (actual != expected) throw new AssertionError(actual + " != " + expected); }
    static void invalid(String input) { if (Money.parse(input) != null) throw new AssertionError(input); }
    public static void main(String[] args) {
        same(Money.parse("300"), 30000); same(Money.reserve(30000), 9000); same(Money.available(30000), 21000);
        same(Money.parse("298,00"), 29800); same(Money.reserve(29800), 8940);
        same(Money.parse("1.234,56"), 123456); same(Money.parse("1234.56"), 123456);
        same(Money.parse("0,05"), 5); same(Money.reserve(5), 2); same(Money.available(5), 3);
        same(Money.reserve(1), 0); same(Money.reserve(2), 1); same(Money.parse(",25"),25);
        same(Money.parse("300,"), 30000); same(Money.parse("1.000"),100000);
        same(Money.reserve(Money.MAX_CENTS), 30_000_000_000L);
        for (long i=0;i<100_000;i++) { same(Money.reserve(i) + Money.available(i), i); same(Money.reserve(i), Math.round(i * 0.30)); }
        invalid(""); invalid("-10"); invalid("1,234"); invalid("abc"); invalid("1000000000"); invalid("1,2,3");
        System.out.println("OK — parsing, rounding, 30/70 conservation, 100000 amounts");
    }
}
